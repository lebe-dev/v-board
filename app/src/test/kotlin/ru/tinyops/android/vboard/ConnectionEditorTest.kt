package ru.tinyops.android.vboard

import android.app.Activity
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.text.Selection
import android.text.SpanWatcher
import android.text.Spannable
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.widget.EditText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ru.tinyops.android.vboard.core.input.InputLogic

/** Verifies [ConnectionEditor] keeps the cursor from jumping when reopening a word in a real [EditText]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConnectionEditorTest {
    private lateinit var field: EditText
    private lateinit var baseConnection: InputConnection
    private lateinit var service: InputMethodService

    @Before
    fun setUp() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        field = EditText(activity)
        field.inputType = InputType.TYPE_CLASS_TEXT
        activity.setContentView(field)
        field.requestFocus()
        baseConnection = requireNotNull(field.onCreateInputConnection(EditorInfo()))
        service = Robolectric.buildService(InputMethodService::class.java).create().get()
    }

    @Test
    fun `editing a word ending does not jump the cursor to the word start`() {
        field.setText("say hello")
        field.setSelection(9)

        val observedSelections = ArrayList<Int>()
        var deletedWholeWord = false
        val trackedIc =
            object : InputConnectionWrapper(baseConnection, false) {
                override fun deleteSurroundingText(
                    beforeLength: Int,
                    afterLength: Int,
                ): Boolean {
                    if (beforeLength > 1) deletedWholeWord = true
                    return super.deleteSurroundingText(beforeLength, afterLength)
                }

                override fun endBatchEdit(): Boolean {
                    val ended = super.endBatchEdit()
                    observedSelections.add(field.selectionStart)
                    return ended
                }
            }
        field.text.setSpan(
            object : SpanWatcher {
                override fun onSpanAdded(
                    text: Spannable,
                    what: Any,
                    start: Int,
                    end: Int,
                ) = Unit

                override fun onSpanRemoved(
                    text: Spannable,
                    what: Any,
                    start: Int,
                    end: Int,
                ) = Unit

                override fun onSpanChanged(
                    text: Spannable,
                    what: Any,
                    ostart: Int,
                    oend: Int,
                    nstart: Int,
                    nend: Int,
                ) {
                    if (what === Selection.SELECTION_START) observedSelections.add(nstart)
                }
            },
            0,
            field.text.length,
            Spannable.SPAN_INCLUSIVE_INCLUSIVE,
        )

        val editor = ConnectionEditor(trackedIc, service)
        val logic = InputLogic(completions = { _, _ -> emptyList() }, onSuggestions = {})

        logic.backspace(editor)
        assertEquals("say hell", field.text.toString())
        assertEquals(8, field.selectionStart)
        assertFalse(deletedWholeWord)
        assertFalse("Cursor jumped to word start: $observedSelections", 4 in observedSelections)

        observedSelections.clear()
        logic.commitComposing(editor)

        logic.typeCharacter(editor, "o")
        assertEquals("say hello", field.text.toString())
        assertEquals(9, field.selectionStart)
        assertFalse(deletedWholeWord)
        assertFalse("Cursor jumped to word start: $observedSelections", 4 in observedSelections)
    }
}
