package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.Spool

/**
 * Compares a slot's reported material and colour with the spool assigned to it. Material and colour are only compared when both sides have
 * one, and only the RGB part (the alpha byte is ignored). It cannot see the filament preset id, so a wrong preset with the same
 * material and colour reads as confirmed.
 */
object SlotReadBack {
    /** [ReadBack.CONFIRMED] when [tray] shows [spool]'s material and colour, otherwise [ReadBack.DIFFERENT] (also for a missing or empty tray). */
    fun compare(spool: Spool, tray: AmsTray?): ReadBack {
        if (tray == null || tray.isEmpty) return ReadBack.DIFFERENT
        return if (materialMatches(spool, tray) && colourMatches(spool, tray)) ReadBack.CONFIRMED else ReadBack.DIFFERENT
    }

    /** True when [tray] and [spool] name the same material by [sameMaterial]. */
    fun materialMatches(spool: Spool, tray: AmsTray): Boolean = sameMaterial(spool.material, tray.material)

    /** True when two material names match, ignoring case and punctuation; a blank side matches, because there is nothing to compare (design 33). */
    fun sameMaterial(a: String, b: String): Boolean {
        val x = normalise(a)
        val y = normalise(b)
        return x.isEmpty() || y.isEmpty() || x == y
    }

    /** True unless both sides have a colour and their RGB parts differ; the alpha byte is ignored. */
    fun colourMatches(spool: Spool, tray: AmsTray): Boolean {
        val want = ColorHex.rgb(spool.colorHex)
        val have = ColorHex.rgb(tray.colorHex)
        return want == null || have == null || want == have
    }

    private fun normalise(text: String) = text.lowercase().filter { it.isLetterOrDigit() }
}
