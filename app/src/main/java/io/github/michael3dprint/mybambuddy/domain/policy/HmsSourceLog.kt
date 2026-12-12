package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.HmsStatus
import java.util.concurrent.ConcurrentHashMap

/**
 * Builds the log line that says where a printer's errors came from (design 66): the source, and the code and severity of each error.
 * It never includes the description text, and it gives a line only when the source or the codes changed for that printer, so a poll every
 * few seconds does not fill the log.
 */
class HmsSourceLog {
    private val last = ConcurrentHashMap<String, String>()

    /** The line to log for [printerId], or null when it equals the last line for that printer. */
    fun lineFor(printerId: String, source: HmsSource, errors: List<HmsStatus>): String? {
        val body = if (errors.isEmpty()) "none" else errors.joinToString { "${it.fullCode.ifBlank { it.code }} severity ${it.severity}" }
        val line = "Printer $printerId errors from ${source.label}: $body"
        return if (last.put(printerId, line) == line) null else line
    }
}

/** Where a printer's errors came from. */
enum class HmsSource(val label: String) { LIVE_STATUS("live status"), NO_STATUS("no status"), SAVED_COPY("saved copy") }
