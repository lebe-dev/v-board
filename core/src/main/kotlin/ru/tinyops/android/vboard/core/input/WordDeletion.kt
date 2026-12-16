package ru.tinyops.android.vboard.core.input

/** Surrounding text expected after a backspace removes a complete word. */
internal class WordDeletion private constructor(
    private val before: String,
    private val after: String,
) {
    fun matches(editor: TextEditor): Boolean =
        editor.textBeforeCursor(before.length.coerceAtLeast(1))?.toString() == before &&
            editor.textAfterCursor(WORD_LOOKAHEAD)?.toString() == after

    companion object {
        fun capture(
            editor: TextEditor,
            enabled: Boolean,
            composingLength: Int? = null,
        ): WordDeletion? {
            if (!enabled) return null
            val lookback = maxOf(WORD_LOOKBACK, (composingLength ?: 0) + 2)
            val before = editor.textBeforeCursor(lookback)?.toString() ?: return null
            val wordLength = TextRules.backspaceWordLength(before, composingLength)
            if (wordLength == 0 || wordLength == lookback) return null
            val after = editor.textAfterCursor(WORD_LOOKAHEAD)?.toString() ?: return null
            if (TextRules.continuesWord(after)) return null
            return WordDeletion(before.dropLast(wordLength), after)
        }

        private const val WORD_LOOKBACK = 64
        private const val WORD_LOOKAHEAD = 2
    }
}
