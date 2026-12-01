package ru.tinyops.android.vboard.core.gesture.govorun

import ru.tinyops.android.vboard.core.dict.BigramTable
import ru.tinyops.android.vboard.core.layout.Language
import ru.tinyops.android.vboard.stt.lm.WordTrie
import ru.tinyops.android.vboard.stt.model.KeyboardLayout
import ru.tinyops.android.vboard.stt.model.TouchPoint

/** Govorun's layout-independent FUTO Swipe encoder followed by its CTC beam-search scoring. */
class GovorunGestureEngine(
    language: Language,
    private val model: GovorunSwipeModel,
) {
    private val alphabet = if (language == Language.RUSSIAN) RUSSIAN_ALPHABET else ENGLISH_ALPHABET
    private val search = GovorunWordSearch(alphabet)
    private var layout: KeyboardLayout? = null

    fun setLayout(layout: KeyboardLayout) {
        this.layout = layout
    }

    fun decode(
        points: List<TouchPoint>,
        trie: WordTrie,
        context: BigramTable.Context? = null,
    ): List<String> {
        val input = GovorunGestureInput.prepare(points, layout ?: return emptyList(), alphabet) ?: return emptyList()
        return search.search(model.emissions(input, alphabet.length), trie.root, context)
    }

    companion object {
        const val RUSSIAN_ALPHABET = "абвгдежзийклмнопрстуфхцчшщыьэюя"
        const val ENGLISH_ALPHABET = "abcdefghijklmnopqrstuvwxyz"
    }
}
