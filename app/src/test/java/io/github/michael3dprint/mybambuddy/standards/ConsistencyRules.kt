package io.github.michael3dprint.mybambuddy.standards

/**
 * The pure decisions behind the consistency checks (design 53): which names a document mentions, which names the code declares,
 * where a one-home pattern appears, and what a design's Facts shown table says. Kept free of file access so each rule is tested on text.
 */
object ConsistencyRules {
    /** A rule that must live in one file: [pattern] may appear only in [home] (a path under the main source package). */
    data class Home(val id: String, val pattern: Regex, val home: String, val what: String)

    /** The rules that must have one home (design 53, Behavior). */
    val homes = listOf(
        Home(
            "tag-id",
            Regex("""filter \{ it\.isLetterOrDigit\(\) \}\.uppercase\(\)"""),
            "domain/policy/TagIds.kt",
            "tag and tray ID cleaning",
        ),
        Home("colour-hex", Regex("""removePrefix\("#"\)"""), "domain/policy/ColorHex.kt", "colour hex reading"),
        Home("temperature", Regex("°C"), "domain/util/Units.kt", "temperature text"),
        Home("time-left", Regex("""m left"""), "domain/util/TimeFormatter.kt", "time left text"),
        Home("amount-left", Regex(""" g left"""), "domain/util/Units.kt", "amount left text"),
        Home(
            "material",
            Regex("""lowercase\(\)\.filter \{ it\.isLetterOrDigit\(\) \}"""),
            "domain/policy/SlotReadBack.kt",
            "material comparison",
        ),
        Home("tray-uuid", Regex("""UUID_LENGTH\s*=|length == 32"""), "domain/policy/TagIds.kt", "the Bambu tray UUID test"),
    )

    private val camel = Regex("""\b([A-Z][a-z0-9]+(?:[A-Z][A-Za-z0-9]*)+)\b(?!\.kt)""")
    private val nameInBackticks = Regex("`([A-Z][a-z0-9]+(?:[A-Z][A-Za-z0-9]*)+)(?:\\(\\))?`")
    private val fileInBackticks = Regex("`([A-Za-z0-9_]+)\\.kt`")
    private val fileInFence = Regex("""\b([A-Za-z0-9_]+)\.kt\b""")
    private val textFence = Regex("```(?:text|mermaid)\\n([\\s\\S]*?)```")
    private val declaration = Regex(
        """\b(?:class|object|interface|fun|val|var|typealias)\s+(?:<[^>]*>\s*)?(?:[A-Za-z0-9_]+\.)*([A-Za-z_][A-Za-z0-9_]*)""",
    )
    private val import = Regex("""^import\s+[\w.]+\.(\w+)(?:\s+as\s+(\w+))?""", RegexOption.MULTILINE)
    private val enumEntry = Regex("""enum class [^{]*\{([^;}]*)""")

    /** CamelCase names a document mentions in backticks or inside `text` and `mermaid` diagram fences. */
    fun documentNames(markdown: String): Set<String> = nameInBackticks.findAll(markdown).map { it.groupValues[1] }.toSet() +
        textFence.findAll(markdown).flatMap { fence -> camel.findAll(fence.groupValues[1]).map { it.groupValues[1] } }.toSet()

    /** File names (without `.kt`) a document writes in backticks, such as `AmsUnitControls.kt`. */
    fun documentFiles(markdown: String): Set<String> = fileInBackticks.findAll(markdown).map { it.groupValues[1] }.toSet() +
        textFence.findAll(markdown).flatMap { fence -> fileInFence.findAll(fence.groupValues[1]).map { it.groupValues[1] } }.toSet()

    /** Names the code declares (classes, objects, functions, properties, enum entries) or imports. A word in a comment does not count. */
    fun declaredNames(source: String): Set<String> {
        val code = withoutComments(source)
        return declaration.findAll(code).map { it.groupValues[1] }.toSet() +
            import.findAll(code).flatMap { listOf(it.groupValues[1], it.groupValues[2]) }.filter { it.isNotEmpty() }.toSet() +
            enumEntry.findAll(code).flatMap { m -> Regex("""\b([A-Z][A-Z0-9_]*)\b""").findAll(m.groupValues[1]).map { it.groupValues[1] } }
                .toSet()
    }

    /** Source with comments removed and string literals kept, because a formatting pattern lives in a string. */
    fun withoutComments(source: String): String {
        val strings = Regex("\"(?:[^\"\\\\\n]|\\\\.)*\"")
        val guarded = strings.replace(source) { it.value.replace("//", "/\u0000/").replace("/*", "/\u0001*") }
        val noBlock = Regex("/\\*[\\s\\S]*?\\*/").replace(guarded, "")
        return Regex("//[^\n]*").replace(noBlock, "").replace("\u0000", "").replace("\u0001", "")
    }

    /** For each one-home rule, the files (relative paths) outside its home that contain its pattern. */
    fun homeDepartures(files: Map<String, String>): Map<String, List<String>> = homes.associate { rule ->
        rule.id to files.filter { (path, text) -> path != rule.home && rule.pattern.containsMatchIn(withoutComments(text)) }.keys.sorted()
    }

    /** One row of a design's Facts shown table. */
    data class Fact(val fact: String, val source: String, val formatter: String)

    /** The rows of the `| Fact | Source | Formatter |` table in [markdown], or null when the design has none. */
    fun facts(markdown: String): List<Fact>? {
        val lines = markdown.lines()
        val header = lines.indexOfFirst { cells(it) == listOf("Fact", "Source", "Formatter") }
        if (header < 0) return null
        return lines.drop(header + 2).takeWhile { it.trimStart().startsWith("|") }.map { cells(it) }
            .filter { it.size == 3 }.map { Fact(it[0], it[1], it[2]) }
    }

    private fun cells(line: String): List<String> =
        if (!line.trimStart().startsWith("|")) emptyList() else line.trim().trim('|').split("|").map { it.trim().trim('`') }

    /** The identifiers a Source or Formatter cell names, such as `AmsTray.remainPercent` giving both parts. */
    fun cellNames(cell: String): List<String> = Regex("""[A-Za-z_][A-Za-z0-9_]*""").findAll(cell.replace("`", "")).map { it.value }.toList()

    /** True when a design states that it shows no facts: "Facts shown: none" followed by a reason. */
    fun statesNoFacts(markdown: String): Boolean = Regex("""Facts shown: none\b""").containsMatchIn(markdown)

    /** True when a design has its "Live check:" line. */
    fun hasLiveCheck(markdown: String): Boolean = Regex("""(?m)^\s*-?\s*Live check:\s*\S""").containsMatchIn(markdown)

    /** Facts (ignoring case) that two designs format differently: fact to the formatter and design pairs. */
    fun conflictingFacts(byDesign: Map<String, List<Fact>>): Map<String, Set<Pair<String, String>>> =
        byDesign.flatMap { (design, facts) -> facts.map { it.fact.lowercase() to (it.formatter to design) } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, uses) -> uses.toSet() }
            .filter { (_, uses) -> uses.map { it.first }.distinct().size > 1 }

    /** The design number of a file named `NN-name.md`, or null. */
    fun designNumber(fileName: String): Int? = Regex("""^(\d+)-""").find(fileName)?.groupValues?.get(1)?.toIntOrNull()

    /** The first design number that must carry the Facts shown table and the Live check line. */
    const val FIRST_CHECKED_DESIGN = 53
}
