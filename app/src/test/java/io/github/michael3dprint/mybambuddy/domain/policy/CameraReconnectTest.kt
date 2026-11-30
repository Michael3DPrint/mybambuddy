package io.github.michael3dprint.mybambuddy.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraReconnectTest {
    private val steady = Backoff(maxMillis = 15_000L, jitter = 0.0)

    @Test
    fun `the wait doubles from one second and never passes fifteen`() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 15_000L, 15_000L), (0..5).map { CameraReconnect.waitMillis(it, steady) })
    }

    @Test
    fun `it retries below five failures and gives up at five`() {
        assertTrue((0..4).all { CameraReconnect.shouldRetry(it) })
        assertFalse(CameraReconnect.shouldRetry(5))
    }
}
