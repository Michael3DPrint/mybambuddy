package io.github.michael3dprint.mybambuddy.standards

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fails the build when a rule has more than one home, or a design shows a fact without saying where it comes from (design 53).
 * Departures live in `docs/standards-allowlist.txt` as `home:<rule>:<path> | reason`; an entry no longer needed fails too.
 * Gradle runs unit tests from the `app/` directory, so the repository root is one up.
 */
class ConsistencyTest {
    private val root = File("..").canonicalFile
    private val mainPackage = File(root, "app/src/main/java/io/github/michael3dprint/mybambuddy")

    private val mainFiles by lazy {
        mainPackage.walkTopDown().filter {
            it.isFile && it.extension == "kt"
        }.associate { it.relativeTo(mainPackage).path to it.readText() }
    }

    private val declared by lazy {
        File(root, "app/src").walkTopDown().filter {
            it.isFile && it.extension == "kt"
        }.flatMap { ConsistencyRules.declaredNames(it.readText()) }
            .toSet()
    }

    private val homeAllowlist by lazy {
        File(root, "docs/standards-allowlist.txt").readLines().filter { it.startsWith("home:") }.map { line ->
            val parts = line.split("|", limit = 2)
            assertTrue("Allowlist line needs a reason after '|': $line", parts.size == 2 && parts[1].isNotBlank())
            parts[0].trim().removePrefix("home:")
        }.toSet()
    }

    private val designs by lazy {
        File(root, "docs/design").listFiles { f -> f.extension == "md" }.orEmpty().associate { it.name to it.readText() }
    }

    private val checkedDesigns by lazy {
        designs.filterKeys { (ConsistencyRules.designNumber(it) ?: 0) >= ConsistencyRules.FIRST_CHECKED_DESIGN }
    }

    @Test
    fun `one home per rule`() {
        val found = ConsistencyRules.homeDepartures(mainFiles).flatMap { (rule, paths) -> paths.map { "$rule:$it" } }.toSet()
        val bad = (found - homeAllowlist).sorted()
        val homes = ConsistencyRules.homes.associateBy { it.id }
        assertTrue(
            "A rule is written outside its one home (design 53). Move it to the home, or add `home:<rule>:<path> | reason` " +
                "to docs/standards-allowlist.txt:\n" +
                bad.joinToString("\n") { key ->
                    "  $key (${homes[key.substringBefore(':')]?.what}, home ${homes[key.substringBefore(':')]?.home})"
                },
            bad.isEmpty(),
        )
        val stale = (homeAllowlist - found).sorted()
        assertTrue("These home: allowlist entries no longer match; remove them: $stale", stale.isEmpty())
    }

    @Test
    fun `new designs say where each shown fact comes from`() {
        val missing = checkedDesigns.filter { (_, text) ->
            ConsistencyRules.facts(text) == null && !ConsistencyRules.statesNoFacts(text)
        }.keys
        assertTrue(
            "Designs from 53 on need a | Fact | Source | Formatter | table or \"Facts shown: none\" with a reason: $missing",
            missing.isEmpty(),
        )
        val unknown = checkedDesigns.flatMap { (name, text) ->
            ConsistencyRules.facts(text).orEmpty().flatMap { f ->
                ConsistencyRules.cellNames(f.source) +
                    ConsistencyRules.cellNames(f.formatter)
            }
                .filter { it !in declared }.map { "$name: $it" }
        }
        assertTrue("Facts shown cells name things the code does not declare: $unknown", unknown.isEmpty())
    }

    @Test
    fun `a fact is formatted one way in every design`() {
        val conflicts = ConsistencyRules.conflictingFacts(designs.mapValues { (_, text) -> ConsistencyRules.facts(text).orEmpty() })
        assertTrue(
            "The same fact has different formatters in different designs:\n" +
                conflicts.entries.joinToString("\n") { (fact, uses) ->
                    "  \"$fact\": " + uses.joinToString { "${it.first} in ${it.second}" }
                },
            conflicts.isEmpty(),
        )
    }

    @Test
    fun `new designs record a live check`() {
        val missing = checkedDesigns.filter { (_, text) -> !ConsistencyRules.hasLiveCheck(text) }.keys
        assertTrue(
            "Designs from 53 on need a \"Live check:\" line in Tests (what was compared read-only, or why none applies): $missing",
            missing.isEmpty(),
        )
    }
}
