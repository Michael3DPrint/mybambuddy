package io.github.michael3dprint.mybambuddy.domain.policy

import io.github.michael3dprint.mybambuddy.domain.model.HmsStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HmsSourceLogTest {
    private val error = HmsStatus(code = "0x1", fullCode = "03000D000001000B", description = "Secret wording", severity = "2")

    private val log = HmsSourceLog()

    @Test
    fun `the line names the source, the code and the severity but not the description`() {
        val line = log.lineFor("1", HmsSource.LIVE_STATUS, listOf(error))!!
        assertTrue(line.contains("live status"))
        assertTrue(line.contains("03000D000001000B severity 2"))
        assertFalse(line.contains("Secret"))
    }

    @Test
    fun `no errors are logged as none`() {
        assertEquals("Printer 1 errors from no status: none", log.lineFor("1", HmsSource.NO_STATUS, emptyList()))
    }

    @Test
    fun `an unchanged printer gives no second line and a change gives one`() {
        assertEquals(true, log.lineFor("1", HmsSource.LIVE_STATUS, listOf(error)) != null)
        assertNull(log.lineFor("1", HmsSource.LIVE_STATUS, listOf(error)))
        assertEquals(true, log.lineFor("1", HmsSource.SAVED_COPY, emptyList()) != null)
    }

    @Test
    fun `each printer is tracked on its own`() {
        log.lineFor("1", HmsSource.LIVE_STATUS, listOf(error))
        assertEquals(true, log.lineFor("2", HmsSource.LIVE_STATUS, listOf(error)) != null)
    }
}
