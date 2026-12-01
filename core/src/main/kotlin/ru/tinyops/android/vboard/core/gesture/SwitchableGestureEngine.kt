package ru.tinyops.android.vboard.core.gesture

import ru.tinyops.android.vboard.core.dict.BigramTable
import ru.tinyops.android.vboard.core.gesture.govorun.GovorunGestureEngine
import ru.tinyops.android.vboard.core.gesture.neural.NeuralGestureEngine
import ru.tinyops.android.vboard.core.gesture.neural.ScoredCandidate
import ru.tinyops.android.vboard.core.layout.Language
import ru.tinyops.android.vboard.stt.lm.LanguageModel
import ru.tinyops.android.vboard.stt.lm.WordTrie
import ru.tinyops.android.vboard.stt.model.KeyboardLayout
import ru.tinyops.android.vboard.stt.model.TouchPoint

/** Result of decoding a gesture together with optional neural score details and the engine code that answered. */
data class GestureDecodeResult(
    val words: List<String>,
    val details: List<ScoredCandidate>,
    val engine: String,
)

/**
 * Sends gestures of one language to the chosen [SlideEngine].
 *
 * The neural model decodes only finished gestures: it was trained on whole words and is too heavy to
 * run on every finger movement, so live suggestions stay with the default decoder. So does anything
 * the model cannot serve: a language it does not know, a build without it, a runtime failure.
 *
 * Failures of the native runtime often arrive as an [Error] (a missing symbol, no memory), so both
 * opening and decoding catch any [Throwable]: an uncaught one would kill the decoder thread and with
 * it the whole keyboard.
 *
 * Not thread-safe: confine every call to a single (background) thread.
 */
class SwitchableGestureEngine(
    private val language: Language,
    private val openNeural: () -> NeuralGestureEngine?,
    private val openGovorun: () -> GovorunGestureEngine? = { null },
    private val onNeuralFailure: (Throwable) -> Unit = {},
    private val classic: GestureEngine = GestureEngine(),
) {
    private var layout: KeyboardLayout? = null
    private var trie: WordTrie? = null
    private var bigrams: BigramTable? = null
    private var neural: NeuralGestureEngine? = null
    private var govorun: GovorunGestureEngine? = null
    private var neuralOpened = false
    private var govorunOpened = false
    private var neuralFailed = false
    private var govorunFailed = false

    var slideEngine: SlideEngine = SlideEngine.DEFAULT

    fun setLayout(layout: KeyboardLayout) {
        this.layout = layout
        classic.setLayout(layout)
        neural?.setLayout(layout)
        govorun?.setLayout(layout)
    }

    fun setLanguageModel(model: LanguageModel) {
        trie = model.trie
        classic.setLanguageModel(model)
    }

    /** Word pairs the experimental engines weigh the previous word with. */
    fun setBigrams(table: BigramTable?) {
        bigrams = table
    }

    /** Opens the selected model ahead of the first gesture. */
    fun prepare() {
        when {
            slideEngine.usesNeuralModel(language) && !neuralOpened -> {
                neuralOpened = true
                neural = open { openNeural() }?.also { engine -> layout?.let(engine::setLayout) }
            }
            slideEngine.usesGovorunModel() && !govorunOpened -> {
                govorunOpened = true
                govorun = open { openGovorun() }?.also { engine -> layout?.let(engine::setLayout) }
            }
        }
    }

    fun routesToNeural(complete: Boolean): Boolean {
        if (!complete || neuralFailed || !slideEngine.usesNeuralModel(language)) return false
        prepare()
        return neural != null && !neuralFailed
    }

    fun routesToGovorun(complete: Boolean): Boolean {
        if (!complete || govorunFailed || !slideEngine.usesGovorunModel()) return false
        prepare()
        return govorun != null && !govorunFailed
    }

    fun decode(
        points: List<TouchPoint>,
        precedingText: String,
        complete: Boolean,
    ): List<String> {
        val words =
            when {
                routesToGovorun(complete) -> govorunWords(points, precedingText)
                routesToNeural(complete) -> neuralWords(points, precedingText)
                else -> emptyList()
            }
        return words.ifEmpty { classic.decode(points, precedingText, complete) }
    }

    fun decodeDetailed(
        points: List<TouchPoint>,
        precedingText: String,
        complete: Boolean,
    ): GestureDecodeResult {
        if (routesToGovorun(complete)) {
            val words = govorunWords(points, precedingText)
            if (words.isNotEmpty()) return GestureDecodeResult(words, emptyList(), SlideEngine.EXPERIMENTAL_V2.code)
        }
        if (routesToNeural(complete)) {
            val detailed = neuralDetailed(points, precedingText)
            if (detailed.isNotEmpty()) {
                return GestureDecodeResult(detailed.map { it.word }, detailed, SlideEngine.EXPERIMENTAL.code)
            }
        }
        return GestureDecodeResult(
            classic.decode(points, precedingText, complete),
            emptyList(),
            SlideEngine.DEFAULT.code,
        )
    }

    private fun govorunWords(
        points: List<TouchPoint>,
        precedingText: String,
    ): List<String> {
        val engine = govorun ?: return emptyList()
        val trie = trie ?: return emptyList()
        return try {
            engine.decode(points, trie, context(precedingText))
        } catch (expected: Throwable) {
            govorunFailed = true
            onNeuralFailure(expected)
            emptyList()
        }
    }

    private fun neuralWords(
        points: List<TouchPoint>,
        precedingText: String,
    ): List<String> {
        val engine = neural ?: return emptyList()
        val trie = trie ?: return emptyList()
        return try {
            engine.decode(points, trie, context(precedingText))
        } catch (expected: Throwable) {
            neuralFailed = true
            onNeuralFailure(expected)
            emptyList()
        }
    }

    private fun neuralDetailed(
        points: List<TouchPoint>,
        precedingText: String,
    ): List<ScoredCandidate> {
        val engine = neural ?: return emptyList()
        val trie = trie ?: return emptyList()
        return try {
            engine.decodeDetailed(points, trie, context(precedingText))
        } catch (expected: Throwable) {
            neuralFailed = true
            onNeuralFailure(expected)
            emptyList()
        }
    }

    private fun context(precedingText: String): BigramTable.Context? {
        val table = bigrams ?: return null
        val previous = BigramTable.previousWord(precedingText) ?: return null
        return table.context(previous)
    }

    private fun <T> open(factory: () -> T?): T? =
        try {
            factory()
        } catch (expected: Throwable) {
            if (slideEngine.usesGovorunModel()) govorunFailed = true else neuralFailed = true
            onNeuralFailure(expected)
            null
        }
}
