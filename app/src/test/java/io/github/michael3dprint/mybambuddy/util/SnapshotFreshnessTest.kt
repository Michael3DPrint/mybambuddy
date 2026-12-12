package io.github.michael3dprint.mybambuddy.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotFreshnessTest {
    @Test
    fun `a photo fetched after the line is fresh`() = assertFalse(SnapshotFreshness.needsFetch(fetchedAt = 2_000L, freshAfter = 1_000L))

    @Test
    fun `a photo fetched exactly at the line is fresh`() =
        assertFalse(SnapshotFreshness.needsFetch(fetchedAt = 1_000L, freshAfter = 1_000L))

    @Test
    fun `a photo fetched before the line is fetched again`() =
        assertTrue(SnapshotFreshness.needsFetch(fetchedAt = 999L, freshAfter = 1_000L))

    @Test
    fun `no photo fetched in this run is fetched`() = assertTrue(SnapshotFreshness.needsFetch(fetchedAt = null, freshAfter = 1_000L))
}
