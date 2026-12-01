package ru.tinyops.android.vboard.core.gesture.govorun

import ru.tinyops.android.vboard.stt.lm.WordTrie
import kotlin.test.Test
import kotlin.test.assertEquals

class GovorunWordSearchTest {
    @Test
    fun `the CTC beam follows the emitted letters`() {
        val trie =
            WordTrie().apply {
                insert("ab", 0.0)
                insert("ac", 0.0)
            }
        val emissions = emissions("ab")

        assertEquals("ab", GovorunWordSearch(ALPHABET).search(emissions, trie.root).first())
    }

    @Test
    fun `a blank separates a repeated letter`() {
        val trie =
            WordTrie().apply {
                insert("a", 0.0)
                insert("aa", 0.0)
            }
        val emissions = emissions("aa")

        assertEquals("aa", GovorunWordSearch(ALPHABET).search(emissions, trie.root).first())
    }

    private fun emissions(word: String): FloatArray {
        val classes = ALPHABET.length + 1
        val result = FloatArray(FRAMES * classes) { LOW }
        var frame = 0
        for (letter in word) {
            result[frame * classes + ALPHABET.indexOf(letter)] = HIGH
            frame++
            result[frame * classes + ALPHABET.length] = HIGH
            frame++
        }
        while (frame < FRAMES) {
            result[frame * classes + ALPHABET.length] = HIGH
            frame++
        }
        return result
    }

    private companion object {
        const val ALPHABET = "abc"
        const val FRAMES = 32
        const val HIGH = 0f
        const val LOW = -20f
    }
}
