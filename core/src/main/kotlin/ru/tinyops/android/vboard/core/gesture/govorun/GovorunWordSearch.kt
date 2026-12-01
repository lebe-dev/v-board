package ru.tinyops.android.vboard.core.gesture.govorun

import ru.tinyops.android.vboard.core.dict.BigramTable
import ru.tinyops.android.vboard.stt.lm.TrieNode
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.pow

/** Govorun's CTC prefix beam search, adapted to the project's in-memory word trie. */
internal class GovorunWordSearch(
    private val alphabet: String,
    private val beamWidth: Int = 100,
) {
    init {
        require(alphabet.isNotEmpty()) { "alphabet must not be empty" }
        require(beamWidth > 0) { "beamWidth must be positive" }
    }

    private data class Prefix(
        val text: String,
        val node: TrieNode,
        val last: Int?,
        val blank: Double,
        val nonblank: Double,
    ) {
        val total: Double get() = logAdd(blank, nonblank)
    }

    fun search(
        emissions: FloatArray,
        root: TrieNode,
        context: BigramTable.Context? = null,
        limit: Int = 4,
    ): List<String> {
        require(limit > 0) { "limit must be positive" }
        val classes = alphabet.length + 1
        require(emissions.size == FRAMES * classes) { "Unexpected Govorun emission shape" }
        require(emissions.all(Float::isFinite)) { "Non-finite Govorun emissions" }
        var current = listOf(Prefix("", root, null, 0.0, Double.NEGATIVE_INFINITY))
        repeat(FRAMES) { frame ->
            val row = frame * classes
            val next = LinkedHashMap<String, Prefix>(beamWidth * 2)
            for (prefix in current) {
                merge(
                    next,
                    prefix.copy(
                        blank = prefix.total + emissions[row + alphabet.length],
                        nonblank =
                            prefix.last?.let { prefix.nonblank + emissions[row + it] }
                                ?: Double.NEGATIVE_INFINITY,
                    ),
                )
                for (token in alphabet.indices) {
                    val source = if (prefix.last == token) prefix.blank else prefix.total
                    if (!source.isFinite()) continue
                    for (letter in actualLetters(alphabet[token])) {
                        val child = prefix.node.child(letter) ?: continue
                        merge(
                            next,
                            Prefix(
                                text = prefix.text + letter,
                                node = child,
                                last = token,
                                blank = Double.NEGATIVE_INFINITY,
                                nonblank = source + emissions[row + token],
                            ),
                        )
                    }
                }
            }
            current =
                next.values
                    .sortedWith(compareByDescending<Prefix> { pruningScore(it) }.thenBy { it.text })
                    .take(beamWidth)
        }
        return current
            .asSequence()
            .filter { it.node.isWord }
            .map { prefix ->
                val word = checkNotNull(prefix.node.word)
                val score =
                    prefix.total /
                        word.length
                            .coerceAtLeast(1)
                            .toDouble()
                            .pow(LENGTH_POWER) +
                        LENGTH_BONUS * word.length +
                        FREQUENCY_WEIGHT * ln1p(prefix.node.frequency) +
                        CONTEXT_WEIGHT * (context?.association(word) ?: 0.0)
                word to score
            }.sortedByDescending { it.second }
            .distinctBy { it.first }
            .take(limit)
            .map { it.first }
            .toList()
    }

    private fun merge(
        target: MutableMap<String, Prefix>,
        incoming: Prefix,
    ) {
        val existing = target[incoming.text]
        target[incoming.text] =
            if (existing == null) {
                incoming
            } else {
                incoming.copy(
                    blank = logAdd(existing.blank, incoming.blank),
                    nonblank = logAdd(existing.nonblank, incoming.nonblank),
                )
            }
    }

    private fun actualLetters(letter: Char): CharArray =
        when (letter) {
            'е' -> charArrayOf('е', 'ё')
            'ь' -> charArrayOf('ь', 'ъ')
            else -> charArrayOf(letter)
        }

    private fun pruningScore(prefix: Prefix): Double =
        prefix.total /
            prefix.text.length
                .coerceAtLeast(1)
                .toDouble()
                .pow(PRUNING_POWER) +
            PRUNING_BONUS * prefix.text.length

    private companion object {
        const val FRAMES = 32
        const val LENGTH_POWER = 0.1
        const val LENGTH_BONUS = 2.1745
        const val FREQUENCY_WEIGHT = 0.5
        const val CONTEXT_WEIGHT = 0.5
        const val PRUNING_POWER = 0.1902
        const val PRUNING_BONUS = 1.0382

        fun logAdd(
            left: Double,
            right: Double,
        ): Double {
            if (left == Double.NEGATIVE_INFINITY) return right
            if (right == Double.NEGATIVE_INFINITY) return left
            val high = maxOf(left, right)
            return high + ln(exp(left - high) + exp(right - high))
        }
    }
}
