package io.github.michael3dprint.mybambuddy.domain.util

import kotlin.math.roundToInt

/** "22 °C": whole degrees and a space; "-- °C" when unknown or not a number. The one temperature format (design 53). */
fun formatTemperature(celsius: Number?): String = celsius?.toDouble()?.takeIf { it.isFinite() }?.let { "${it.roundToInt()} °C" } ?: "-- °C"

/** "750 g left", or "~750 g left" when [approximate]. The one amount-left format (design 53). */
fun formatGramsLeft(grams: Int, approximate: Boolean = false): String = "${if (approximate) "~" else ""}$grams g left"
