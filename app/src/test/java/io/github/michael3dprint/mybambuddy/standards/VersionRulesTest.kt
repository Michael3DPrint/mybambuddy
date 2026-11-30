package io.github.michael3dprint.mybambuddy.standards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionRulesTest {
    private val v010 = VersionRules.Version(0, 1, 0)

    @Test
    fun `a valid version parses`() = assertEquals(v010, VersionRules.parse("0.1.0"))

    @Test
    fun `a malformed version does not parse`() {
        listOf("0.1", "01.1.0", "0.1.100", "1.0.0-debug", "a.b.c", "").forEach { assertNull(it, VersionRules.parse(it)) }
    }

    @Test
    fun `the code is major times 10000 plus minor times 100 plus patch`() {
        assertEquals(100, VersionRules.code(v010))
        assertEquals(10203, VersionRules.code(VersionRules.Version(1, 2, 3)))
    }

    @Test
    fun `versions compare part by part`() {
        assertTrue(VersionRules.isAbove(VersionRules.Version(0, 2, 0), VersionRules.Version(0, 1, 9)))
        assertTrue(!VersionRules.isAbove(v010, v010))
    }

    @Test
    fun `a changelog whose newest section is the current version has no problem`() =
        assertTrue(VersionRules.changelogProblems(v010, "# Changelog\n\n## 0.1.0\n\n## 0.0.9\n").isEmpty())

    @Test
    fun `a missing, wrong, repeated or out of order section is reported`() {
        assertEquals(1, VersionRules.changelogProblems(v010, "# Changelog\n").size)
        assertEquals(1, VersionRules.changelogProblems(v010, "## 0.0.9\n").size)
        assertEquals(1, VersionRules.changelogProblems(v010, "## 0.1.0\n## 0.1.0\n").size)
        assertEquals(1, VersionRules.changelogProblems(v010, "## 0.1.0\n## 0.2.0\n").size)
        assertEquals(1, VersionRules.changelogProblems(v010, "## 0.1.0\n## Unreleased\n").size)
    }
}
