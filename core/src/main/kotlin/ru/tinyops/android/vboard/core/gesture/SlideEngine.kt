package ru.tinyops.android.vboard.core.gesture

import ru.tinyops.android.vboard.core.layout.Language

/** The implementation that turns a finished gesture into words. */
enum class SlideEngine(
    val code: String,
) {
    /** The beam search decoder of the stt module. */
    DEFAULT("default"),

    /** The project's encoder-decoder model, trained for the Russian layout. */
    EXPERIMENTAL("experimental"),

    /** Govorun's FUTO Swipe encoder with a CTC beam search over the bundled dictionaries. */
    EXPERIMENTAL_V2("experimental-v2"),
    ;

    fun usesNeuralModel(language: Language): Boolean = this == EXPERIMENTAL && language == Language.RUSSIAN

    fun usesGovorunModel(): Boolean = this == EXPERIMENTAL_V2

    companion object {
        fun fromCode(code: String?): SlideEngine = entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}
