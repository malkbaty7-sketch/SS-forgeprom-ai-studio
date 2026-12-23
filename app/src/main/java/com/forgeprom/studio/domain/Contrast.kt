package com.forgeprom.studio.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * v2.2 — نسبة تباين WCAG بين لونين Hex، لفحص أزواج النص/الخلفية
 * في الثيم ولوحات الصور المستخرجة قبل اعتمادها. الحد الأدنى للنص
 * العادي 4.5:1 وللنص الكبير 3:1.
 */
object Contrast {

    const val AA_NORMAL = 4.5
    const val AA_LARGE = 3.0

    /** null عند قيمة ليست #RRGGBB صالحة. */
    fun ratio(foregroundHex: String, backgroundHex: String): Double? {
        val fg = luminance(foregroundHex) ?: return null
        val bg = luminance(backgroundHex) ?: return null
        val lighter = max(fg, bg)
        val darker = min(fg, bg)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun passesAa(foregroundHex: String, backgroundHex: String, largeText: Boolean = false): Boolean {
        val r = ratio(foregroundHex, backgroundHex) ?: return false
        return r >= if (largeText) AA_LARGE else AA_NORMAL
    }

    /** أفضل لون نص (أسود/أبيض) فوق خلفية معطاة، أو null لخلفية فاسدة. */
    fun bestTextOn(backgroundHex: String): String? {
        val onBlack = ratio("#000000", backgroundHex) ?: return null
        val onWhite = ratio("#FFFFFF", backgroundHex) ?: return null
        return if (onBlack >= onWhite) "#000000" else "#FFFFFF"
    }

    private fun luminance(hex: String): Double? {
        val value = hex.trim().removePrefix("#")
        if (value.length != 6 || value.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) {
            return null
        }
        fun channel(start: Int): Double {
            val c = value.substring(start, start + 2).toInt(16) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4)
    }
}
