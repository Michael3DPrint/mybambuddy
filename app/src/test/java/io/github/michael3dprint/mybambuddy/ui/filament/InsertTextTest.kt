package io.github.michael3dprint.mybambuddy.ui.filament

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.policy.SlotLoadPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsertTextTest {
    private fun stepFor(unit: io.github.michael3dprint.mybambuddy.domain.model.AmsUnit): PendingInsert {
        val tray = unit.trays.first { it.trayId == 2 }
        return PendingInsert(testSpool, unit, 2, listOf(unit), SlotLoadPolicy.assess(testSpool, unit, tray, listOf(unit)))
    }

    private val step = stepFor(testAmsUnit)

    @Test
    fun `the first line names the slot and what it holds now`() {
        val first = insertSteps(step).first()
        assertTrue(first.startsWith("1. Put the spool into ${testAmsUnit.printerName} · ${testAmsUnit.name} · Slot 3. Now: "))
    }

    @Test
    fun `an empty slot is described as empty and the steps end with Loaded`() {
        val lines = insertSteps(stepFor(testAmsUnit.copy(trays = listOf(AmsTray(2, "", "", "", null, null)))))
        assertTrue(lines.first().endsWith("Now: empty"))
        assertEquals("3. Tap Loaded.", lines.last())
    }

    @Test
    fun `the note says nothing is sent yet and what Loaded sends`() {
        val note = insertNote(step)
        assertTrue(note.startsWith("Nothing has been sent yet. Loaded sends this spool to Bambuddy, which may set the slot to "))
        assertTrue(note.contains(step.assessment.pushSummary))
    }

    @Test
    fun `the scan result names the slot it would go into`() {
        val found = SlotScanResult(testSpool, SlotTarget(testAmsUnit, 2))
        assertEquals("Into ${testAmsUnit.printerName} · ${testAmsUnit.name} · Slot 3", scanTarget(found))
    }
}
