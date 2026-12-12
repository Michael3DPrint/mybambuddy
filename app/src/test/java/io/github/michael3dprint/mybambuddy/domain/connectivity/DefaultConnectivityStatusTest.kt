package io.github.michael3dprint.mybambuddy.domain.connectivity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultConnectivityStatusTest {
    @Test
    fun `by default one failure is enough`() {
        val status = DefaultConnectivityStatus()
        status.markOffline(1L)
        assertTrue(status.state.value.isOffline)
        assertEquals(1L, status.state.value.dataFrom)
    }

    @Test
    fun `with a threshold of two a single failure does not switch the app offline`() {
        val status = DefaultConnectivityStatus(failuresBeforeOffline = 2)
        status.markOffline(1L)
        assertFalse(status.state.value.isOffline)
        status.markOffline(1L)
        assertTrue(status.state.value.isOffline)
    }

    @Test
    fun `a success between failures starts the count again`() {
        val status = DefaultConnectivityStatus(failuresBeforeOffline = 2)
        status.markUnreachable()
        status.markOnline()
        status.markUnreachable()
        assertFalse(status.state.value.isOffline)
    }

    @Test
    fun `a success clears the offline state at once`() {
        val status = DefaultConnectivityStatus(failuresBeforeOffline = 2)
        status.markUnreachable()
        status.markUnreachable()
        assertTrue(status.state.value.isOffline)
        status.markOnline()
        assertFalse(status.state.value.isOffline)
    }

    @Test
    fun `during the grace a failure still switches the app offline so controls stay off`() {
        var now = 1_000L
        val status = DefaultConnectivityStatus(failuresBeforeOffline = 2, clock = { now })
        status.beginGrace()
        status.markOffline(5L)
        status.markOffline(5L)
        val state = status.state.value
        assertTrue(state.isOffline)
        assertTrue(state.inGrace(now))
        assertFalse(state.answered)
    }

    @Test
    fun `the grace ends after fifteen seconds`() {
        var now = 1_000L
        val status = DefaultConnectivityStatus(clock = { now })
        status.beginGrace()
        assertTrue(status.state.value.inGrace(now + 14_999L))
        assertFalse(status.state.value.inGrace(now + 15_000L))
    }

    @Test
    fun `a success ends the grace at once and records that the server answered`() {
        var now = 1_000L
        val lines = mutableListOf<String>()
        val status = DefaultConnectivityStatus(clock = { now }, log = { lines += it })
        status.beginGrace()
        now += 2_500L
        status.markOnline()
        assertFalse(status.state.value.inGrace(now))
        assertTrue(status.state.value.answered)
        assertEquals(listOf("First live answer after 2500 ms"), lines)
    }

    @Test
    fun `only the first answer after the grace begins is logged`() {
        var now = 1_000L
        val lines = mutableListOf<String>()
        val status = DefaultConnectivityStatus(clock = { now }, log = { lines += it })
        status.beginGrace()
        status.markOnline()
        status.markOnline()
        assertEquals(1, lines.size)
    }

    @Test
    fun `returning to the foreground starts a new grace and clears answered`() {
        var now = 1_000L
        val status = DefaultConnectivityStatus(clock = { now })
        status.markOnline()
        assertTrue(status.state.value.answered)
        status.beginGrace()
        assertFalse(status.state.value.answered)
        assertTrue(status.state.value.inGrace(now))
    }
}
