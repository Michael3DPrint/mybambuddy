package io.github.michael3dprint.mybambuddy.standards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MermaidRulesTest {
    @Test
    fun `a fenced diagram is found and a text fence is not`() {
        val doc = "```mermaid\nflowchart TD\n  a --> b\n```\n\n```text\n a -> b\n```\n"
        assertEquals(listOf("flowchart TD\n  a --> b\n"), MermaidRules.diagrams(doc))
    }

    @Test
    fun `a good diagram has no problems`() {
        assertTrue(MermaidRules.problems("stateDiagram-v2\n  [*] --> a\n").isEmpty())
    }

    @Test
    fun `an empty diagram, an unknown keyword, a tab and a long diagram are each reported`() {
        assertEquals(1, MermaidRules.problems("  \n").size)
        assertTrue(MermaidRules.problems("pie\n  a\n").single().contains("must start with"))
        assertTrue(MermaidRules.problems("flowchart TD\n\ta --> b\n").single().contains("tab"))
        assertTrue(MermaidRules.problems("flowchart TD\n" + "  a --> b\n".repeat(MermaidRules.MAX_LINES)).single().contains("split"))
    }

    @Test
    fun `an arrow in a text fence is an ascii flow but a plain wireframe is not`() {
        assertEquals(listOf(" a -> b"), MermaidRules.asciiFlowLines("```text\n a -> b\n +---+\n```\n"))
        assertTrue(MermaidRules.asciiFlowLines("```text\n +---+\n | x |\n```\n").isEmpty())
    }
}
