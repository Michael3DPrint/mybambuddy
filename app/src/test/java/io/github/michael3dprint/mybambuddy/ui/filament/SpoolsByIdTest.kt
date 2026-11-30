package io.github.michael3dprint.mybambuddy.ui.filament

import io.github.michael3dprint.mybambuddy.domain.repo.spoolsByIdOrNull
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpoolsByIdTest {
    @Test
    fun `spools are keyed by id`() = runTest {
        assertEquals(mapOf(5 to testSpool), FakeSpools(listOf(testSpool)).spoolsByIdOrNull())
    }

    @Test
    fun `a failed read gives null`() = runTest {
        assertNull(FailingSpools().spoolsByIdOrNull())
    }
}
