package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.backup.SimpleJson

/**
 * R25 — تسلسل/استعادة أجزاء التحليل المنظم للتخزين (Room) والنسخ الاحتياطي.
 * يعتمد SimpleJson النقي (يعمل على JVM دون Android) بدل org.json.
 */
object UiAnalysisSerializer {

    fun encodeElements(elements: List<UiElement>): String =
        SimpleJson.stringify(elements.map { el ->
            linkedMapOf<String, Any?>(
                "id" to el.id, "type" to el.type.name,
                "x1" to el.bounds.x1, "y1" to el.bounds.y1, "x2" to el.bounds.x2, "y2" to el.bounds.y2,
                "text" to el.text, "icon" to el.icon,
                "backgroundHex" to el.backgroundHex, "contentHex" to el.contentHex,
                "state" to el.state.name, "confidence" to el.confidence.toDouble()
            )
        })

    fun decodeElements(json: String): List<UiElement> {
        val arr = SimpleJson.parse(json) as? List<*> ?: return emptyList()
        return arr.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            UiElement(
                id = m.str("id"),
                type = UiElementType.fromName(m.strOrNull("type")),
                bounds = NormalizedBox(m.int("x1"), m.int("y1"), m.int("x2"), m.int("y2")).coerced(),
                text = m.strOrNull("text")?.takeIf { it.isNotBlank() },
                icon = m.strOrNull("icon")?.takeIf { it.isNotBlank() },
                backgroundHex = m.strOrNull("backgroundHex"),
                contentHex = m.strOrNull("contentHex"),
                state = ElementState.fromName(m.strOrNull("state")),
                confidence = m.dbl("confidence").toFloat().coerceIn(0f, 1f)
            )
        }
    }

    fun encodeOcr(blocks: List<OcrBlock>): String =
        SimpleJson.stringify(blocks.map { b ->
            linkedMapOf<String, Any?>(
                "text" to b.text,
                "x1" to b.bounds.x1, "y1" to b.bounds.y1, "x2" to b.bounds.x2, "y2" to b.bounds.y2,
                "script" to b.script.name, "confidence" to b.confidence.toDouble(),
                "elementId" to b.elementId
            )
        })

    fun decodeOcr(json: String): List<OcrBlock> {
        val arr = SimpleJson.parse(json) as? List<*> ?: return emptyList()
        return arr.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val text = m.str("text")
            if (text.isBlank()) return@mapNotNull null
            OcrBlock(
                text = text,
                bounds = NormalizedBox(m.int("x1"), m.int("y1"), m.int("x2"), m.int("y2")).coerced(),
                script = runCatching { TextScript.valueOf(m.strOrNull("script") ?: "LATIN") }.getOrDefault(TextScript.LATIN),
                confidence = m.dbl("confidence").toFloat().coerceIn(0f, 1f),
                elementId = m.strOrNull("elementId")
            )
        }
    }

    fun encodePalette(palette: List<PaletteColor>): String =
        SimpleJson.stringify(palette.map { p ->
            linkedMapOf<String, Any?>(
                "hex" to p.hex, "role" to p.role.name,
                "coveragePercent" to p.coveragePercent.toDouble(),
                "familyAr" to p.familyAr, "familyEn" to p.familyEn
            )
        })

    fun decodePalette(json: String): List<PaletteColor> {
        val arr = SimpleJson.parse(json) as? List<*> ?: return emptyList()
        return arr.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val hex = m.str("hex")
            if (!hex.startsWith("#")) return@mapNotNull null
            PaletteColor(
                hex = hex, role = ColorRole.fromName(m.strOrNull("role")),
                coveragePercent = m.dbl("coveragePercent").toFloat().coerceIn(0f, 100f),
                familyAr = m.str("familyAr"), familyEn = m.str("familyEn")
            )
        }
    }

    fun encodeGeometry(g: UiGeometry): String = SimpleJson.stringify(
        linkedMapOf<String, Any?>(
            "hasStatusBar" to g.hasStatusBar, "hasBottomNav" to g.hasBottomNav,
            "cornerRadiusCategory" to g.cornerRadiusCategory,
            "bodyTextSp" to g.bodyTextSp, "headingTextSp" to g.headingTextSp
        )
    )

    fun decodeGeometry(json: String): UiGeometry {
        val m = SimpleJson.parse(json) as? Map<*, *> ?: return UiGeometry()
        return UiGeometry(
            hasStatusBar = m["hasStatusBar"] == true,
            hasBottomNav = m["hasBottomNav"] == true,
            cornerRadiusCategory = m.str("cornerRadiusCategory"),
            bodyTextSp = (m["bodyTextSp"] as? Number)?.toInt()?.takeIf { it > 0 },
            headingTextSp = (m["headingTextSp"] as? Number)?.toInt()?.takeIf { it > 0 }
        )
    }

    private fun Map<*, *>.str(key: String): String = this[key]?.toString() ?: ""
    private fun Map<*, *>.strOrNull(key: String): String? =
        (this[key]?.toString())?.takeIf { it.isNotBlank() && it != "null" }
    private fun Map<*, *>.int(key: String): Int = (this[key] as? Number)?.toInt() ?: 0
    private fun Map<*, *>.dbl(key: String): Double = (this[key] as? Number)?.toDouble() ?: 0.0
}
