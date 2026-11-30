package io.github.michael3dprint.mybambuddy.domain.policy

/** The words for print and job states, shared by history, previous prints and the queue, so they cannot drift (design 53). */
object StatusWords {
    /** The print or job finished. */
    const val COMPLETED = "Completed"

    /** The print or job was cancelled. */
    const val CANCELLED = "Cancelled"

    /** The print or job failed. */
    const val FAILED = "Failed"

    /** The print or job is running. */
    const val PRINTING = "Printing"

    /** The server reported no state the app knows. */
    const val UNKNOWN = "Unknown"

    /** The queue skipped the job. */
    const val SKIPPED = "Skipped"
}
