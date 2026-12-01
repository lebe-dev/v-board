package ru.tinyops.android.vboard.core.gesture.govorun

import ru.tinyops.android.vboard.stt.model.KeyboardLayout
import ru.tinyops.android.vboard.stt.model.TouchPoint
import kotlin.math.roundToInt

/** Prepares the 64 normalized samples and 64 key slots used by Govorun's swipe encoder. */
internal object GovorunGestureInput {
    private data class Geometry(
        val keys: List<ru.tinyops.android.vboard.stt.model.Key>,
        val left: Double,
        val top: Double,
        val width: Double,
        val height: Double,
    )

    private data class Trail(
        val times: DoubleArray,
        val xs: DoubleArray,
        val ys: DoubleArray,
        val count: Int,
        val duration: Double,
    )

    fun prepare(
        points: List<TouchPoint>,
        layout: KeyboardLayout,
        alphabet: String,
    ): GovorunSwipeInput? {
        if (points.size < 2) return null
        val geometry = geometry(layout, alphabet) ?: return null
        val trail = trail(points, geometry) ?: return null
        val sampled = sample(trail) ?: return null
        val keyCenters = FloatArray(KEY_SLOTS * 2)
        val active = BooleanArray(KEY_SLOTS)
        geometry.keys.forEachIndexed { index, key ->
            keyCenters[index * 2] = ((key.centerX - geometry.left) / geometry.width).toFloat()
            keyCenters[index * 2 + 1] = ((key.centerY - geometry.top) / geometry.height).toFloat()
            active[index] = true
        }
        return GovorunSwipeInput(sampled, keyCenters, active)
    }

    private fun geometry(
        layout: KeyboardLayout,
        alphabet: String,
    ): Geometry? {
        val keys = alphabet.map { layout.keyForCharacter(it) ?: return null }
        val left = keys.minOf { it.left.toDouble() }
        val top = keys.minOf { it.top.toDouble() }
        val width = keys.maxOf { it.right.toDouble() } - left
        val height = keys.maxOf { it.bottom.toDouble() } - top
        return if (width > 0.0 && height > 0.0) Geometry(keys, left, top, width, height) else null
    }

    private fun trail(
        points: List<TouchPoint>,
        geometry: Geometry,
    ): Trail? {
        val times = DoubleArray(points.size)
        val xs = DoubleArray(points.size)
        val ys = DoubleArray(points.size)
        var count = 0
        for (index in points.indices) {
            val point = points[index]
            if (!valid(point, points.getOrNull(index - 1))) return null
            if (index < points.lastIndex && point.timeMillis == points[index + 1].timeMillis) continue
            times[count] = point.timeMillis
            xs[count] = (point.x - geometry.left) / geometry.width
            ys[count] = (point.y - geometry.top) / geometry.height
            count++
        }
        if (count < 2) return null
        val start = times[0]
        val duration = times[count - 1] - start
        if (duration <= 0.0 || duration > MAX_DURATION_MILLIS) return null
        for (index in 0 until count) times[index] -= start
        return Trail(times, xs, ys, count, duration)
    }

    private fun valid(
        point: TouchPoint,
        previous: TouchPoint?,
    ): Boolean =
        point.x.isFinite() &&
            point.y.isFinite() &&
            point.timeMillis.isFinite() &&
            (previous == null || point.timeMillis >= previous.timeMillis)

    private fun sample(trail: Trail): FloatArray? {
        val samples = maxOf(2, (trail.duration / FRAME_MILLIS).roundToInt() + 1)
        val atX = DoubleArray(samples)
        val atY = DoubleArray(samples)
        var segment = 0
        for (sample in 0 until samples) {
            val time = trail.duration * sample / (samples - 1)
            while (segment + 1 < trail.count - 1 && trail.times[segment + 1] < time) segment++
            val span = trail.times[segment + 1] - trail.times[segment]
            if (span <= 0.0) return null
            val fraction = (time - trail.times[segment]) / span
            atX[sample] = trail.xs[segment] + fraction * (trail.xs[segment + 1] - trail.xs[segment])
            atY[sample] = trail.ys[segment] + fraction * (trail.ys[segment + 1] - trail.ys[segment])
        }
        return spread(atX, atY)
    }

    private fun spread(
        atX: DoubleArray,
        atY: DoubleArray,
    ): FloatArray {
        val sampled = FloatArray(INPUT_SAMPLES * 2)
        for (sample in 0 until INPUT_SAMPLES) {
            val index = (atX.lastIndex) * sample / (INPUT_SAMPLES - 1.0)
            val first = minOf(index.toInt(), atX.lastIndex - 1)
            val fraction = index - first
            sampled[sample] = (atX[first] + fraction * (atX[first + 1] - atX[first])).toFloat()
            sampled[INPUT_SAMPLES + sample] = (atY[first] + fraction * (atY[first + 1] - atY[first])).toFloat()
        }
        return sampled
    }

    private const val INPUT_SAMPLES = 64
    private const val KEY_SLOTS = 64
    private const val FRAME_MILLIS = 1000.0 / 60.0
    private const val MAX_DURATION_MILLIS = 30_000.0
}
