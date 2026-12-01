package io.github.michael3dprint.mybambuddy.standards

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Applies [MermaidRules] to every document (design 62): each Mermaid fence is well formed, and no design draws a flow with ASCII arrows. */
class MermaidDiagramsTest {
    private val root = File("..").canonicalFile
    private val skipDirs = setOf(".git", "build", ".gradle", ".idea", ".kotlin", ".claude", "artifacts", "node_modules")

    private fun documents() = root.walkTopDown().onEnter { it.name !in skipDirs }.filter { it.isFile && it.extension == "md" }.toList()

    @Test
    fun `every mermaid diagram is well formed`() {
        val bad = documents().flatMap { doc ->
            MermaidRules.diagrams(doc.readText()).flatMap { d -> MermaidRules.problems(d).map { "${doc.relativeTo(root).path}: $it" } }
        }
        assertTrue("Mermaid diagrams that break the rules (design 62):\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `designs draw flows in mermaid, not with ascii arrows`() {
        val bad = File(root, "docs/design").listFiles { f ->
            f.extension == "md"
        }.orEmpty().flatMap { doc -> MermaidRules.asciiFlowLines(doc.readText()).map { "${doc.name}: ${it.trim()}" } }
        assertTrue("Flows drawn with ASCII arrows; use Mermaid (design 62):\n" + bad.joinToString("\n"), bad.isEmpty())
    }
}
