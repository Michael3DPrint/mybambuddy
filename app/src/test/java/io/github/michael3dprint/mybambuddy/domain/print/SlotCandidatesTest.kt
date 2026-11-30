package io.github.michael3dprint.mybambuddy.domain.print

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.DryPhase
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import org.junit.Assert.assertEquals
import org.junit.Test

class SlotCandidatesTest {
    private fun unit(tray: AmsTray) = AmsUnit(
        printerId = 1, printerName = "P", amsId = 0, isHt = false, humidityLevel = null, tempC = null,
        supportsDrying = false, dryPhase = DryPhase.OFF, dryMinutesLeft = 0, dryTargetTemp = null, trays = listOf(tray),
    )

    private val spool = Spool(5, "Bambu Lab", "PLA", "Basic", "Blue", "307FE2", 1000, 250, null, null)
    private val untagged = AmsTray(2, "PLA", "PLA Basic", "307FE2FF", 30, 5)

    @Test
    fun `an untagged slot with a recorded spool shows that spool's grams`() =
        assertEquals(750, SlotCandidates.of(listOf(unit(untagged)), 1, mapOf(5 to spool)).single().gramsLeft)

    @Test
    fun `without the spool the printer's percent on an assumed 1000 g spool is used`() {
        assertEquals(300, SlotCandidates.of(listOf(unit(untagged)), 1).single().gramsLeft)
        assertEquals(300, SlotCandidates.of(listOf(unit(untagged)), 1, emptyMap()).single().gramsLeft)
    }

    @Test
    fun `a spool recorded in another slot is not used`() =
        assertEquals(300, SlotCandidates.of(listOf(unit(untagged.copy(loadedSpoolId = 9))), 1, mapOf(5 to spool)).single().gramsLeft)
}
