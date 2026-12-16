package hu.koltsegvetes.app

import hu.koltsegvetes.app.util.HslColor
import org.junit.Assert.assertEquals
import org.junit.Test

class HslColorTest {

    @Test
    fun knownColors() {
        assertEquals(0xFFFF0000L, HslColor(0f, 1f, 0.5f).toArgb())
        assertEquals(0xFFFF0000L, HslColor(360f, 1f, 0.5f).toArgb())
        assertEquals(0xFF00FF00L, HslColor(120f, 1f, 0.5f).toArgb())
        assertEquals(0xFF0000FFL, HslColor(240f, 1f, 0.5f).toArgb())
        assertEquals(0xFFFFFFFFL, HslColor(200f, 1f, 1f).toArgb())
        assertEquals(0xFF000000L, HslColor(200f, 1f, 0f).toArgb())
    }

    @Test
    fun convertingBackAndForthKeepsTheColor() {
        listOf(
            0xFFA5D6A7L, 0xFF2E7D32L, 0xFF1565C0L, 0xFFC2185BL, 0xFFFFF59DL,
            0xFF37474FL, 0xFF808080L, 0xFF000000L, 0xFFFFFFFFL
        ).forEach { assertEquals(it, HslColor.fromArgb(it).toArgb()) }
    }
}
