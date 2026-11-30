package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.Spool

/** The sentences the slot sheet shows for a slot and spool that differ (design 32). Pure, so the wording is tested without a screen. */
object SlotMismatchText {
    /** The lines for [differences]: what differs with both values, then the hint for each. Empty when nothing differs. */
    fun lines(tray: AmsTray, spool: Spool, differences: List<SlotDifference>): List<String> {
        if (differences.isEmpty()) return emptyList()
        val facts = differences.map { fact(it, tray, spool) }
        val hints = differences.map { hintText(SlotMismatchRule.hint(it, tray, spool)) }.distinct()
        return listOf(HEADING) + facts + hints
    }

    /** The one-line note on a spool card, such as "Weight mismatch · Check details"; empty when nothing differs (design 49). */
    fun cardNote(differences: List<SlotDifference>): String {
        if (differences.isEmpty()) return ""
        val names = differences.map { cardName(it) }
        return (listOf(names.first()) + names.drop(1).map { it.lowercase() }).joinToString(", ") + " mismatch · Check details"
    }

    private fun cardName(difference: SlotDifference) = when (difference) {
        SlotDifference.MATERIAL -> "Material"
        SlotDifference.COLOUR -> "Colour"
        SlotDifference.GRAMS -> "Weight"
    }

    private fun fact(difference: SlotDifference, tray: AmsTray, spool: Spool): String = when (difference) {
        SlotDifference.MATERIAL -> "Material: printer ${tray.material}, spool ${spool.material}"
        SlotDifference.COLOUR -> "Colour: printer ${hex(tray.colorHex)}, spool ${spool.colorName.ifBlank { hex(spool.colorHex) }}"
        SlotDifference.GRAMS -> {
            val printer = SlotFillRule.estimate(tray, spool)?.grams
            "Amount left: printer about $printer g, spool record ${spool.remainingGrams} g"
        }
    }

    private fun hintText(hint: SlotHint): String = when (hint) {
        SlotHint.UPDATE_FROM_PRINTER -> "Use \"Update inventory from printer\" below to set the spool to the printer's amount."
        SlotHint.REINSERT_FOR_TAG -> "This spool has a tag the AMS did not read. Take it out and put it back so the AMS reads it."
        SlotHint.TAG_WINS_CHECK_RECORD -> "The printer takes this slot's settings from the spool's tag. Check the spool record."
        SlotHint.RELOAD -> "Load the spool into this slot again to send its settings to the printer."
    }

    private fun hex(value: String) = ColorHex.strip(value).uppercase().take(RGB_LENGTH).ifBlank { "none" }

    private const val HEADING = "The printer differs from this spool:"
    private const val RGB_LENGTH = 6
}
