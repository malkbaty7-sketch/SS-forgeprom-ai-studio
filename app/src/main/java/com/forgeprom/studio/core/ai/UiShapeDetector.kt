package com.forgeprom.studio.core.ai

import kotlin.math.abs

/**
 * R23 — كشف أشكال/عناصر محلي بهيورستكس نقية على شبكة بكسلات مصغّرة.
 *
 * الخطوات: لون الخلفية = النمط اللوني المهيمن → قناع أمامية بمسافة لونية →
 * ملفات إسقاط صفوف/أعمدة لعزل الصفوف ثم المقاطع داخلها → صناديق مرشحة →
 * تصنيف شكلي محافظ (شريط علوي/تنقل سفلي/أيقونة/فاصل/بطاقة/غير مصنف).
 *
 * قرار موثق: لا OpenCV ولا نموذج MediaPipe مخصص في هذه المرحلة (حجم/بيانات
 * تدريب) — تُعاد تقييمهما في R28 بمقاييس مجموعة الصور الذهبية.
 * كل الدوال نقية على (width,height,pixels) لتعمل على JVM دون جهاز.
 */
object UiShapeDetector {

    fun detect(width: Int, height: Int, pixels: IntArray): List<UiElement> {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return emptyList()
        val background = dominantColor(width, height, pixels)
        val fg = BooleanArray(width * height) { i ->
            val p = pixels[i]
            (p ushr 24) >= 128 && colorDistanceSquared(p, background) > DISTANCE_SQ_THRESHOLD
        }
        if (fg.count { it } < width * height / 200) return emptyList()

        val elements = mutableListOf<UiElement>()
        var serial = 0
        for (band in rowBands(width, height, fg)) {
            val segments = columnSegments(width, band.top, band.bottom, fg)
            for (seg in segments) {
                val w = seg.right - seg.left + 1
                val h = band.bottom - band.top + 1
                if (w < width * 0.02f) continue
                if (h < height * 0.012f && w < width * 0.4f) continue
                val box = NormalizedBox(
                    x1 = seg.left * 1000 / width,
                    y1 = band.top * 1000 / height,
                    x2 = (seg.right + 1) * 1000 / width,
                    y2 = (band.bottom + 1) * 1000 / height
                ).coerced()
                if (box.isDegenerate) continue
                val fill = fillRatio(width, seg.left, seg.right, band.top, band.bottom, fg)
                val (type, confidence) = classify(box, fill)
                elements += UiElement(
                    id = "shape-${serial++}",
                    type = type,
                    bounds = box,
                    confidence = confidence
                )
            }
        }
        return elements
    }

    private data class Band(val top: Int, val bottom: Int)
    private data class Segment(val left: Int, val right: Int)

    private fun rowBands(width: Int, height: Int, fg: BooleanArray): List<Band> {
        val active = BooleanArray(height) { y ->
            var count = 0
            var i = y * width
            val end = i + width
            while (i < end) { if (fg[i]) count++; i++ }
            count > width * 0.03f
        }
        val bands = mutableListOf<Band>()
        var start = -1
        var gap = 0
        for (y in 0 until height) {
            if (active[y]) {
                if (start < 0) start = y
                gap = 0
            } else if (start >= 0) {
                gap++
                if (gap > 2) {
                    bands += Band(start, y - gap)
                    start = -1; gap = 0
                }
            }
        }
        if (start >= 0) bands += Band(start, height - 1 - if (active[height - 1]) 0 else gap)
        return bands.filter { it.bottom >= it.top }
    }

    private fun columnSegments(width: Int, top: Int, bottom: Int, fg: BooleanArray): List<Segment> {
        val active = BooleanArray(width) { x ->
            var y = top
            var found = false
            while (y <= bottom && !found) { if (fg[y * width + x]) found = true; y++ }
            found
        }
        val segments = mutableListOf<Segment>()
        var start = -1; var gap = 0
        for (x in 0 until width) {
            if (active[x]) {
                if (start < 0) start = x
                gap = 0
            } else if (start >= 0) {
                gap++
                if (gap > 3) {
                    segments += Segment(start, x - gap)
                    start = -1; gap = 0
                }
            }
        }
        if (start >= 0) segments += Segment(start, width - 1 - if (active[width - 1]) 0 else gap)
        return segments.filter { it.right >= it.left }
    }

    private fun fillRatio(width: Int, left: Int, right: Int, top: Int, bottom: Int, fg: BooleanArray): Float {
        var inside = 0; var total = 0
        for (y in top..bottom) for (x in left..right) {
            total++; if (fg[y * width + x]) inside++
        }
        return if (total == 0) 0f else inside.toFloat() / total.toFloat()
    }

    private fun classify(box: NormalizedBox, fill: Float): Pair<UiElementType, Float> {
        val w = box.width; val h = box.height
        val atTop = box.y1 < 20
        val atBottom = box.y2 > 980
        val fullWidth = w > 920
        return when {
            atTop && fullWidth && h < 120 -> UiElementType.TOP_APP_BAR to 0.60f
            atBottom && fullWidth && h < 140 -> UiElementType.BOTTOM_NAVIGATION to 0.60f
            h <= 18 && w > 400 -> UiElementType.DIVIDER to 0.55f
            w in 40..140 && h in 40..140 && abs(w - h) <= maxOf(w, h) * 0.35f ->
                UiElementType.ICON to 0.50f
            fill > 0.85f && w > 400 && h > 150 -> UiElementType.CARD to 0.50f
            else -> UiElementType.UNKNOWN to 0.45f
        }
    }

    private fun dominantColor(width: Int, height: Int, pixels: IntArray): Int {
        val counts = HashMap<Int, Int>()
        for (i in 0 until width * height) {
            val p = pixels[i]
            if ((p ushr 24) < 128) continue
            val key = ((p and 0xF0F0F0) )
            counts[key] = (counts[key] ?: 0) + 1
        }
        val best = counts.maxByOrNull { it.value }?.key ?: 0xFFFFFF
        return (0xFF shl 24) or best
    }

    private fun colorDistanceSquared(a: Int, b: Int): Int {
        val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val db = (a and 0xFF) - (b and 0xFF)
        return dr * dr + dg * dg + db * db
    }

    private const val DISTANCE_SQ_THRESHOLD = 3600 // مسافة لونية ~60 إجمالاً
}
