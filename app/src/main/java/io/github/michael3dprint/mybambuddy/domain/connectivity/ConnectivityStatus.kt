package io.github.michael3dprint.mybambuddy.domain.connectivity

import kotlinx.coroutines.flow.StateFlow

/** Whether the data on screen is live or a saved copy. [dataFrom] is the save time of the copy shown, or null when there is none. */
data class OfflineState(
    val isOffline: Boolean = false,
    val dataFrom: Long? = null,
    /** While the clock is before this time (epoch millis), a failure is shown as "connecting" instead of offline (design 64); null when no grace runs. */
    val graceUntil: Long? = null,
    /** True once a request has reached the server since launch or the last return to the foreground. */
    val answered: Boolean = false,
) {
    /** Whether the start-up grace is still running at [now]. */
    fun inGrace(now: Long): Boolean = graceUntil?.let { now < it } ?: false
}

/** One place that knows if the app is currently showing saved data (single source for the banner and for disabling controls). */
interface ConnectivityStatus {
    /** Whether the app is showing live data or a saved copy right now. */
    val state: StateFlow<OfflineState>

    /** A request reached the server: the app is live again. */
    fun markOnline()

    /** The server could not be reached; the app is showing a copy saved at [savedAt]. */
    fun markOffline(savedAt: Long)

    /** The server could not be reached and there is no saved copy to show. */
    fun markUnreachable()

    /** The app has just started or come back to the foreground: a slow first answer is expected for a short time (design 64). */
    fun beginGrace() = Unit
}
