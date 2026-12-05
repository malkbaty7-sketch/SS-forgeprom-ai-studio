package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.backup.SimpleJson
import org.json.JSONArray
import org.json.JSONObject

/**
 * R24 — محلل JSON مشترك لتحليل الواجهة السحابي لكل المزودين (Gemini مباشرة
 * وProviderConnector ببروتوكولاته الثلاثة)، بدل التحليل السطري البدائي السابق.
 * يستخدم [SimpleJson] النقي في التحليل ليعمل في اختبارات JVM دون Robolectric،
 * يتحقق من المخطط، يقصّ القيم خارج النطاق، ولا يختلق ثقة ثابتة.
 */
object UiAnalysisParser {

    const val PROMPT: String =
        "Analyze this mobile app UI screenshot for INSPIRATION ONLY — never claim to recover source code. " +
        "Return ONLY valid JSON matching this schema: " +
        "{screenType:string, direction:\"RTL\"|\"LTR\"|\"MIXED\", isDark:boolean, " +
        "elements:[{type, bounds:{x1,y1,x2,y2} with integers 0..1000 from top-left, text (exact visible text or null), " +
        "icon (semantic icon name in English or null), backgroundHex, contentHex, state, confidence 0..1}], " +
        "ocrBlocks:[{text, bounds:{x1,y1,x2,y2}, confidence}], " +
        "palette:[{hex, role: BACKGROUND|SURFACE|TEXT|PRIMARY|ACCENT|BORDER, coveragePercent}], " +
        "geometry:{hasStatusBar:boolean, hasBottomNav:boolean, cornerRadius:string, bodyTextSp:number, headingTextSp:number}, " +
        "assumptions:[string], confidence:number}. " +
        "Element type MUST be one of: TOP_APP_BAR, BOTTOM_NAVIGATION, TAB_BAR, BUTTON, FILLED_BUTTON, TEXT_BUTTON, " +
        "ICON_BUTTON, FAB, TEXT_FIELD, SEARCH_FIELD, CARD, LIST_ITEM, RECYCLER_LIST, GRID_ITEM, IMAGE, ICON, TEXT, " +
        "HEADING, CHIP, SWITCH, CHECKBOX, RADIO, SLIDER, PROGRESS_BAR, DIALOG, BOTTOM_SHEET, DIVIDER, AVATAR, BADGE, " +
        "CAROUSEL, UNKNOWN. " +
        "State MUST be one of: NONE, SELECTED, DISABLED, FILLED, EMPTY_HINT, ACTIVE_TAB, CHECKED, UNCHECKED, LOADING, BADGE. " +
        "Rules: coordinates are normalized 0..1000 (x from left, y from top); " +
        "transcribe visible text EXACTLY including Arabic — never invent text that is not clearly readable, " +
        "lower confidence instead of guessing; order elements in reading order (right-to-left for Arabic screens); " +
        "describe approximate layout and colors only; do not claim exact measurements."

    /** مخطط Gemini Structured Output (responseSchema). */
    fun geminiSchema(): JSONObject {
        fun strEnum(values: List<String>) = JSONObject()
            .put("type", "STRING").put("enum", JSONArray(values))
        fun box() = JSONObject().put("type", "OBJECT").put("properties", JSONObject()
            .put("x1", JSONObject().put("type", "INTEGER"))
            .put("y1", JSONObject().put("type", "INTEGER"))
            .put("x2", JSONObject().put("type", "INTEGER"))
            .put("y2", JSONObject().put("type", "INTEGER")))
        fun num() = JSONObject().put("type", "NUMBER")
        fun integer() = JSONObject().put("type", "INTEGER")
        fun str() = JSONObject().put("type", "STRING")
        fun bool() = JSONObject().put("type", "BOOLEAN")
        return JSONObject().put("type", "OBJECT").put("properties", JSONObject()
            .put("screenType", str())
            .put("direction", strEnum(listOf("RTL", "LTR", "MIXED")))
            .put("isDark", bool())
            .put("elements", JSONObject().put("type", "ARRAY").put("items", JSONObject()
                .put("type", "OBJECT").put("properties", JSONObject()
                    .put("type", strEnum(UiElementType.entries.map { it.name }))
                    .put("bounds", box())
                    .put("text", str())
                    .put("icon", str())
                    .put("backgroundHex", str())
                    .put("contentHex", str())
                    .put("state", strEnum(ElementState.entries.map { it.name }))
                    .put("confidence", num()))))
            .put("ocrBlocks", JSONObject().put("type", "ARRAY").put("items", JSONObject()
                .put("type", "OBJECT").put("properties", JSONObject()
                    .put("text", str()).put("bounds", box()).put("confidence", num()))))
            .put("palette", JSONObject().put("type", "ARRAY").put("items", JSONObject()
                .put("type", "OBJECT").put("properties", JSONObject()
                    .put("hex", str())
                    .put("role", strEnum(ColorRole.entries.map { it.name }))
                    .put("coveragePercent", num()))))
            .put("geometry", JSONObject().put("type", "OBJECT").put("properties", JSONObject()
                .put("hasStatusBar", bool()).put("hasBottomNav", bool())
                .put("cornerRadius", str())
                .put("bodyTextSp", integer()).put("headingTextSp", integer())))
            .put("assumptions", JSONObject().put("type", "ARRAY").put("items", str()))
            .put("confidence", num()))
    }

    fun parse(text: String, source: AnalysisSource, sourceLabel: String): UiAnalysisResult? {
        val json = extractObject(text) ?: return null
        val elements = mutableListOf<UiElement>()
        val arr = json["elements"] as? List<*>
        if (arr != null) {
            for (i in 0 until minOf(arr.size, MAX_ELEMENTS)) {
                val el = arr[i] as? Map<*, *> ?: continue
                val bounds = parseBox(el["bounds"] as? Map<*, *>) ?: continue
                val confidence = el.numOrDefault("confidence", 0.5).toFloat().coerceIn(0f, 1f)
                elements += UiElement(
                    id = "cloud-$i",
                    type = UiElementType.fromName(el.strOrNull("type")),
                    bounds = bounds,
                    text = el.strOrNull("text"),
                    icon = el.strOrNull("icon"),
                    backgroundHex = normalizeHex(el.strOrNull("backgroundHex")),
                    contentHex = normalizeHex(el.strOrNull("contentHex")),
                    state = ElementState.fromName(el.strOrNull("state")),
                    confidence = confidence
                )
            }
        }
        val ocr = mutableListOf<OcrBlock>()
        val ocrArr = json["ocrBlocks"] as? List<*>
        if (ocrArr != null) {
            for (i in 0 until minOf(ocrArr.size, MAX_OCR)) {
                val o = ocrArr[i] as? Map<*, *> ?: continue
                val t = o.strOrNull("text")?.trim().orEmpty()
                val b = parseBox(o["bounds"] as? Map<*, *>) ?: continue
                if (t.isEmpty()) continue
                ocr += OcrBlock(
                    text = t, bounds = b, script = detectTextScript(t),
                    confidence = o.numOrDefault("confidence", 0.7).toFloat().coerceIn(0f, 1f)
                )
            }
        }
        val palette = mutableListOf<PaletteColor>()
        val palArr = json["palette"] as? List<*>
        if (palArr != null) {
            for (i in 0 until minOf(palArr.size, MAX_PALETTE)) {
                val p = palArr[i] as? Map<*, *> ?: continue
                val hex = normalizeHex(p.strOrNull("hex")) ?: continue
                val rgb = ImagePalette.hexToRgb(hex)
                val (ar, en) = if (rgb != null) ImagePalette.familyName(rgb.first, rgb.second, rgb.third)
                    else "" to ""
                palette += PaletteColor(
                    hex = hex, role = ColorRole.fromName(p.strOrNull("role")),
                    coveragePercent = p.numOrDefault("coveragePercent", 0.0).toFloat().coerceIn(0f, 100f),
                    familyAr = ar, familyEn = en
                )
            }
        }
        val geoObj = json["geometry"] as? Map<*, *>
        val geometry = UiGeometry(
            hasStatusBar = geoObj?.get("hasStatusBar") == true,
            hasBottomNav = geoObj?.get("hasBottomNav") == true,
            cornerRadiusCategory = geoObj?.strOrNull("cornerRadius").orEmpty(),
            bodyTextSp = (geoObj?.get("bodyTextSp") as? Number)?.toInt()?.takeIf { it > 0 },
            headingTextSp = (geoObj?.get("headingTextSp") as? Number)?.toInt()?.takeIf { it > 0 }
        )
        val assumptions = mutableListOf<String>()
        val assArr = json["assumptions"] as? List<*>
        if (assArr != null) for (i in 0 until minOf(assArr.size, MAX_ASSUMPTIONS)) {
            (assArr[i] as? String)?.trim()?.takeIf { it.isNotBlank() }?.let { assumptions += it.take(300) }
        }
        val direction = runCatching {
            LayoutDirection.valueOf((json.strOrNull("direction") ?: "LTR").uppercase())
        }.getOrDefault(LayoutDirection.LTR)
        val isDark = json["isDark"] as? Boolean
        val confidence = if (json.containsKey("confidence") && json["confidence"] is Number) {
            json.numOrDefault("confidence", 0.5).toFloat().coerceIn(0f, 1f)
        } else {
            elements.map { it.confidence }.average().takeIf { !it.isNaN() }?.toFloat()?.coerceIn(0f, 1f) ?: 0.5f
        }
        return UiAnalysisResult(
            screenType = json.strOrNull("screenType") ?: "غير محدد",
            direction = direction,
            isDark = isDark,
            elements = elements,
            ocrBlocks = ocr,
            palette = palette,
            geometry = geometry,
            assumptions = assumptions + "تحليل سحابي تقريبي للاستلهام فقط — المواضع والألوان تقديرية.",
            confidence = confidence,
            source = source,
            sourceLabel = sourceLabel
        )
    }

    private fun extractObject(text: String): Map<*, *>? {
        val start = text.indexOf('{'); val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { SimpleJson.parse(text.substring(start, end + 1)) as? Map<*, *> }.getOrNull()
    }

    private fun parseBox(obj: Map<*, *>?): NormalizedBox? {
        if (obj == null) return null
        val box = NormalizedBox(
            x1 = (obj["x1"] as? Number)?.toInt() ?: 0,
            y1 = (obj["y1"] as? Number)?.toInt() ?: 0,
            x2 = (obj["x2"] as? Number)?.toInt() ?: 0,
            y2 = (obj["y2"] as? Number)?.toInt() ?: 0
        ).coerced()
        return if (box.isDegenerate) null else box
    }

    private fun normalizeHex(raw: String?): String? {
        val clean = raw?.trim()?.removePrefix("#") ?: return null
        if (clean.length != 6) return null
        if (clean.toIntOrNull(16) == null) return null
        return "#" + clean.uppercase()
    }

    private fun Map<*, *>.strOrNull(key: String): String? =
        (this[key] as? String)?.trim()?.takeIf { it.isNotBlank() }

    private fun Map<*, *>.numOrDefault(key: String, default: Double): Double =
        (this[key] as? Number)?.toDouble() ?: default

    private const val MAX_ELEMENTS = 60
    private const val MAX_OCR = 120
    private const val MAX_PALETTE = 8
    private const val MAX_ASSUMPTIONS = 10
}
