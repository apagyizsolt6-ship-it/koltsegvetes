package hu.koltsegvetes.app.util

import kotlin.math.abs
import kotlin.math.roundToInt

/** Szín a csúszkákhoz: [hue] 0..360, [saturation] és [lightness] 0..1. */
data class HslColor(val hue: Float, val saturation: Float, val lightness: Float) {

    /** Átlátszatlan szín 0xAARRGGBB alakban. */
    fun toArgb(): Long {
        val chroma = (1 - abs(2 * lightness - 1)) * saturation
        val sector = (hue.mod(360f)) / 60
        val second = chroma * (1 - abs(sector.mod(2f) - 1))
        val (red, green, blue) = when (sector.toInt()) {
            0 -> Triple(chroma, second, 0f)
            1 -> Triple(second, chroma, 0f)
            2 -> Triple(0f, chroma, second)
            3 -> Triple(0f, second, chroma)
            4 -> Triple(second, 0f, chroma)
            else -> Triple(chroma, 0f, second)
        }
        val base = lightness - chroma / 2
        fun channel(value: Float): Long = ((value + base) * 255).roundToInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (channel(red) shl 16) or (channel(green) shl 8) or channel(blue)
    }

    companion object {
        fun fromArgb(argb: Long): HslColor {
            val red = ((argb shr 16) and 0xFF) / 255f
            val green = ((argb shr 8) and 0xFF) / 255f
            val blue = (argb and 0xFF) / 255f
            val highest = maxOf(red, green, blue)
            val lowest = minOf(red, green, blue)
            val delta = highest - lowest
            val lightness = (highest + lowest) / 2
            if (delta == 0f) return HslColor(0f, 0f, lightness)
            val hue = 60 * when (highest) {
                red -> ((green - blue) / delta).mod(6f)
                green -> (blue - red) / delta + 2
                else -> (red - green) / delta + 4
            }
            return HslColor(hue, (delta / (1 - abs(2 * lightness - 1))).coerceIn(0f, 1f), lightness)
        }
    }
}
