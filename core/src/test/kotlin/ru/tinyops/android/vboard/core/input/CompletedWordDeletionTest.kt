package ru.tinyops.android.vboard.core.input

import ru.tinyops.android.vboard.core.dict.TapSuggestions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompletedWordDeletionTest {
    private val editor = FakeEditor()
    private val logic =
        InputLogic(
            completions = { _, _ -> emptyList() },
            onSuggestions = {},
            tapSuggestions = { typed, _, _ ->
                if (typed == "helo") {
                    TapSuggestions(listOf("hello"), autocorrect = "hello")
                } else {
                    TapSuggestions(emptyList())
                }
            },
        )

    @Test
    fun `committed backspace completes a word before removing its preceding space`() {
        logic.suggestionsAllowed = false
        editor.commitText("первое второе")

        repeat("второе".length - 1) { assertFalse(backspace()) }
        assertTrue(backspace())
        assertEquals("первое ", editor.toString())
        assertFalse(backspace())
    }

    @Test
    fun `a composing word completes only when its last character is removed`() {
        editor.commitText("первое ")
        "второе".forEach { logic.typeCharacter(editor, it.toString()) }

        repeat("второе".length - 1) { assertFalse(backspace()) }
        assertTrue(backspace())
        assertEquals("первое ", editor.toString())
    }

    @Test
    fun `removing a whole swipe word completes it on that step`() {
        editor.commitText("первое ")
        logic.commitGesture(editor, listOf("второе"))

        assertTrue(backspace())
        assertEquals("первое ", editor.toString())
    }

    @Test
    fun `neither a partial hyphenated or apostrophized word nor its joiner counts`() {
        listOf("a-b", "a'b", "a’b").forEach { word ->
            editor.commitText(word)

            assertFalse(backspace(), word)
            assertFalse(backspace(), word)
            assertTrue(backspace(), word)
            assertEquals("", editor.toString())
        }
    }

    @Test
    fun `a remaining word suffix on the right prevents completion`() {
        editor.commitText("a-b")
        editor.cursor = 1

        assertFalse(backspace())
        assertEquals("-b", editor.toString())
    }

    @Test
    fun `undoing autocorrect does not complete a deletion`() {
        "helo".forEach { logic.typeCharacter(editor, it.toString()) }
        logic.typeSpace(editor, nowMillis = 0)
        assertEquals("hello ", editor.toString())

        assertFalse(backspace())
        assertEquals("helo", editor.toString())
    }

    @Test
    fun `a deferred backspace is reported once the editor confirms the deletion`() {
        val deferredEditor =
            object : TextEditor by editor {
                override fun sendBackspace() = Unit
            }
        editor.commitText("word A")

        assertFalse(backspace(deferredEditor))
        assertFalse(logic.confirmCompletedWordDeletion(deferredEditor))
        editor.cursor--
        assertFalse(logic.confirmCompletedWordDeletion(deferredEditor))
        editor.cursor++
        editor.sendBackspace()
        assertTrue(logic.confirmCompletedWordDeletion(deferredEditor))
        assertFalse(logic.confirmCompletedWordDeletion(deferredEditor))
    }

    @Test
    fun `typing after a deferred backspace discards its confirmation`() {
        val deferredEditor =
            object : TextEditor by editor {
                override fun sendBackspace() = Unit
            }
        editor.commitText("a")
        assertFalse(backspace(deferredEditor))

        logic.typeCharacter(deferredEditor, "b")
        editor.text.setLength(0)
        editor.cursor = 0
        assertFalse(logic.confirmCompletedWordDeletion(deferredEditor))
    }

    @Test
    fun `the editor can withhold surrounding text without blocking deletion`() {
        val restrictedEditor =
            object : TextEditor by editor {
                override fun textAfterCursor(length: Int): CharSequence? = null
            }
        editor.commitText("a")

        assertFalse(backspace(restrictedEditor))
        assertEquals("", editor.toString())
    }

    @Test
    fun `word deletion reads both sides around the cursor in one request`() {
        var aroundCalls = 0
        val providerEditor =
            object : TextEditor by editor, SurroundingTextProvider {
                override fun textAroundCursor(
                    beforeLength: Int,
                    afterLength: Int,
                ): TextAround {
                    aroundCalls++
                    return TextAround(editor.textBeforeCursor(beforeLength), editor.textAfterCursor(afterLength))
                }

                override fun textBeforeCursor(length: Int): CharSequence? = error("separate lookup")

                override fun textAfterCursor(length: Int): CharSequence? = error("separate lookup")
            }
        logic.suggestionsAllowed = false
        editor.commitText("word A")

        assertTrue(backspace(providerEditor))
        assertEquals(2, aroundCalls)
        assertEquals("word ", editor.toString())
    }

    private fun backspace(target: TextEditor = editor): Boolean =
        logic.deleteBy(target, DeleteHoldMode.CHARACTERS, detectCompletedWord = true)
}
