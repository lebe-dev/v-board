package ru.tinyops.android.vboard.core.input

/** Surrounding text expected after a backspace removes a complete word. */
internal class WordDeletion private constructor(
    private val before: String,
    private val after: String,
) {
    fun matches(editor: TextEditor): Boolean {
        val around = readAround(editor, before.length.coerceAtLeast(1), WORD_LOOKAHEAD) ?: return false
        return around.before.toString() == before && around.after.toString() == after
    }

    companion object {
        fun capture(
            editor: TextEditor,
            enabled: Boolean,
            composingLength: Int? = null,
        ): WordDeletion? {
            if (!enabled) return null
            val lookback = maxOf(WORD_LOOKBACK, (composingLength ?: 0) + 2)
            val around = readAround(editor, lookback, WORD_LOOKAHEAD) ?: return null
            val before = around.before.toString()
            val wordLength = TextRules.backspaceWordLength(before, composingLength)
            if (wordLength == 0 || wordLength == lookback) return null
            val after = around.after.toString()
            if (TextRules.continuesWord(after)) return null
            return WordDeletion(before.dropLast(wordLength), after)
        }

        /** Reads both sides in one call when the editor supports it; null when it withholds either side. */
        private fun readAround(
            editor: TextEditor,
            before: Int,
            after: Int,
        ): TextAround? {
            if (editor is SurroundingTextProvider) return editor.textAroundCursor(before, after)
            val prefix = editor.textBeforeCursor(before) ?: return null
            val suffix = editor.textAfterCursor(after) ?: return null
            return TextAround(prefix, suffix)
        }

        private const val WORD_LOOKBACK = 64
        private const val WORD_LOOKAHEAD = 2
    }
}
