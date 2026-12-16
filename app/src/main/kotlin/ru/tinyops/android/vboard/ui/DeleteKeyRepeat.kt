package ru.tinyops.android.vboard.ui

import android.os.Handler
import android.os.SystemClock
import ru.tinyops.android.vboard.core.input.DeleteHoldMode

internal class DeleteKeyRepeat(
    private val handler: Handler,
    private val listener: () -> KeyboardView.DeleteListener?,
    private val onClear: () -> Unit,
) {
    var mode = DeleteHoldMode.CHARACTERS
    var wordIntervalMillis = WORD_REPEAT_INTERVAL_MILLIS
    var wordPauseMillis = 0L

    val detectsCompletedWord: Boolean
        get() = mode == DeleteHoldMode.CHARACTERS && wordPauseMillis > 0

    private var repeat: Runnable? = null
    private var repeatAtMillis = 0L

    fun start(completedWordOnPress: Boolean) {
        cancel()
        val holdMode = mode
        if (holdMode == DeleteHoldMode.NONE) return
        val runnable =
            object : Runnable {
                override fun run() {
                    val detectCompletedWord = holdMode == DeleteHoldMode.CHARACTERS && detectsCompletedWord
                    if (detectCompletedWord && listener()?.confirmCompletedWordDeletion() == true) {
                        if (repeat === this) schedule(this, wordPauseMillis)
                        return
                    }
                    val completedWord = listener()?.onDelete(holdMode, detectCompletedWord) == true
                    if (repeat !== this) return
                    when (holdMode) {
                        DeleteHoldMode.ALL -> {
                            repeat = null
                            onClear()
                        }
                        DeleteHoldMode.WORDS -> schedule(this, wordIntervalMillis)
                        else -> schedule(this, delayAfterDeletion(REPEAT_INTERVAL_MILLIS, completedWord))
                    }
                }
            }
        repeat = runnable
        val delay = if (holdMode == DeleteHoldMode.ALL) CLEAR_HOLD_MILLIS else REPEAT_START_MILLIS
        schedule(runnable, delayAfterDeletion(delay, completedWordOnPress))
    }

    /** Extends a repeat deadline if the editor confirmed deletion asynchronously. */
    fun onWordDeletionConfirmed() {
        val runnable = repeat ?: return
        if (!detectsCompletedWord) return
        val pauseUntil = SystemClock.uptimeMillis() + wordPauseMillis
        if (pauseUntil <= repeatAtMillis) return
        handler.removeCallbacks(runnable)
        repeatAtMillis = pauseUntil
        handler.postAtTime(runnable, repeatAtMillis)
    }

    fun cancel() {
        repeat?.let { handler.removeCallbacks(it) }
        repeat = null
    }

    private fun delayAfterDeletion(
        delayMillis: Long,
        completedWord: Boolean,
    ): Long = if (completedWord) maxOf(delayMillis, wordPauseMillis) else delayMillis

    private fun schedule(
        runnable: Runnable,
        delayMillis: Long,
    ) {
        repeatAtMillis = SystemClock.uptimeMillis() + delayMillis
        handler.postAtTime(runnable, repeatAtMillis)
    }

    private companion object {
        const val REPEAT_START_MILLIS = 400L
        const val REPEAT_INTERVAL_MILLIS = 50L
        const val WORD_REPEAT_INTERVAL_MILLIS = 150L
        const val CLEAR_HOLD_MILLIS = 800L
    }
}
