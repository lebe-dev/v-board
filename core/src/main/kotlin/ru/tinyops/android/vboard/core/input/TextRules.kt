package ru.tinyops.android.vboard.core.input

import java.util.Locale

/** Pure text rules used by the input logic. */
object TextRules {
    private const val NO_SPACE_AFTER = "([{\"'«„“/-\n\t "
    private const val ATTACHED_PUNCTUATION = ",.!?;:…"
    private const val NO_ATTACH_BEFORE = "([{\\«„/-–—+=*<>|,.!?;:…"

    /** Letters and hyphens make up a word: `что-то`. */
    fun isInWord(c: Char): Boolean = c.isLetter() || c == '-'

    /** Whether [text] is a single punctuation mark that attaches directly to the preceding word. */
    fun isAttachedPunctuation(text: String): Boolean = text.length == 1 && text[0] in ATTACHED_PUNCTUATION

    /**
     * How many spaces immediately before the cursor should be removed when typing [typed]
     * punctuation, or 0 when the text before the cursor should stay unchanged.
     */
    fun spacesBeforePunctuation(
        textBefore: CharSequence?,
        typed: String,
    ): Int {
        if (!isAttachedPunctuation(typed) || textBefore.isNullOrEmpty()) return 0
        var i = textBefore.length
        while (i > 0 && textBefore[i - 1] == ' ') i--
        val spaces = textBefore.length - i
        if (spaces == 0 || i == 0) return 0
        val prev = textBefore[i - 1]
        if (prev.isWhitespace() || prev in NO_ATTACH_BEFORE) return 0
        return spaces
    }

    /**
     * Whether a word inserted after [textBefore] needs a separating space (the "phantom space"
     * inserted before a gesture word).
     */
    fun needsSpaceBefore(textBefore: CharSequence?): Boolean {
        if (textBefore.isNullOrEmpty()) return false
        val last = textBefore.last()
        return !last.isWhitespace() && last !in NO_SPACE_AFTER
    }

    /**
     * Whether a second space typed right after a space should turn into ". ": the text ends with
     * "word " (a letter or digit followed by exactly one space).
     */
    fun isDoubleSpacePeriod(textBefore: CharSequence?): Boolean {
        if (textBefore == null || textBefore.length < 2) return false
        val beforeSpace = textBefore[textBefore.length - 2]
        return textBefore.last() == ' ' && beforeSpace.isLetterOrDigit()
    }

    /**
     * How many characters before the cursor make up the last word together with the spaces after it.
     * A run of punctuation counts as a word, and a line break goes alone.
     */
    fun wordBeforeLength(textBefore: CharSequence?): Int {
        if (textBefore.isNullOrEmpty()) return 0
        val end = textBefore.length
        if (textBefore[end - 1] == '\n') return 1
        var i = end
        while (i > 0 && textBefore[i - 1].isWhitespace() && textBefore[i - 1] != '\n') i--
        if (i == 0 || textBefore[i - 1] == '\n') return end - i
        if (textBefore[i - 1].isWordPart()) {
            while (i > 0 && (textBefore[i - 1].isWordPart() || isJoiner(textBefore, i - 1))) i--
        } else {
            while (i > 0 && !textBefore[i - 1].isWhitespace() && !textBefore[i - 1].isWordPart()) i--
        }
        return end - i
    }

    /** Length of an entire word that one backspace can remove. */
    internal fun backspaceWordLength(
        before: CharSequence,
        composingLength: Int?,
    ): Int {
        if (before.lastOrNull()?.isWordPart() != true) return 0
        val length = wordBeforeLength(before)
        if (composingLength != null) return if (length == composingLength) length else 0
        val word = before.takeLast(length)
        return if (word.drop(1).all { it.isCombiningMark() }) length else 0
    }

    /** True when [after] continues a word from the other side of the cursor. */
    internal fun continuesWord(after: CharSequence): Boolean {
        val first = after.firstOrNull() ?: return false
        return first.isWordPart() || (first in WORD_JOINERS && after.getOrNull(1)?.isWordPart() == true)
    }

    private fun Char.isWordPart(): Boolean = isLetterOrDigit() || this == '_' || isCombiningMark()

    /** A hyphen or an apostrophe inside a word, as in "кто-то" or "don't". */
    private fun isJoiner(
        text: CharSequence,
        index: Int,
    ): Boolean = text[index] in WORD_JOINERS && index > 0 && text[index - 1].isWordPart()

    private const val WORD_JOINERS = "-'’"

    /** Applies the shift state to a lowercase word. */
    fun applyShift(
        word: String,
        shift: ShiftState,
        locale: Locale,
    ): String =
        when (shift) {
            ShiftState.OFF -> word
            ShiftState.ONCE -> word.replaceFirstChar { it.titlecase(locale) }
            ShiftState.LOCKED -> word.uppercase(locale)
        }

    /** Characters that are part of a word being composed. */
    fun isWordCharacter(text: String): Boolean = text.isNotEmpty() && text[0].isLetter() && text.all(::isComposableChar)

    /** Whether [c] can belong to a word being composed (a letter or a combining mark). */
    fun isComposableChar(c: Char): Boolean = c.isLetter() || c.isCombiningMark()

    private fun Char.isCombiningMark(): Boolean = Character.getType(this) == Character.NON_SPACING_MARK.toInt()

    /** Restores the user's capitalization of [typed] on a suggested [word]. */
    fun matchCase(
        word: String,
        typed: String,
        locale: Locale,
    ): String =
        when {
            typed.length > 1 && typed.all { !it.isLetter() || it.isUpperCase() } -> word.uppercase(locale)
            typed.firstOrNull()?.isUpperCase() == true -> word.replaceFirstChar { it.titlecase(locale) }
            else -> word
        }
}
