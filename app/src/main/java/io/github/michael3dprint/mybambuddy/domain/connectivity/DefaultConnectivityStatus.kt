package io.github.michael3dprint.mybambuddy.domain.connectivity

import io.github.michael3dprint.mybambuddy.util.PrintDeckLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @param failuresBeforeOffline how many failures in a row, with no success between them, before the app counts as offline. One dropped
 * request is normal on a phone (a closed keep-alive connection, a Wi-Fi handover) and must not switch every control off.
 * @param clock the time source, so the grace can be tested.
 */
class DefaultConnectivityStatus(
    private val failuresBeforeOffline: Int = 1,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val log: (String) -> Unit = { PrintDeckLogger.i(message = it) },
) : ConnectivityStatus {
    private val _state = MutableStateFlow(OfflineState())
    override val state: StateFlow<OfflineState> = _state.asStateFlow()
    private var failures = 0
    private var graceStartedAt: Long? = null

    @Synchronized
    override fun markOnline() {
        failures = 0
        graceStartedAt?.let { log("First live answer after ${clock() - it} ms") }
        graceStartedAt = null
        _state.value = OfflineState(answered = true)
    }

    @Synchronized
    override fun markOffline(savedAt: Long) {
        if (++failures >= failuresBeforeOffline) _state.value = _state.value.copy(isOffline = true, dataFrom = savedAt)
    }

    @Synchronized
    override fun markUnreachable() {
        if (++failures >= failuresBeforeOffline) _state.value = _state.value.copy(isOffline = true, dataFrom = null)
    }

    @Synchronized
    override fun beginGrace() {
        val now = clock()
        graceStartedAt = now
        _state.value = _state.value.copy(graceUntil = now + GRACE_MS, answered = false)
    }

    companion object {
        /** How long after launch or a return to the foreground a failure is shown as "connecting" (design 64). */
        const val GRACE_MS = 15_000L
    }
}
