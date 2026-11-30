package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.Spool

/** What differs between a slot as the printer reports it and the spool recorded in it (design 32). */
enum class SlotDifference { MATERIAL, COLOUR, GRAMS }

/** What the slot sheet tells the user to do about a difference; each is an action that already exists (design 32). */
enum class SlotHint { UPDATE_FROM_PRINTER, REINSERT_FOR_TAG, TAG_WINS_CHECK_RECORD, RELOAD }

/** Finds where a slot and its linked spool disagree. Pure, so it is tested without a screen (design 32). */
object SlotMismatchRule {
    /** A grams gap larger than this share of the label weight counts as a difference; the printer's percent moves in coarse steps. */
    const val GRAMS_TOLERANCE_PERCENT = 10

    /**
     * The differences between [tray] and [linkedSpool], empty when the slot is empty, has no recorded spool, or the spool is not the one
     * recorded in this slot. Material and colour use the same comparison as [SlotReadBack].
     */
    fun check(tray: AmsTray, linkedSpool: Spool?): List<SlotDifference> {
        if (tray.isEmpty || linkedSpool == null || linkedSpool.id != tray.loadedSpoolId) return emptyList()
        return buildList {
            if (!SlotReadBack.materialMatches(linkedSpool, tray)) add(SlotDifference.MATERIAL)
            if (!SlotReadBack.colourMatches(linkedSpool, tray)) add(SlotDifference.COLOUR)
            if (gramsDiffer(tray, linkedSpool)) add(SlotDifference.GRAMS)
        }
    }

    /** What differs for each spool recorded in a slot, by spool id; spools whose slot agrees are left out. For the Spools tab (design 49). */
    fun mismatchesBySpool(units: List<AmsUnit>, spoolsById: Map<Int, Spool>): Map<Int, List<SlotDifference>> =
        units.flatMap { it.trays }.mapNotNull { tray ->
            val id = tray.loadedSpoolId ?: return@mapNotNull null
            check(tray, spoolsById[id]).takeIf { it.isNotEmpty() }?.let { id to it }
        }.toMap()

    private fun gramsDiffer(tray: AmsTray, spool: Spool): Boolean {
        val estimate = SlotFillRule.estimate(tray, spool) ?: return false
        if (spool.labelWeightGrams <= 0) return false
        return kotlin.math.abs(estimate.grams - spool.remainingGrams) > spool.labelWeightGrams * GRAMS_TOLERANCE_PERCENT / PERCENT
    }

    /**
     * The hint for [difference]. A grams gap points at "Update from printer" only when the slot has a Bambu tray UUID
     * ([TagIds.isBambuTrayUuid]), the test the button uses. A colour or material gap depends on whether the spool has a tag the AMS did not read.
     */
    fun hint(difference: SlotDifference, tray: AmsTray, spool: Spool): SlotHint = when {
        difference == SlotDifference.GRAMS && TagIds.isBambuTrayUuid(tray.trayUuid) -> SlotHint.UPDATE_FROM_PRINTER
        difference == SlotDifference.GRAMS -> SlotHint.TAG_WINS_CHECK_RECORD
        tray.hasRfidTag -> SlotHint.TAG_WINS_CHECK_RECORD
        spool.trayUuid.isNotBlank() || !spool.tagUid.isNullOrBlank() -> SlotHint.REINSERT_FOR_TAG
        else -> SlotHint.RELOAD
    }

    private const val PERCENT = 100
}
