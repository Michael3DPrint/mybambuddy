package io.github.michael3dprint.mybambuddy.domain.model

/** The printer list as it was last saved, and when (epoch millis). It is old data and is always shown as saved (design 64). */
data class SavedPrinters(val printers: List<Printer>, val savedAt: Long)
