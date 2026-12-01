package ru.tinyops.android.vboard

import org.pytorch.executorch.EValue
import org.pytorch.executorch.Module
import org.pytorch.executorch.Tensor
import ru.tinyops.android.vboard.core.gesture.govorun.GovorunSwipeInput
import ru.tinyops.android.vboard.core.gesture.govorun.GovorunSwipeModel

/** Runs the layout-independent FUTO Swipe encoder shipped by Govorun. */
internal class ExecuTorchGovorunSwipeModel(
    private val module: Module,
) : GovorunSwipeModel {
    init {
        module.loadMethod(METHOD)
    }

    override fun emissions(
        input: GovorunSwipeInput,
        letters: Int,
    ): FloatArray {
        require(letters in 1 until BLANK) { "Unsupported Govorun alphabet size" }
        require(input.points.size == SAMPLES.toInt() * 2) { "Unexpected Govorun point input" }
        require(input.keys.size == KEY_SLOTS.toInt() * 2) { "Unexpected Govorun key input" }
        require(input.activeKeys.size == KEY_SLOTS.toInt()) { "Unexpected Govorun key mask" }
        val raw =
            module
                .execute(
                    METHOD,
                    EValue.from(Tensor.fromBlob(input.points, longArrayOf(1, 2, SAMPLES))),
                    EValue.from(Tensor.fromBlob(input.keys, longArrayOf(1, KEY_SLOTS, 2))),
                    EValue.from(BoolTensor(input.activeKeys)),
                ).first()
                .toTensor()
                .dataAsFloatArray
        check(raw.size == FRAMES * RAW_CLASSES) { "Unexpected Govorun model output" }
        val classes = letters + 1
        return FloatArray(FRAMES * classes).also { selected ->
            repeat(FRAMES) { frame ->
                System.arraycopy(raw, frame * RAW_CLASSES, selected, frame * classes, letters)
                selected[frame * classes + letters] = raw[frame * RAW_CLASSES + BLANK]
            }
        }
    }

    private companion object {
        const val METHOD = "forward"
        const val SAMPLES = 64L
        const val KEY_SLOTS = 64L
        const val FRAMES = 32
        const val RAW_CLASSES = 65
        const val BLANK = 64
    }
}
