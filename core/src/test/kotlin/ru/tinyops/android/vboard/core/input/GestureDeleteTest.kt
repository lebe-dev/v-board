package ru.tinyops.android.vboard.core.input

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GestureDeleteTest {
    private val dictionary = listOf("world", "word", "work", "good")
    private var suggestions: List<String> = emptyList()
    private var completedAfter: String? = null
    private val editor = FakeEditor()
    private lateinit var logic: InputLogic

    @BeforeTest
    fun setUp() {
        logic =
            InputLogic(
                completions = { prefix, before ->
                    completedAfter = before
                    dictionary.filter { it.startsWith(prefix) }
                },
                onSuggestions = { suggestions = it },
            )
    }

    @Test
    fun `backspace after a swiped word deletes the whole word by default`() {
        logic.commitGesture(editor, listOf("world", "word"))
        assertEquals("world", editor.toString())
        logic.backspace(editor)
        assertEquals("", editor.toString())
        assertFalse(logic.isComposing)
    }

    @Test
    fun `backspace after a swiped word deletes one letter when deleteGestureByLetter is enabled`() {
        logic.deleteGestureByLetter = true
        for (ch in "good") logic.typeCharacter(editor, ch.toString())
        logic.commitGesture(editor, listOf("world", "word"))
        assertEquals("good world", editor.toString())
        assertTrue(logic.isComposingGesture)

        logic.backspace(editor)
        assertEquals("good worl", editor.toString())
        assertTrue(logic.isComposing)
        assertFalse(logic.isComposingGesture)
        assertEquals("good ", completedAfter)
        assertEquals(listOf("world", "worl"), suggestions)

        logic.backspace(editor)
        assertEquals("good wor", editor.toString())

        logic.typeCharacter(editor, "d")
        assertEquals("good word", editor.toString())
    }

    @Test
    fun `deleting the only letter of a swiped word clears composing when deleteGestureByLetter is enabled`() {
        logic.deleteGestureByLetter = true
        logic.commitGesture(editor, listOf("a"))
        logic.backspace(editor)
        assertEquals("", editor.toString())
        assertFalse(logic.isComposing)
        assertTrue(suggestions.isEmpty())
    }
}
