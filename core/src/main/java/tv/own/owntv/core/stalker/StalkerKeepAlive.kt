package tv.own.owntv.core.stalker

import kotlinx.coroutines.delay

/**
 * Lightweight Stalker session keep-alive helper (Batch 1.3).
 *
 * Sends a low-cost keep-alive ping every [intervalMs] (default 2 minutes) only while a Stalker
 * live stream is actively playing, and never tears down a working stream on a transient ping error.
 */
object StalkerKeepAlive {
    const val DEFAULT_INTERVAL_MS = 120_000L

    suspend fun runLoop(
        intervalMs: Long = DEFAULT_INTERVAL_MS,
        isActive: () -> Boolean,
        sendPing: suspend () -> Unit,
    ) {
        while (isActive()) {
            delay(intervalMs)
            if (!isActive()) break
            runCatching { sendPing() }
        }
    }
}
