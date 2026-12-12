package io.github.michael3dprint.mybambuddy.util

/** Decides whether a printer card fetches a new photo when it first appears (design 65). */
object SnapshotFreshness {
    /** True when no photo was fetched in this run, or the last fetch came before [freshAfter] (the time the Printers tab came to the foreground). */
    fun needsFetch(fetchedAt: Long?, freshAfter: Long): Boolean = fetchedAt == null || fetchedAt < freshAfter

    /** How long a failed fetch waits before its one repeat. */
    const val RETRY_DELAY_MS = 3_000L
}
