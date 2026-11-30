package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.DryPhase
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotMismatchRuleTest {
    private fun spool(used: Int = 360, color: String = "307FE2", material: String = "PLA", uuid: String = "", tag: String? = null) =
        Spool(2, "Bambu Lab", material, "Basic", "Blue", color, 1000, used, tag, null, trayUuid = uuid)

    private fun tray(
        percent: Int? = 60,
        color: String = "307FE2FF",
        material: String = "PLA",
        rfid: Boolean = true,
        loaded: Int? = 2,
        uuid: String = "",
    ) = AmsTray(2, material, "PLA Basic", color, percent, loaded, rfid, trayUuid = uuid)

    @Test
    fun `a matching tagged slot has no difference`() = assertTrue(SlotMismatchRule.check(tray(), spool()).isEmpty())

    @Test
    fun `mismatches by spool list only differing slots`() {
        val matching = tray(loaded = 2)
        val white = AmsTray(1, "PLA", "PLA Basic", "FFFFFFFF", null, 3, false)
        val unit = AmsUnit(
            printerId = 1, printerName = "P", amsId = 0, isHt = false, humidityLevel = null, tempC = null,
            supportsDrying = false, dryPhase = DryPhase.OFF, dryMinutesLeft = 0, dryTargetTemp = null, trays = listOf(matching, white),
        )
        val spools = mapOf(2 to spool(), 3 to spool().copy(id = 3, colorHex = "43403D"))
        assertEquals(mapOf(3 to listOf(SlotDifference.COLOUR)), SlotMismatchRule.mismatchesBySpool(listOf(unit), spools))
    }

    @Test
    fun `a spool with no material has no material difference`() = assertTrue(SlotMismatchRule.check(tray(), spool(material = "")).isEmpty())

    @Test
    fun `a different colour is reported`() = assertEquals(
        listOf(SlotDifference.COLOUR),
        SlotMismatchRule.check(tray(color = "FFFFFFFF", rfid = false, percent = null), spool(color = "43403D")),
    )

    @Test
    fun `a different material is reported`() =
        assertEquals(listOf(SlotDifference.MATERIAL), SlotMismatchRule.check(tray(material = "PETG"), spool()))

    @Test
    fun `a grams gap of exactly ten percent of the label weight is not a difference`() {
        // Printer 60 percent is 600 g; the spool has 700 g left, a gap of 100 g.
        assertTrue(SlotMismatchRule.check(tray(), spool(used = 300)).isEmpty())
    }

    @Test
    fun `a grams gap over ten percent is a difference`() {
        // Printer 600 g, spool 750 g left, a gap of 150 g.
        assertEquals(listOf(SlotDifference.GRAMS), SlotMismatchRule.check(tray(), spool(used = 250)))
        // Printer 600 g, spool 699 g left, a gap of 99 g is inside; 701 g left is a gap of 101 g.
        assertTrue(SlotMismatchRule.check(tray(), spool(used = 301)).isEmpty())
        assertEquals(listOf(SlotDifference.GRAMS), SlotMismatchRule.check(tray(), spool(used = 299)))
    }

    @Test
    fun `an untagged slot never differs in grams because its estimate is the spool's own`() =
        assertTrue(SlotMismatchRule.check(tray(rfid = false, percent = 10), spool(used = 250)).isEmpty())

    @Test
    fun `an empty slot, no spool, another spool or no estimate has no difference`() {
        assertTrue(SlotMismatchRule.check(AmsTray(0, "", "", "", null, null), spool()).isEmpty())
        assertTrue(SlotMismatchRule.check(tray(), null).isEmpty())
        assertTrue(SlotMismatchRule.check(tray(loaded = 9), spool(color = "000000")).isEmpty())
        assertTrue(SlotMismatchRule.check(tray(percent = null, rfid = true), spool()).isEmpty())
    }

    @Test
    fun `a spool with no label weight has no grams difference`() =
        assertTrue(SlotMismatchRule.check(tray(), spool().copy(labelWeightGrams = 0)).isEmpty())

    @Test
    fun `grams with a Bambu tray UUID point at update from printer`() = assertEquals(
        SlotHint.UPDATE_FROM_PRINTER,
        SlotMismatchRule.hint(SlotDifference.GRAMS, tray(uuid = "B952275D8AAB4DD1853A1DD80A6EA7A2"), spool()),
    )

    @Test
    fun `grams without a Bambu tray UUID say the tag wins`() =
        assertEquals(SlotHint.TAG_WINS_CHECK_RECORD, SlotMismatchRule.hint(SlotDifference.GRAMS, tray(), spool()))

    @Test
    fun `a colour gap on a tagged slot says the tag wins`() =
        assertEquals(SlotHint.TAG_WINS_CHECK_RECORD, SlotMismatchRule.hint(SlotDifference.COLOUR, tray(rfid = true), spool()))

    @Test
    fun `a colour gap where the spool has a tag the AMS did not read says reinsert`() {
        val untagged = tray(rfid = false)
        assertEquals(SlotHint.REINSERT_FOR_TAG, SlotMismatchRule.hint(SlotDifference.COLOUR, untagged, spool(uuid = "ABC")))
        assertEquals(SlotHint.REINSERT_FOR_TAG, SlotMismatchRule.hint(SlotDifference.MATERIAL, untagged, spool(tag = "5513CBA4")))
    }

    @Test
    fun `a colour gap on a spool with no tag says reload`() =
        assertEquals(SlotHint.RELOAD, SlotMismatchRule.hint(SlotDifference.COLOUR, tray(rfid = false), spool()))
}
