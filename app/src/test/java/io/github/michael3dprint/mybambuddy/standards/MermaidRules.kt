package io.github.michael3dprint.mybambuddy.standards

/** The pure rules for Mermaid diagrams in documents (design 62), kept apart from file access so each rule is tested on text. */
object MermaidRules {
    /** The longest a diagram may be, so it is read at a glance. */
    const val MAX_LINES = 25

    private val kinds = listOf("flowchart", "graph", "stateDiagram-v2", "sequenceDiagram", "classDiagram", "erDiagram")
    private val mermaidFence = Regex("```mermaid\\n([\\s\\S]*?)```")
    private val textFence = Regex("```text\\n([\\s\\S]*?)```")
    private val arrow = Regex("""->|►""")

    /** The bodies of the `mermaid` fences in [markdown]. */
    fun diagrams(markdown: String): List<String> = mermaidFence.findAll(markdown).map { it.groupValues[1] }.toList()

    /** What is wrong with one diagram body: an empty body, an unknown first keyword, a tab, or too many lines. */
    fun problems(diagram: String): List<String> {
        val lines = diagram.trimEnd().lines()
        val first = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return listOfNotNull(
            "the diagram is empty".takeIf { first.isEmpty() },
            "the first line must start with one of $kinds".takeIf { first.isNotEmpty() && kinds.none { first.startsWith(it) } },
            "the diagram has a tab".takeIf { '\t' in diagram },
            "the diagram is over $MAX_LINES lines; split it".takeIf { lines.size > MAX_LINES },
        )
    }

    /** The lines in `text` fences that draw a flow with an arrow, which a design must draw in Mermaid. */
    fun asciiFlowLines(markdown: String): List<String> =
        textFence.findAll(markdown).flatMap { it.groupValues[1].lines() }.filter { arrow.containsMatchIn(it) }.toList()
}
