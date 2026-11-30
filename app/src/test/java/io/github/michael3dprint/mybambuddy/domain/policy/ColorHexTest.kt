package io.github.michael3dprint.mybambuddy.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorHexTest {
    @Test
    fun `strip removes spaces and the leading hash`() = assertEquals("307fe2", ColorHex.strip(" #307fe2 "))

    @Test
    fun `rgb keeps the six colour characters in upper case`() = assertEquals("307FE2", ColorHex.rgb("#307fe2ff"))

    @Test
    fun `rgb is null when shorter than six characters`() {
        assertNull(ColorHex.rgb("abc"))
        assertNull(ColorHex.rgb(""))
    }
}
