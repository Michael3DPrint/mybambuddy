package io.github.michael3dprint.mybambuddy.domain.model

import io.github.michael3dprint.mybambuddy.domain.util.formatRemainingTime

/** A printer with its live status and, in [capabilities], what Bambuddy says it can currently do. */
data class Printer(
    val id: String,
    val name: String,
    val model: String,
    val state: PrinterState = PrinterState.UNKNOWN,
    val progress: Int = 0,
    val remainingTimeSeconds: Long = 0,
    val remainingTimeFormatted: String = formatRemainingTime(null),
    val estimatedFinishTime: String = "--",
    val currentLayer: Int = 0,
    val totalLayers: Int = 0,
    val hasHmsWarning: Boolean = false,
    val hmsCount: Int = 0,
    val hmsMessages: List<String> = emptyList(),
    val hmsErrors: List<HmsStatus> = emptyList(),
    /** False when the errors above could not be read: a saved copy carries none, and none does not mean the printer has none (design 66). */
    val hmsKnown: Boolean = true,
    val snapshotUrl: String = "",
    val printName: String? = null,
    val temperatures: Temperatures = Temperatures(),
    val speedLevel: Int? = null,
    val awaitingPlateClear: Boolean = false,
    val chamberLight: Boolean = false,
    val capabilities: PrinterCapabilities = PrinterCapabilities.UNKNOWN,
) {
    /** This printer as a saved copy shows it: its errors are dropped and marked unknown (design 66). */
    fun withUnknownErrors(): Printer =
        copy(hasHmsWarning = false, hmsCount = 0, hmsMessages = emptyList(), hmsErrors = emptyList(), hmsKnown = false)

    val nozzleTemp: Float? get() = temperatures.nozzle
    val bedTemp: Float? get() = temperatures.bed
    val chamberTemp: Float? get() = temperatures.chamber

    val layerFormatted: String
        get() = if (totalLayers > 0 || currentLayer > 0) "Layer $currentLayer of $totalLayers" else "--"
}
