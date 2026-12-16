package ru.tinyops.android.vboard.core.input

import kotlin.test.Test
import kotlin.test.assertEquals

private class ReopenTestEditor(
    private val supportsComposingRegion: Boolean,
) : TextEditor,
    ComposingRegionEditor {
    val text = StringBuilder()
    var cursor = 0
    var composingStart = -1
    var composingEnd = -1
    var batchDepth = 0
    val unbatchedCursors = ArrayList<Int>()

    val composing: String
        get() = if (composingStart < 0) "" else text.substring(composingStart, composingEnd)

    override fun textBeforeCursor(length: Int): CharSequence = text.substring(maxOf(0, cursor - length), cursor)

    override fun textAfterCursor(length: Int): CharSequence =
        text.substring(cursor, minOf(text.length, cursor + length))

    override fun replaceAroundCursor(
        before: Int,
        after: Int,
        text: CharSequence,
    ) {
        this.text.replace(cursor - before, cursor + after, text.toString())
        cursor = cursor - before + text.length
        composingStart = -1
        composingEnd = -1
        if (batchDepth == 0) unbatchedCursors.add(cursor)
    }

    override fun commitText(text: CharSequence) {
        val start = replaceComposing(text)
        cursor = start + text.length
        composingStart = -1
        composingEnd = -1
        if (batchDepth == 0) unbatchedCursors.add(cursor)
    }

    override fun setComposingText(text: CharSequence) {
        val start = replaceComposing(text)
        cursor = start + text.length
        if (text.isEmpty()) {
            composingStart = -1
            composingEnd = -1
        } else {
            composingStart = start
            composingEnd = start + text.length
        }
        if (batchDepth == 0) unbatchedCursors.add(cursor)
    }

    override fun setComposingRegionBeforeCursor(length: Int): Boolean {
        if (!supportsComposingRegion || length <= 0 || cursor < length) return false
        composingStart = cursor - length
        composingEnd = cursor
        return true
    }

    override fun finishComposingText() {
        composingStart = -1
        composingEnd = -1
    }

    override fun sendBackspace() {
        if (cursor == 0) return
        text.deleteCharAt(cursor - 1)
        cursor--
        if (batchDepth == 0) unbatchedCursors.add(cursor)
    }

    override fun sendEnter() = commitText("\n")

    override fun beginBatchEdit() {
        batchDepth++
    }

    override fun endBatchEdit() {
        if (batchDepth > 0) batchDepth--
        if (batchDepth == 0) unbatchedCursors.add(cursor)
    }

    private fun replaceComposing(replacement: CharSequence): Int {
        val start = if (composingStart >= 0) composingStart else cursor
        val end = if (composingStart >= 0) composingEnd else cursor
        text.replace(start, end, replacement.toString())
        return start
    }
}

class ReopenWordTest {
    @Test
    fun `reopening a word by backspace keeps the whole edit in one batch`() {
        val editor = ReopenTestEditor(supportsComposingRegion = false)
        val logic = InputLogic(completions = { _, _ -> emptyList() }, onSuggestions = {})
        editor.text.append("say hello")
        editor.cursor = 9

        logic.backspace(editor)

        assertEquals("say hell", editor.text.toString())
        assertEquals("hell", editor.composing)
        assertEquals(listOf(8), editor.unbatchedCursors)
    }

    @Test
    fun `typing continues without duplication when the editor finishes composing in place`() {
        val editor = ReopenTestEditor(supportsComposingRegion = false)
        val logic = InputLogic(completions = { _, _ -> emptyList() }, onSuggestions = {})
        "hel".forEach { logic.typeCharacter(editor, it.toString()) }
        editor.finishComposingText()
        logic.onSelectionChanged(editor, selectionStart = 3, selectionEnd = 3, candidatesEnd = -1)
        "lo".forEach { logic.typeCharacter(editor, it.toString()) }
        logic.typeSpace(editor, 100)
        assertEquals("hello ", editor.text.toString())
    }

    @Test
    fun `lost composing region is restored without rewriting the prefix`() {
        val editor = ReopenTestEditor(supportsComposingRegion = true)
        val logic = InputLogic(completions = { _, _ -> emptyList() }, onSuggestions = {})
        logic.typeCharacter(editor, "а")
        editor.finishComposingText()
        logic.onSelectionChanged(editor, selectionStart = 1, selectionEnd = 1, candidatesEnd = -1)
        assertEquals("а", editor.composing)
        logic.typeCharacter(editor, "б")
        assertEquals("аб", editor.text.toString())
        assertEquals(listOf(1, 2), editor.unbatchedCursors)
    }

    @Test
    fun `reopening a word marks the composing region in place when supported`() {
        val editor = ReopenTestEditor(supportsComposingRegion = true)
        val logic = InputLogic(completions = { _, _ -> emptyList() }, onSuggestions = {})
        editor.text.append("say hello")
        editor.cursor = 9

        logic.backspace(editor)
        assertEquals("say hell", editor.text.toString())
        assertEquals("hell", editor.composing)
        assertEquals(listOf(8), editor.unbatchedCursors)

        logic.commitComposing(editor)
        editor.unbatchedCursors.clear()

        logic.typeCharacter(editor, "o")
        assertEquals("say hello", editor.text.toString())
        assertEquals("hello", editor.composing)
        assertEquals(listOf(9), editor.unbatchedCursors)
    }
}
