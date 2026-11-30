package io.github.michael3dprint.mybambuddy.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagIdsTest {
    @Test
    fun `clean keeps letters and digits in upper case`() {
        assertEquals("", TagIds.clean(null))
        assertEquals("AB12", TagIds.clean(" ab-12 "))
    }

    @Test
    fun `a Bambu tray UUID has 32 characters and is not all zeros`() {
        assertTrue(TagIds.isBambuTrayUuid("B952275D8AAB4DD1853A1DD80A6EA7A2"))
        assertFalse(TagIds.isBambuTrayUuid("0".repeat(32)))
        assertFalse(TagIds.isBambuTrayUuid("ABC"))
        assertFalse(TagIds.isBambuTrayUuid(""))
    }
}
