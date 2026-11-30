package io.github.michael3dprint.mybambuddy.domain.policy

/** Colour hex text as the app reads it: no spaces, no leading '#'. The one place that strips a colour (design 53). */
object ColorHex {
    private const val RGB_LENGTH = 6

    /** The hex text without surrounding spaces or a leading '#'. */
    fun strip(hex: String): String = hex.trim().removePrefix("#")

    /** The RRGGBB part in upper case, or null when shorter than six characters; the alpha byte is ignored. */
    fun rgb(hex: String): String? = strip(hex).uppercase().takeIf { it.length >= RGB_LENGTH }?.take(RGB_LENGTH)
}
