package io.github.michael3dprint.mybambuddy.ui.filament

import org.junit.Assert.assertEquals
import org.junit.Test

class InsertTextTest {
    private val step = PendingInsert(testSpool, testAmsUnit, 2, listOf(testAmsUnit))

    @Test
    fun `the first line names the slot and what it holds now`() {
        val first = insertSteps(step).first()
        assertEquals(true, first.startsWith("1. Put the spool into ${testAmsUnit.printerName} · ${testAmsUnit.name} · Slot 3. Now: "))
    }

    @Test
    fun `an empty slot is described as empty and the steps end with Loaded`() {
        val empty = step.copy(
            unit = testAmsUnit.copy(
                trays = testAmsUnit.trays.map {
                    it.copy(material = "", subBrand = "", colorHex = "")
                },
            ),
        )
        val lines = insertSteps(empty)
        assertEquals(true, lines.first().endsWith("Now: empty"))
        assertEquals("3. Tap Loaded.", lines.last())
    }
}
