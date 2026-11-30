package io.github.michael3dprint.mybambuddy.domain.model

import io.github.michael3dprint.mybambuddy.domain.util.formatTemperature

/**
 * Nozzle, bed and chamber temperatures in degrees Celsius, with the nozzle and bed targets. Null means the printer did not report
 * it.
 */
data class Temperatures(
    val nozzle: Float? = null,
    val bed: Float? = null,
    val chamber: Float? = null,
    val nozzleTarget: Float? = null,
    val bedTarget: Float? = null,
) {
    val formattedNozzle: String
        get() = formatTemperature(nozzle)

    val formattedBed: String
        get() = formatTemperature(bed)

    val formattedChamber: String
        get() = formatTemperature(chamber)
}
