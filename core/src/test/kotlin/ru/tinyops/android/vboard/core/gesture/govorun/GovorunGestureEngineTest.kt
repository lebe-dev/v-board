package ru.tinyops.android.vboard.core.gesture.govorun

import ru.tinyops.android.vboard.core.gesture.GestureLayoutFactory
import ru.tinyops.android.vboard.core.layout.Language
import ru.tinyops.android.vboard.core.phoneGeometry
import ru.tinyops.android.vboard.core.swipe
import ru.tinyops.android.vboard.stt.lm.WordTrie
import kotlin.test.Test
import kotlin.test.assertEquals

class GovorunGestureEngineTest {
    @Test
    fun `the Govorun model receives normalized input and decodes through the project trie`() {
        val geometry = phoneGeometry(Language.ENGLISH)
        val layout = GestureLayoutFactory.create(geometry, xdpi = 420f, ydpi = 420f)
        var captured: GovorunSwipeInput? = null
        val model =
            GovorunSwipeModel { input, letters ->
                captured = input
                emissions("hello", GovorunGestureEngine.ENGLISH_ALPHABET, letters)
            }
        val engine = GovorunGestureEngine(Language.ENGLISH, model).apply { setLayout(layout) }
        val trie =
            WordTrie().apply {
                insert("hello", 0.0)
                insert("help", 0.0)
            }

        assertEquals("hello", engine.decode(swipe(geometry, "hello"), trie).first())
        assertEquals(128, captured?.points?.size)
        assertEquals(128, captured?.keys?.size)
        assertEquals(64, captured?.activeKeys?.size)
    }

    private fun emissions(
        word: String,
        alphabet: String,
        letters: Int,
    ): FloatArray {
        val classes = letters + 1
        val output = FloatArray(FRAMES * classes) { LOW }
        var frame = 0
        for (letter in word) {
            output[frame * classes + alphabet.indexOf(letter)] = HIGH
            frame++
            output[frame * classes + letters] = HIGH
            frame++
        }
        while (frame < FRAMES) {
            output[frame * classes + letters] = HIGH
            frame++
        }
        return output
    }

    private companion object {
        const val FRAMES = 32
        const val HIGH = 0f
        const val LOW = -20f
    }
}
