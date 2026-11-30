package io.github.michael3dprint.mybambuddy.standards

import io.github.michael3dprint.mybambuddy.BuildConfig
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps `version.properties`, the built version and `CHANGELOG.md` in step (design 54). Gradle runs unit tests from `app/`. */
class VersionTest {
    private val root = File("..").canonicalFile
    private val name = File(root, "version.properties").readLines().first { it.startsWith("VERSION_NAME=") }.substringAfter("=").trim()

    @Test
    fun `the version is three numbers`() = assertNotNull("VERSION_NAME in version.properties is not X.Y.Z: $name", VersionRules.parse(name))

    @Test
    fun `the build uses the version and its code`() {
        val version = requireNotNull(VersionRules.parse(name))
        assertEquals(name, BuildConfig.VERSION_NAME.removeSuffix("-debug"))
        assertEquals(VersionRules.code(version), BuildConfig.VERSION_CODE)
    }

    @Test
    fun `the changelog has a section for the current version`() {
        val version = requireNotNull(VersionRules.parse(name))
        val problems = VersionRules.changelogProblems(version, File(root, "CHANGELOG.md").readText())
        assertTrue("CHANGELOG.md does not match version.properties:\n${problems.joinToString("\n")}", problems.isEmpty())
    }
}
