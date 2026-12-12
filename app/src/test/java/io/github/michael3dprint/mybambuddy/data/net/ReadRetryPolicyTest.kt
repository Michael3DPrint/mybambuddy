package io.github.michael3dprint.mybambuddy.data.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadRetryPolicyTest {
    @Test
    fun `the pauses are one second and then two`() {
        assertEquals(1_000L, ReadRetryPolicy.pauseBeforeRepeat(0))
        assertEquals(2_000L, ReadRetryPolicy.pauseBeforeRepeat(1))
    }

    @Test
    fun `no repeat is left after the second`() {
        assertEquals(2, ReadRetryPolicy.MAX_REPEATS)
        assertNull(ReadRetryPolicy.pauseBeforeRepeat(2))
    }

    @Test
    fun `only a GET or HEAD is a read`() {
        assertTrue(ReadRetryPolicy.isRead("GET"))
        assertTrue(ReadRetryPolicy.isRead("HEAD"))
        assertFalse(ReadRetryPolicy.isRead("POST"))
        assertFalse(ReadRetryPolicy.isRead("PUT"))
        assertFalse(ReadRetryPolicy.isRead("DELETE"))
    }
}
