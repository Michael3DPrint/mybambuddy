package io.github.michael3dprint.mybambuddy.standards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsistencyRulesTest {
    private val fence = "```"

    @Test
    fun `names come from backticks and from text diagrams, and a file name is not a class name`() {
        val doc = "Uses `AmsSlotRow`.\n${fence}text\n AmsViewModel -> SlotTile\n PrinterMapper.kt -> Printer\n$fence\n"
        assertEquals(setOf("AmsSlotRow", "AmsViewModel", "SlotTile"), ConsistencyRules.documentNames(doc))
        assertEquals(setOf("PrinterMapper"), ConsistencyRules.documentFiles(doc))
    }

    @Test
    fun `declared and imported names count, a word in a comment does not`() {
        val src = "import androidx.compose.material3.ModalBottomSheet\n// MentionedOnly here\n" +
            "class RealThing { fun doIt() = 1 }\nenum class Kind { FIRST, SECOND }\n"
        val names = ConsistencyRules.declaredNames(src)
        assertTrue(names.containsAll(listOf("ModalBottomSheet", "RealThing", "doIt", "Kind", "FIRST", "SECOND")))
        assertFalse("MentionedOnly" in names)
    }

    @Test
    fun `a pattern outside its home is a departure, inside its home or in a comment it is not`() {
        val files = mapOf(
            "domain/util/Units.kt" to "fun t(c: Int) = \"\$c °C\"",
            "ui/Screen.kt" to "val s = \"21 °C\"",
            "ui/Other.kt" to "// 21 °C in a comment",
        )
        assertEquals(listOf("ui/Screen.kt"), ConsistencyRules.homeDepartures(files).getValue("temperature"))
    }

    @Test
    fun `a URL in a string is not taken for a comment`() =
        assertTrue(ConsistencyRules.withoutComments("val u = \"http://x\" + \"21 °C\"").contains("°C"))

    @Test
    fun `the facts table is read, and its absence is null`() {
        val doc = "| Fact | Source | Formatter |\n|---|---|---|\n| Amount left | AmsTray.remainPercent | SlotFillRule.estimate |\n\nText"
        assertEquals(
            listOf(ConsistencyRules.Fact("Amount left", "AmsTray.remainPercent", "SlotFillRule.estimate")),
            ConsistencyRules.facts(doc),
        )
        assertNull(ConsistencyRules.facts("No table here."))
        assertEquals(listOf("AmsTray", "remainPercent"), ConsistencyRules.cellNames("`AmsTray.remainPercent`"))
    }

    @Test
    fun `the same fact with two formatters in two designs is a conflict`() {
        val a = listOf(ConsistencyRules.Fact("Temperature", "x", "formatA"))
        val b = listOf(ConsistencyRules.Fact("temperature", "x", "formatB"))
        assertEquals(setOf("temperature"), ConsistencyRules.conflictingFacts(mapOf("53-a.md" to a, "54-b.md" to b)).keys)
        assertTrue(ConsistencyRules.conflictingFacts(mapOf("53-a.md" to a, "54-b.md" to a)).isEmpty())
    }

    @Test
    fun `no facts and the live check line are recognised`() {
        assertTrue(ConsistencyRules.statesNoFacts("Facts shown: none; only checks."))
        assertTrue(ConsistencyRules.hasLiveCheck("## Tests\n\n- Live check: not applicable; no server data."))
        assertFalse(ConsistencyRules.hasLiveCheck("## Tests\n\n- Unit tests only."))
        assertEquals(53, ConsistencyRules.designNumber("53-consistency-checks.md"))
        assertNull(ConsistencyRules.designNumber("filament-ams.md"))
    }
}
