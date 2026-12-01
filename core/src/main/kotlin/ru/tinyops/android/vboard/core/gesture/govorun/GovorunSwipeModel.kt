package ru.tinyops.android.vboard.core.gesture.govorun

/** Layout-independent input expected by Govorun's FUTO Swipe encoder. */
data class GovorunSwipeInput(
    val points: FloatArray,
    val keys: FloatArray,
    val activeKeys: BooleanArray,
)

/** Produces 32 frames of CTC log emissions for the active alphabet and its blank token. */
fun interface GovorunSwipeModel {
    fun emissions(
        input: GovorunSwipeInput,
        letters: Int,
    ): FloatArray
}
