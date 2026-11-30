package io.github.michael3dprint.mybambuddy.domain.print

import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import io.github.michael3dprint.mybambuddy.domain.policy.AmsTrayAddress
import io.github.michael3dprint.mybambuddy.domain.policy.SlotFillRule

/** Turns a printer's AMS units into the slots a print can use, each with the printer's own tray number. */
object SlotCandidates {
    /**
     * The slots of the units that belong to printer [printerId]; a slot that cannot be addressed is left out. A slot's grams use the
     * spool from [spoolsById] that is recorded in it, so they match the slot tiles (design 32).
     */
    fun of(units: List<AmsUnit>, printerId: Int?, spoolsById: Map<Int, Spool> = emptyMap()): List<SlotCandidate> = units.filter {
        it.printerId ==
            printerId
    }.flatMap { unit ->
        unit.trays.mapNotNull { tray ->
            val address = AmsTrayAddress.forFeed(unit.amsId, unit.isHt, tray.trayId) ?: return@mapNotNull null
            SlotCandidate(
                tray = address,
                label = "${unit.name} slot ${tray.trayId + 1}: ${tray.label}",
                material = tray.material,
                colorHex = tray.colorHex,
                isEmpty = tray.isEmpty,
                gramsLeft = SlotFillRule.estimate(tray, tray.loadedSpoolId?.let(spoolsById::get))?.grams,
                subBrand = tray.subBrand,
            )
        }
    }
}
