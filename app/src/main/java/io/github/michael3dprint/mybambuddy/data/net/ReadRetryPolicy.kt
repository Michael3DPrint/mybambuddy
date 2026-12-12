package io.github.michael3dprint.mybambuddy.data.net

/** How a read that failed before it was sent is repeated: how many repeats and how long to wait before each (design 64). */
object ReadRetryPolicy {
    /** The most repeats after the first try. */
    const val MAX_REPEATS = 2

    /** The most immediate repeats of a read that was dropped after it was sent (a connection the server had closed). */
    const val MAX_DROPPED_REPEATS = 2

    /** The connect limit for a read, in milliseconds; a request that is not a read keeps the client's own limit. */
    const val READ_CONNECT_MS = 5_000

    private val PAUSES_MS = longArrayOf(1_000L, 2_000L)

    /** The wait before repeat number [repeat], counted from 0; null when no repeat is left. */
    fun pauseBeforeRepeat(repeat: Int): Long? = if (repeat < MAX_REPEATS) PAUSES_MS.getOrNull(repeat) else null

    /** Only a read is ever repeated: a write that failed may already have been done. */
    fun isRead(method: String): Boolean = method == "GET" || method == "HEAD"
}
