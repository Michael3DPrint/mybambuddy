package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.AmsTray
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotMismatchTextTest {
    private val spool = Spool(3, "Bambu Lab", "PLA", "Metal", "Iron Gray Metallic", "43403D", 1000, 100, null, null, trayUuid = "ABC")
    private val white = AmsTray(3, "PLA", "", "FFFFFFFF", null, 3, hasRfidTag = false)

    @Test
    fun `nothing differs gives no lines`() = assertTrue(SlotMismatchText.lines(white, spool, emptyList()).isEmpty())

    @Test
    fun `a colour difference names both colours and says to reinsert a spool whose tag was not read`() {
        val lines = SlotMismatchText.lines(white, spool, SlotMismatchRule.check(white, spool))
        assertEquals("The printer differs from this spool:", lines[0])
        assertEquals("Colour: printer FFFFFF, spool Iron Gray Metallic", lines[1])
        assertTrue(lines[2].contains("put it back"))
        assertEquals(3, lines.size)
    }

    @Test
    fun `a grams difference names both amounts and points at the update button`() {
        val tagged = AmsTray(2, "PLA", "", "43403DFF", 60, 3, hasRfidTag = true, trayUuid = "B952275D8AAB4DD1853A1DD80A6EA7A2")
        val lines = SlotMismatchText.lines(tagged, spool, listOf(SlotDifference.GRAMS))
        assertEquals("Amount left: printer about 600 g, spool record 900 g", lines[1])
        assertTrue(lines[2].contains("Update inventory from printer"))
    }

    @Test
    fun `the same hint is not repeated`() {
        val lines = SlotMismatchText.lines(white, spool, listOf(SlotDifference.MATERIAL, SlotDifference.COLOUR))
        assertEquals(4, lines.size)
    }

    @Test
    fun `the card note is short and names what differs`() {
        assertEquals("Weight mismatch · Check details", SlotMismatchText.cardNote(listOf(SlotDifference.GRAMS)))
        assertEquals(
            "Material, colour mismatch · Check details",
            SlotMismatchText.cardNote(listOf(SlotDifference.MATERIAL, SlotDifference.COLOUR)),
        )
        assertEquals("", SlotMismatchText.cardNote(emptyList()))
    }
}
