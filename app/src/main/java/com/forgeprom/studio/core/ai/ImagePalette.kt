package com.forgeprom.studio.core.ai

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** لون واحد مستخرج من اللوحة مع نسبة تغطيته الحقيقية من الصورة. */
data class PaletteSwatch(
    val hex: String,
    val r: Int, val g: Int, val b: Int,
    val coverage: Float
) {
    val luminance: Float get() = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

    /** تشبع HSV تقريبي 0..1 */
    val saturation: Float get() {
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
        if (mx == 0) return 0f
        return (mx - mn).toFloat() / mx.toFloat()
    }

    /** زاوية Hue بالدرجات 0..360 (رمادي بلا لون = -1) */
    val hue: Float get() {
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = (mx - mn).toFloat()
        if (d == 0f) return -1f
        val h = when (mx) {
            r -> (60f * (((g - b) / d) % 6f) + 360f) % 360f
            g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }
        return h
    }
}

/**
 * R22 — لوحة ألوان نقية (Median-Cut) بأدوار دلالية.
 * بديل عن التكميم الخشن السابق: متوسطات حقيقية لكل صندوق لوني + نسب تغطية،
 * ثم إسناد أدوار (خلفية/سطح/نص/أساسي/تمييز/حدود) بقواعد معلنة وقابلة للاختبار على JVM.
 */
object ImagePalette {

    fun extract(pixels: List<Int>, maxColors: Int = 6): List<PaletteSwatch> {
        val opaque = pixels.filter { (it ushr 24) >= 128 }
            .map { Triple((it and 0xFF0000) shr 16, (it and 0x00FF00) shr 8, it and 0x0000FF) }
        if (opaque.isEmpty()) return emptyList()
        val total = opaque.size

        var boxes: List<List<Triple<Int, Int, Int>>> = listOf(opaque)
        while (boxes.size < maxColors) {
            val idx = boxes.indices
                .filter { boxes[it].size > 1 }
                .maxByOrNull { boxScore(boxes[it]) } ?: break
            val box = boxes[idx]
            val ranges = intArrayOf(
                (box.maxOf { it.first } - box.minOf { it.first }),
                (box.maxOf { it.second } - box.minOf { it.second }),
                (box.maxOf { it.third } - box.minOf { it.third })
            )
            val channel = ranges.indices.maxByOrNull { ranges[it] } ?: break
            if (ranges[channel] == 0) break
            val sorted = box.sortedBy {
                when (channel) { 0 -> it.first; 1 -> it.second; else -> it.third }
            }
            val mid = (sorted.size / 2).coerceIn(1, sorted.size - 1)
            boxes = boxes.toMutableList().also {
                it[idx] = sorted.subList(0, mid)
                it.add(sorted.subList(mid, sorted.size))
            }
        }
        return boxes.map { box ->
            val r = box.map { it.first }.average().toInt()
            val g = box.map { it.second }.average().toInt()
            val b = box.map { it.third }.average().toInt()
            PaletteSwatch(
                hex = String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b),
                r = r, g = g, b = b,
                coverage = box.size.toFloat() / total.toFloat()
            )
        }.sortedByDescending { it.coverage }
    }

    private fun boxScore(box: List<Triple<Int, Int, Int>>): Int {
        val range = max(
            box.maxOf { it.first } - box.minOf { it.first },
            max(box.maxOf { it.second } - box.minOf { it.second }, box.maxOf { it.third } - box.minOf { it.third })
        )
        return range * box.size
    }

    fun assignRoles(swatches: List<PaletteSwatch>): List<PaletteColor> {
        if (swatches.isEmpty()) return emptyList()
        val sorted = swatches.sortedByDescending { it.coverage }
        val used = mutableSetOf<Int>()
        val result = mutableListOf<PaletteColor>()

        fun take(swatch: PaletteSwatch, role: ColorRole) {
            used += swatches.indexOf(swatch)
            val (ar, en) = familyName(swatch.r, swatch.g, swatch.b)
            result += PaletteColor(swatch.hex, role, swatch.coverage * 100f, ar, en)
        }

        val background = sorted[0]
        take(background, ColorRole.BACKGROUND)
        val surface = sorted.getOrNull(1)
        if (surface != null) take(surface, ColorRole.SURFACE)

        val remaining = sorted.filterIndexed { i, _ -> i !in used }
        // النص: أعلى تباين لمعانٍ مع الخلفية (مع كسر تعادل بالتغطية)
        remaining.maxByOrNull {
            abs(it.luminance - background.luminance) * 10f + it.coverage
        }?.let { take(it, ColorRole.TEXT) }

        // الأساسي: الأكثر تشبعاً بتغطية لا تقل عن 1%
        sorted.filterIndexed { i, _ -> i !in used }
            .filter { it.coverage >= 0.01f }
            .maxByOrNull { it.saturation }?.let { take(it, ColorRole.PRIMARY) }

        // التمييز: التالي تشبعاً بلون مختلف بما يكفي عن الأساسي
        val primary = result.firstOrNull { it.role == ColorRole.PRIMARY }
            ?.let { p -> sorted.firstOrNull { it.hex == p.hex } }
        sorted.filterIndexed { i, _ -> i !in used }
            .filter { it.coverage >= 0.005f }
            .maxByOrNull { s ->
                val hueDiff = if (primary == null || s.hue < 0f || primary.hue < 0f) 180f
                    else abs(s.hue - primary.hue).let { min(it, 360f - it) }
                s.saturation * 100f + hueDiff
            }?.let { take(it, ColorRole.ACCENT) }

        // الحدود: الأقل تشبعاً المتبقي (رمادي/محايد غالباً)
        sorted.filterIndexed { i, _ -> i !in used }
            .minByOrNull { it.saturation }?.let { take(it, ColorRole.BORDER) }

        return result
    }

    fun isDark(palette: List<PaletteColor>): Boolean? {
        val bg = palette.firstOrNull { it.role == ColorRole.BACKGROUND } ?: return null
        val rgb = hexToRgb(bg.hex) ?: return null
        val lum = (0.299 * rgb.first + 0.587 * rgb.second + 0.114 * rgb.third) / 255.0
        return lum < 0.35
    }

    fun hexToRgb(hex: String): Triple<Int, Int, Int>? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return null
        val v = clean.toIntOrNull(16) ?: return null
        return Triple((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
    }

    /** اسم عائلة اللون (عربي/إنجليزي) من HSV — أبيض/أسود/رمادي/بني حالات خاصة. */
    fun familyName(r: Int, g: Int, b: Int): Pair<String, String> {
        val sw = PaletteSwatch("", r, g, b, 0f)
        val v = max(r, max(g, b)) / 255f
        val s = sw.saturation
        if (v >= 0.93f && s <= 0.12f) return "أبيض" to "White"
        if (v <= 0.12f) return "أسود" to "Black"
        if (s <= 0.12f) {
            return when {
                v >= 0.75f -> "رمادي فاتح" to "Light gray"
                v <= 0.30f -> "رمادي داكن" to "Dark gray"
                else -> "رمادي" to "Gray"
            }
        }
        val hue = sw.hue
        val baseAr: String; val baseEn: String
        when {
            hue < 15f || hue >= 345f -> { baseAr = "أحمر"; baseEn = "Red" }
            hue < 45f -> {
                if (v < 0.55f && s > 0.35f) { baseAr = "بني"; baseEn = "Brown" }
                else { baseAr = "برتقالي"; baseEn = "Orange" }
            }
            hue < 70f -> { baseAr = "أصفر"; baseEn = "Yellow" }
            hue < 160f -> { baseAr = "أخضر"; baseEn = "Green" }
            hue < 200f -> { baseAr = "سماوي"; baseEn = "Cyan" }
            hue < 255f -> { baseAr = "أزرق"; baseEn = "Blue" }
            hue < 290f -> { baseAr = "بنفسجي"; baseEn = "Purple" }
            hue < 345f -> { baseAr = "وردي"; baseEn = "Pink" }
            else -> { baseAr = "أحمر"; baseEn = "Red" }
        }
        val prefixAr = when {
            v >= 0.80f -> "فاتح"
            v <= 0.35f -> "داكن"
            else -> ""
        }
        val prefixEn = when {
            v >= 0.80f -> "Light "
            v <= 0.35f -> "Dark "
            else -> ""
        }
        val ar = if (prefixAr.isEmpty()) baseAr else "$prefixAr $baseAr"
        return ar to (prefixEn + baseEn)
    }
}
