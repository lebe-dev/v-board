package ru.tinyops.android.vboard

import android.os.Handler
import android.os.Looper
import android.util.Log
import ru.tinyops.android.vboard.core.dict.BigramTable
import ru.tinyops.android.vboard.core.dict.Dictionary
import ru.tinyops.android.vboard.core.dict.KeyProximity
import ru.tinyops.android.vboard.core.dict.NextWords
import ru.tinyops.android.vboard.core.dict.TapPoint
import ru.tinyops.android.vboard.core.dict.TapSuggestOptions
import ru.tinyops.android.vboard.core.dict.TapSuggester
import ru.tinyops.android.vboard.core.dict.TapSuggestions
import ru.tinyops.android.vboard.core.gesture.GestureDecodeResult
import ru.tinyops.android.vboard.core.gesture.SlideEngine
import ru.tinyops.android.vboard.core.gesture.SwitchableGestureEngine
import ru.tinyops.android.vboard.core.gesture.govorun.GovorunGestureEngine
import ru.tinyops.android.vboard.core.gesture.neural.NeuralGestureEngine
import ru.tinyops.android.vboard.core.layout.KeyboardGeometry
import ru.tinyops.android.vboard.core.layout.KeyboardLayouts
import ru.tinyops.android.vboard.core.layout.KeyboardMode
import ru.tinyops.android.vboard.core.layout.Language
import ru.tinyops.android.vboard.diagnostics.AppLog
import ru.tinyops.android.vboard.diagnostics.ErrorReporting
import ru.tinyops.android.vboard.diagnostics.SwipeCalibration
import ru.tinyops.android.vboard.diagnostics.SwipeTypingLog
import ru.tinyops.android.vboard.stt.model.KeyboardLayout
import ru.tinyops.android.vboard.stt.model.TouchPoint
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Owns the dictionaries and gesture engines. Loading and decoding run on one background
 * thread (the engines are confined to it); results are delivered on the main thread.
 */
class GestureDecoder(
    private val openDictionary: (Language) -> Dictionary,
    private val openNeural: (Language) -> NeuralGestureEngine? = { null },
    private val openGovorun: (Language) -> GovorunGestureEngine? = { null },
    private val openBigrams: (Language) -> BigramTable? = { null },
    private val bigramsAvailable: (Language) -> Boolean = { false },
) {
    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "gesture-decoder") }
    private val main = Handler(Looper.getMainLooper())
    private val dictionaries = ConcurrentHashMap<Language, Dictionary>()

    /** Suggestions after the previous word, for languages with a word pair table; used on the main thread only. */
    private val nextWords = ConcurrentHashMap<Language, NextWords>()
    private val bigrams = ConcurrentHashMap<Language, BigramTable>()
    private val proximities = ConcurrentHashMap<Language, KeyProximity>()
    private val suggesters = ConcurrentHashMap<Language, TapSuggester>()
    private val requested = ConcurrentHashMap.newKeySet<Language>()

    /** Engines, touched only from [executor]. */
    private val engines = HashMap<Language, SwitchableGestureEngine>()

    /** Languages whose engine holds a word pair table, touched only from [executor]. */
    private val withBigrams = HashSet<Language>()

    /** The engine the next engines start with, touched only from [executor]. */
    private var slideEngine = SlideEngine.DEFAULT

    fun isReady(language: Language): Boolean = dictionaries.containsKey(language)

    /** Applies the user's choice to the gestures that follow; opens the model in the background if it needs one. */
    fun setSlideEngine(engine: SlideEngine) {
        executor.execute {
            if (slideEngine == engine) return@execute
            slideEngine = engine
            for (languageEngine in engines.values) {
                languageEngine.slideEngine = engine
                languageEngine.prepare()
            }
        }
    }

    /** Loads [language] in the background (once) and calls [onLoaded] on the main thread. */
    fun load(
        language: Language,
        onLoaded: () -> Unit = {},
    ) {
        if (!requested.add(language)) return
        executor.execute {
            val started = System.nanoTime()
            val dictionary =
                PerfTrace.section(PerfTrace.DICTIONARY_LOAD) {
                    openDictionary(language).also { engine(language).setLanguageModel(it.languageModel) }
                }
            dictionaries[language] = dictionary
            rebuildSuggester(language)
            val millis = (System.nanoTime() - started) / NANOS_PER_MS
            Log.i(TAG, "loaded ${language.code}: ${dictionary.size} words in $millis ms")
            main.post(onLoaded)
            loadBigrams(language)
        }
    }

    /** After the dictionary, so typing can start first; a missing or broken table only costs the context. */
    private fun loadBigrams(language: Language) {
        val table =
            try {
                openBigrams(language)
            } catch (expected: Exception) {
                AppLog.error(TAG, "The word pair table of ${language.code} could not be read", expected)
                null
            }
        if (table == null) {
            Log.i(TAG, "no word pair table for ${language.code}")
            return
        }
        engine(language).setBigrams(table)
        withBigrams += language
        bigrams[language] = table
        nextWords[language] = NextWords(table, dictionaries.getValue(language))
        rebuildSuggester(language)
        Log.i(TAG, "loaded word pairs of ${language.code}: ${table.size} words")
    }

    /** Picks up a word pair table installed since the language was loaded, and lets go of a deleted one. */
    fun refreshBigrams() {
        executor.execute {
            for (language in dictionaries.keys) {
                val available = bigramsAvailable(language)
                val loaded = language in withBigrams
                if (available && !loaded) {
                    loadBigrams(language)
                } else if (!available && loaded) {
                    engine(language).setBigrams(null)
                    withBigrams -= language
                    bigrams.remove(language)
                    nextWords.remove(language)
                    rebuildSuggester(language)
                    Log.i(TAG, "released word pairs of ${language.code}")
                }
            }
        }
    }

    fun setLayout(
        language: Language,
        layout: KeyboardLayout,
    ) {
        SwipeCalibration.setLayout(language, layout)
        SwipeTypingLog.setLayout(language, layout)
        executor.execute { engine(language).setLayout(layout) }
    }

    /** Updates key center coordinates used by manual-typing corrections for [language]. */
    fun setGeometry(
        language: Language,
        geometry: KeyboardGeometry,
    ) {
        proximities[language] = KeyProximity.fromGeometry(geometry)
        rebuildSuggester(language)
    }

    /**
     * Decodes a gesture in the background; [onResult] receives candidates on the main thread. A finished
     * gesture made during a calibration is recorded with them. When [onDetails] is provided, score
     * components and the answering engine code are also returned for the opt-in free typing log.
     */
    fun decode(
        language: Language,
        points: List<TouchPoint>,
        precedingText: String,
        complete: Boolean,
        onDetails: ((GestureDecodeResult) -> Unit)? = null,
        onResult: (List<String>) -> Unit,
    ) {
        val record = if (complete) SwipeCalibration.recorder(language) else null
        executor.execute {
            val engine = engine(language)
            val section =
                when {
                    !complete -> PerfTrace.DECODE_LIVE
                    engine.routesToNeural(complete) -> PerfTrace.DECODE_NEURAL
                    else -> PerfTrace.DECODE_FINAL
                }
            val detailed =
                if (onDetails != null) {
                    PerfTrace.section(section) { engine.decodeDetailed(points, precedingText, complete) }
                } else {
                    null
                }
            val words = detailed?.words ?: PerfTrace.section(section) { engine.decode(points, precedingText, complete) }
            val engineCode = detailed?.engine ?: slideEngine.code
            main.post {
                record?.invoke(points, words, engineCode)
                if (detailed != null) onDetails?.invoke(detailed)
                onResult(words)
            }
        }
    }

    /**
     * Prefix completions for tap typing, weighed with the word before them in [precedingText] when the language
     * has a word pair table; empty until the dictionary is loaded.
     */
    fun completions(
        language: Language,
        prefix: String,
        limit: Int,
        precedingText: String = "",
    ): List<String> {
        val dictionary = dictionaries[language] ?: return emptyList()
        val previous = BigramTable.previousWord(precedingText)
        val next = nextWords[language]
        if (previous == null || next == null) return dictionary.completions(prefix, limit)
        return next.completions(previous, prefix, limit)
    }

    /** The words that usually follow the last word of [precedingText]; empty without a word pair table. */
    fun nextWords(
        language: Language,
        precedingText: String,
        limit: Int,
    ): List<String> {
        val next = nextWords[language] ?: return emptyList()
        val previous = BigramTable.previousWord(precedingText) ?: return emptyList()
        return next.after(previous, limit)
    }

    /**
     * Suggestions and typo corrections for manual tap typing, empty until the dictionary is loaded.
     */
    fun suggestForTap(
        language: Language,
        typed: String,
        taps: List<TapPoint?>,
        precedingText: String,
        limit: Int,
        options: TapSuggestOptions,
    ): TapSuggestions {
        val suggester = suggesters[language] ?: return TapSuggestions(emptyList())
        return suggester.suggest(typed, taps, precedingText, limit, options)
    }

    /** Better spellings of a lowercase [word] for the cursor standing on it; empty until the dictionary is loaded. */
    fun corrections(
        language: Language,
        word: String,
        limit: Int,
        options: TapSuggestOptions = TapSuggestOptions(),
    ): List<String> =
        suggesters[language]?.corrections(word, limit = limit, options = options)
            ?: dictionaries[language]?.corrections(word, limit).orEmpty()

    private fun rebuildSuggester(language: Language) {
        val dictionary = dictionaries[language] ?: return
        val proximity =
            proximities.getOrPut(language) {
                KeyProximity.fromSpec(KeyboardLayouts.spec(language, KeyboardMode.LETTERS))
            }
        suggesters[language] = TapSuggester(dictionary, proximity, bigrams[language], nextWords[language])
    }

    fun shutdown() {
        executor.shutdownNow()
        main.removeCallbacksAndMessages(null)
    }

    private fun engine(language: Language): SwitchableGestureEngine =
        engines.getOrPut(language) {
            SwitchableGestureEngine(
                language = language,
                openNeural = { openNeural(language) },
                openGovorun = { openGovorun(language) },
                onNeuralFailure = {
                    AppLog.error(TAG, "The neural slide to type model failed; using the default engine", it)
                    ErrorReporting.capture(it)
                },
            ).also {
                it.slideEngine = slideEngine
                it.prepare()
            }
        }

    private companion object {
        const val TAG = "GestureDecoder"
        const val NANOS_PER_MS = 1_000_000
    }
}
