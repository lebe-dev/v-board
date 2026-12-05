package ru.tinyops.android.vboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import ru.tinyops.android.vboard.core.input.ArrowKey
import ru.tinyops.android.vboard.core.input.ComposingRegionEditor
import ru.tinyops.android.vboard.core.input.CursorEditor
import ru.tinyops.android.vboard.core.input.CursorWindow
import ru.tinyops.android.vboard.core.input.SurroundingTextProvider
import ru.tinyops.android.vboard.core.input.TextAround
import ru.tinyops.android.vboard.core.input.TextEditor

/** [TextEditor] and [CursorEditor] over the focused editor's [InputConnection]. */
internal class ConnectionEditor(
    private val ic: InputConnection,
    private val service: InputMethodService,
) : TextEditor,
    CursorEditor,
    SurroundingTextProvider,
    ComposingRegionEditor {
    override fun textBeforeCursor(length: Int): CharSequence? = ic.getTextBeforeCursor(length, 0)

    override fun textAfterCursor(length: Int): CharSequence? = ic.getTextAfterCursor(length, 0)

    override fun textAroundCursor(
        beforeLength: Int,
        afterLength: Int,
    ): TextAround {
        val surrounding =
            ic.getSurroundingText(beforeLength, afterLength, 0)
                ?: return TextAround(textBeforeCursor(beforeLength) ?: "", textAfterCursor(afterLength) ?: "")
        val text = surrounding.text
        val start = minOf(surrounding.selectionStart, surrounding.selectionEnd).coerceIn(0, text.length)
        val end = maxOf(surrounding.selectionStart, surrounding.selectionEnd).coerceIn(0, text.length)
        return TextAround(text.subSequence(0, start), text.subSequence(end, text.length))
    }

    override fun replaceAroundCursor(
        before: Int,
        after: Int,
        text: CharSequence,
    ) {
        ic.beginBatchEdit()
        ic.deleteSurroundingText(before, after)
        if (text.isNotEmpty()) ic.commitText(text, 1)
        ic.endBatchEdit()
    }

    override fun commitText(text: CharSequence) {
        ic.commitText(text, 1)
    }

    override fun setComposingText(text: CharSequence) {
        ic.setComposingText(text, 1)
    }

    override fun setComposingRegionBeforeCursor(length: Int): Boolean {
        if (length <= 0) return false
        val window = cursorWindow(length) ?: return false
        if (window.offset < 0 || window.selectionStart != window.selectionEnd) return false
        val end = window.offset + window.selectionStart
        val start = end - length
        if (start < 0) return false
        return ic.setComposingRegion(start, end)
    }

    override fun finishComposingText() {
        ic.finishComposingText()
    }

    override fun sendBackspace() = service.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)

    // sendKeyChar('\n') performs the editor action when there is one, otherwise sends enter.
    override fun sendEnter() = service.sendKeyChar('\n')

    override fun beginBatchEdit() {
        ic.beginBatchEdit()
    }

    override fun endBatchEdit() {
        ic.endBatchEdit()
    }

    override fun cursorWindow(length: Int): CursorWindow? =
        ic.getSurroundingText(length, length, 0)?.let {
            CursorWindow(it.text, it.selectionStart, it.selectionEnd, it.offset)
        }

    override fun setCursor(offset: Int) {
        ic.setSelection(offset, offset)
    }

    override fun sendArrow(key: ArrowKey) =
        service.sendDownUpKeyEvents(
            when (key) {
                ArrowKey.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                ArrowKey.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                ArrowKey.UP -> KeyEvent.KEYCODE_DPAD_UP
                ArrowKey.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
            },
        )
}
