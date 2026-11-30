package io.github.michael3dprint.mybambuddy.docs

import io.github.michael3dprint.mybambuddy.standards.ConsistencyRules
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Keeps the documents honest (design 53): every CamelCase name in backticks or in a `text` diagram, in `docs/design`,
 * `docs/ENGINEERING_STANDARDS.md` and `docs/OPEN_ITEMS.md`, must be declared or imported by the Kotlin code, appear in a build or resource
 * file, or be listed in `docs/doc-identifier-allowlist.txt` with a reason. A word in a comment does not count. A file name written in
 * backticks (`Name.kt`) must exist. A name on the list that now exists in the code must come off it, so the list cannot go stale.
 * Gradle runs unit tests from the `app/` directory, so the documents are one level up.
 */
class DocumentationIdentifiersTest {
    private val root = File("..").canonicalFile
    private val word = Regex("[A-Za-z_][A-Za-z0-9_]*")

    private val kotlinFiles by lazy { File(root, "app/src").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }

    /** Declared or imported Kotlin names, plus words in build and resource files, which declare names Kotlin does not. */
    private fun codeWords(): Set<String> {
        val other = File(root, "app/src").walkTopDown().filter { it.isFile && it.extension == "xml" }.toList() +
            listOfNotNull(File(root, "app/build.gradle.kts"), File(root, "gradle/libs.versions.toml")).filter { it.exists() }
        return kotlinFiles.flatMap { ConsistencyRules.declaredNames(it.readText()) }.toSet() +
            other.flatMap { word.findAll(it.readText()).map { m -> m.value }.toList() }.toSet()
    }

    private val documents by lazy {
        (
            File(root, "docs/design").listFiles { f -> f.extension == "md" }.orEmpty().toList() +
                File(root, "docs/ENGINEERING_STANDARDS.md") + File(root, "docs/OPEN_ITEMS.md")
            ).filter { it.exists() }
    }

    private fun documentedNames(): Map<String, Set<String>> {
        val found = mutableMapOf<String, MutableSet<String>>()
        documents.forEach { doc ->
            ConsistencyRules.documentNames(doc.readText()).forEach { found.getOrPut(it) { mutableSetOf() } += doc.name }
        }
        return found
    }

    @Test
    fun `every file name written in a document exists`() {
        val files = kotlinFiles.map { it.nameWithoutExtension }.toSet()
        val missing = documents.flatMap { doc ->
            ConsistencyRules.documentFiles(doc.readText()).filter { it !in files }.map { "$it.kt in ${doc.name}" }
        }
        assertTrue("Documents name Kotlin files that do not exist: $missing", missing.isEmpty())
    }

    private fun allowlist(): Set<String> = File(root, "docs/doc-identifier-allowlist.txt").readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { line ->
            val parts = line.split("|", limit = 2)
            assertTrue("Allowlist line needs a reason after '|': $line", parts.size == 2 && parts[1].isNotBlank())
            parts[0].trim()
        }.toSet()

    @Test
    fun `every documented name exists in the code or is explained on the allowlist`() {
        val code = codeWords()
        val allowed = allowlist()
        val unknown = documentedNames().filter { (name, _) -> name !in code && name !in allowed }
        assertTrue(
            "Documented names with no declaration and no allowlist entry (add them to docs/doc-identifier-allowlist.txt with a reason, " +
                "or fix the document): " + unknown.entries.joinToString { "${it.key} in ${it.value.sorted()}" },
            unknown.isEmpty(),
        )
    }

    @Test
    fun `a name on the allowlist that now exists in the code is removed from it`() {
        val code = codeWords()
        val stale = allowlist().filter { it in code }
        assertTrue("These allowlist entries now exist in the code; remove them: $stale", stale.isEmpty())
    }

    @Test
    fun `the allowlist only holds names that are still documented`() {
        val documented = documentedNames().keys
        val unused = allowlist().filter { it !in documented }
        assertTrue("These allowlist entries are no longer mentioned in any document; remove them: $unused", unused.isEmpty())
    }
}
