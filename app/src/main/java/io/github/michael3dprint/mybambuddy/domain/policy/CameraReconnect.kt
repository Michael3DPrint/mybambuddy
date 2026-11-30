package io.github.michael3dprint.mybambuddy.domain.policy

/** When the live camera view opens its stream again after it ended or failed (design 56). */
object CameraReconnect {
    /** Consecutive failures with no frame after which the view gives up. */
    const val MAX_FAILURES = 5

    private const val BASE_MILLIS = 1_000L
    private const val CEILING_MILLIS = 15_000L

    /** True while [failures] consecutive failures are below [MAX_FAILURES]. */
    fun shouldRetry(failures: Int): Boolean = failures < MAX_FAILURES

    /** The wait before the next attempt after [failures] consecutive failures: 1 s, doubling, at most 15 s, with a little random spread. */
    fun waitMillis(failures: Int, backoff: Backoff = Backoff(maxMillis = CEILING_MILLIS)): Long = backoff.delayMillis(BASE_MILLIS, failures)
}
