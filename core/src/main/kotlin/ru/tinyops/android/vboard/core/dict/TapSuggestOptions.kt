package ru.tinyops.android.vboard.core.dict

/**
 * Switches controlling manual-typing suggestions and typo corrections.
 *
 * @param corrections whether typo corrections are offered while typing a word
 * @param fuzzyPrefix whether completions are offered when a prefix contains a typo
 * @param twoEdits whether two-edit corrections are searched for longer words
 * @param spatialModel whether exact touch coordinates weigh letter substitutions
 * @param autocorrect whether a confident correction may be returned for space/punctuation replacement
 * @param minAutocorrectLength the shortest word, in letters, that autocorrect may replace; shorter words
 * keep their spelling and still get typo suggestions on the strip
 */
data class TapSuggestOptions(
    val corrections: Boolean = true,
    val fuzzyPrefix: Boolean = true,
    val twoEdits: Boolean = true,
    val spatialModel: Boolean = true,
    val autocorrect: Boolean = corrections,
    val minAutocorrectLength: Int = DEFAULT_MIN_AUTOCORRECT_LENGTH,
) {
    companion object {
        const val MIN_AUTOCORRECT_LENGTH = 2
        const val MAX_AUTOCORRECT_LENGTH = 5
        const val DEFAULT_MIN_AUTOCORRECT_LENGTH = 5
    }
}

/**
 * Suggestions for a word being typed manually.
 *
 * @param words lowercase candidates to display, best first
 * @param autocorrect confident lowercase correction to apply on space or punctuation, or null
 */
data class TapSuggestions(
    val words: List<String>,
    val autocorrect: String? = null,
)
