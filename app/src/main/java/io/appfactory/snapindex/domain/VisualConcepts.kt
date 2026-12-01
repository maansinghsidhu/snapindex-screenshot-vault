package io.appfactory.snapindex.domain

/** Cheap "visual concept" tags from a downsampled pixel grid: dominant hue, theme, photo-likeness. */
object VisualConcepts {
    fun fromPixels(pixels: IntArray): List<String> {
        if (pixels.isEmpty()) return emptyList()
        val tags = mutableListOf<String>()
        var lumSum = 0.0
        val hueBuckets = IntArray(HUE_BUCKETS)
        var saturated = 0
        val distinct = HashSet<Int>()
        pixels.forEach { p ->
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            lumSum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
            distinct += (r shr 5) shl 6 or ((g shr 5) shl 3) or (b shr 5)
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val delta = (max - min).toDouble()
            val sat = if (max == 0) 0.0 else delta / max
            if (sat > SAT_MIN && max > VAL_MIN) {
                saturated++
                hueBuckets[hueBucket(r, g, b, delta)]++
            }
        }
        val lum = lumSum / pixels.size
        tags += if (lum < DARK_LUM) "dark" else "light"
        if (saturated > pixels.size * SAT_SHARE) {
            val top = hueBuckets.indices.maxByOrNull { hueBuckets[it] } ?: 0
            HUE_NAMES[top]?.let { tags += it }
        }
        if (distinct.size > PHOTO_DISTINCT) tags += "photo"
        return tags
    }

    private fun hueBucket(r: Int, g: Int, b: Int, delta: Double): Int {
        val max = maxOf(r, g, b)
        val hue =
            when (max) {
                r -> 60 * (((g - b) / delta) % 6)
                g -> 60 * (((b - r) / delta) + 2)
                else -> 60 * (((r - g) / delta) + 4)
            }.let { if (it < 0) it + 360 else it }
        return (hue / HUE_STEP).toInt() % HUE_BUCKETS
    }

    private const val HUE_BUCKETS = 6
    private const val HUE_STEP = 60.0
    private const val SAT_MIN = 0.35
    private const val VAL_MIN = 70
    private const val SAT_SHARE = 0.12
    private const val DARK_LUM = 0.35
    private const val PHOTO_DISTINCT = 60
    private val HUE_NAMES = mapOf(0 to "red", 1 to "yellow", 2 to "green", 3 to "cyan", 4 to "blue", 5 to "purple")
}
