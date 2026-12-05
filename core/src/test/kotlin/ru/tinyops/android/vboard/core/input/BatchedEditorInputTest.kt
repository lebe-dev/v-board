package ru.tinyops.android.vboard.core.input

import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Mimics a buffered InputConnection that applies batch edits only on the outermost endBatchEdit. */
private class BatchedTextEditor : TextEditor {
    private val text = StringBuilder()
    private var cursor = 0
    private var composingStart = -1
    private var composingEnd = -1
    private var batchDepth = 0
    private val pending = ArrayList<() -> Unit>()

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
        val snapshot = text.toString()
        runOrQueue {
            this.text.replace(cursor - before, cursor + after, snapshot)
            cursor = cursor - before + snapshot.length
            composingStart = -1
            composingEnd = -1
        }
    }

    override fun commitText(text: CharSequence) {
        val snapshot = text.toString()
        runOrQueue {
            replaceComposing(snapshot)
            composingStart = -1
            composingEnd = -1
        }
    }

    override fun setComposingText(text: CharSequence) {
        val snapshot = text.toString()
        runOrQueue {
            val start = replaceComposing(snapshot)
            if (snapshot.isEmpty()) {
                composingStart = -1
                composingEnd = -1
            } else {
                composingStart = start
                composingEnd = start + snapshot.length
            }
        }
    }

    override fun finishComposingText() =
        runOrQueue {
            composingStart = -1
            composingEnd = -1
        }

    override fun sendBackspace() =
        runOrQueue {
            if (cursor > 0) {
                text.deleteCharAt(cursor - 1)
                cursor--
            }
        }

    override fun sendEnter() = commitText("\n")

    override fun beginBatchEdit() {
        batchDepth++
    }

    override fun endBatchEdit() {
        if (batchDepth > 0) batchDepth--
        if (batchDepth == 0) {
            val actions = pending.toList()
            pending.clear()
            actions.forEach { it() }
        }
    }

    private fun runOrQueue(action: () -> Unit) {
        if (batchDepth > 0) pending.add(action) else action()
    }

    private fun replaceComposing(replacement: String): Int {
        val start = if (composingStart >= 0) composingStart else cursor
        val end = if (composingStart >= 0) composingEnd else cursor
        text.replace(start, end, replacement)
        cursor = start + replacement.length
        return start
    }

    override fun toString(): String = text.toString()
}

class BatchedEditorInputTest {
    private val followers = mapOf("good" to listOf("morning", "luck"))
    private var suggestions: List<String> = emptyList()
    private var completedAfter: String? = null
    private lateinit var editor: BatchedTextEditor
    private lateinit var logic: InputLogic

    @BeforeTest
    fun setUp() {
        editor = BatchedTextEditor()
        logic =
            InputLogic(
                completions = { _, before ->
                    completedAfter = before
                    emptyList()
                },
                onSuggestions = { suggestions = it },
                predictions = { before -> followers[before.trimEnd().substringAfterLast(' ').lowercase()].orEmpty() },
            )
    }

    @Test
    fun `manual typing right after slide to type does not merge words in a batched editor`() {
        logic.locale = Locale.forLanguageTag("ru")
        logic.shift.onTap(0)
        logic.commitGesture(editor, listOf("по"))
        logic.startGesture(editor)
        logic.commitGesture(editor, listOf("умолчанию"))
        logic.startGesture(editor)
        logic.commitGesture(editor, listOf("это"))

        for (ch in "привет") logic.typeCharacter(editor, ch.toString())

        assertEquals("По умолчанию это привет", editor.toString())
        assertEquals("привет", editor.composing)
        assertEquals("По умолчанию это ", completedAfter)
    }

    @Test
    fun `space offers next words immediately in a batched editor`() {
        for (ch in "good") logic.typeCharacter(editor, ch.toString())
        logic.typeSpace(editor, 0)
        assertEquals("good ", editor.toString())
        assertEquals(listOf("morning", "luck"), suggestions)
    }
}
