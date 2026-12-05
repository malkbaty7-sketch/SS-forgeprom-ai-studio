package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.data.ForgepromDatabase
import com.forgeprom.studio.core.settings.PromptLanguage
import com.forgeprom.studio.domain.IdeaAnalyzer
import com.forgeprom.studio.domain.PromptBuilder
import com.forgeprom.studio.domain.QualityChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R22–R28 — اختبارات وحدة نقية على JVM لتحليل الواجهات المنظم:
 * نموذج الشجرة، لوحة Median-Cut والأدوار، كاشف الأشكال، المحلل السحابي المشترك،
 * التسوية محلي+سحابي، التسلسل، هيكل Compose، حقن مواصفات الواجهة في PromptBuilder،
 * وعقد ترحيل Room v5 الإضافي.
 */
class UiAnalysisPipelineTest {

    @Test
    fun normalizedBoxComputesIouCoercionAndContainment() {
        val raw = NormalizedBox(x1 = 900, y1 = -20, x2 = 100, y2 = 1200).coerced()
        assertEquals(NormalizedBox(100, 0, 900, 1000), raw)
        assertTrue(raw.containsPoint(500, 500))
        assertFalse(raw.containsPoint(50, 500))

        val a = NormalizedBox(0, 0, 200, 200)
        val b = NormalizedBox(100, 100, 300, 300)
        val expected = (100f * 100f) / (40000f + 40000f - 10000f)
        assertEquals(expected, a.iou(b), 0.001f)
        assertEquals(0f, a.iou(NormalizedBox(400, 400, 500, 500)), 0.0001f)
    }

    @Test
    fun detectTextScriptDistinguishesArabicLatinAndMixed() {
        assertEquals(TextScript.ARABIC, detectTextScript("تسجيل الدخول"))
        assertEquals(TextScript.LATIN, detectTextScript("Sign in 2026"))
        assertEquals(TextScript.MIXED, detectTextScript("مرحبا Kotlin"))
    }

    @Test
    fun medianCutPaletteExtractsRolesDarkModeAndArabicColorFamilies() {
        val pixels = ArrayList<Int>(1000)
        // 70% dark navy background (#121826), 18% dark surface (#1E293B),
        // 7% white text (#F8FAFC), 5% vivid blue primary (#2563EB)
        repeat(700) { pixels += 0xFF121826.toInt() }
        repeat(180) { pixels += 0xFF1E293B.toInt() }
        repeat(70) { pixels += 0xFFF8FAFC.toInt() }
        repeat(50) { pixels += 0xFF2563EB.toInt() }
        repeat(40) { pixels += 0x00FF00FF } // transparent ignored

        val swatches = ImagePalette.extract(pixels, maxColors = 4)
        assertEquals(4, swatches.size)
        val roles = ImagePalette.assignRoles(swatches)
        val bg = roles.firstOrNull { it.role == ColorRole.BACKGROUND }
        val text = roles.firstOrNull { it.role == ColorRole.TEXT }
        val primary = roles.firstOrNull { it.role == ColorRole.PRIMARY }
        assertNotNull(bg)
        assertNotNull(text)
        assertNotNull(primary)
        assertEquals("#121826", bg!!.hex)
        assertEquals("#F8FAFC", text!!.hex)
        assertEquals("أبيض", text.familyAr)
        assertEquals("#2563EB", primary!!.hex)
        assertTrue(primary.familyAr.contains("أزرق"))
        assertEquals(true, ImagePalette.isDark(roles))
    }

    @Test
    fun shapeDetectorFindsTopAppBarCardAndBottomNavigationOnSyntheticScreen() {
        val w = 100
        val h = 200
        val bg = 0xFFFFFFFF.toInt()
        val bar = 0xFF1D4ED8.toInt()
        val card = 0xFF0F172A.toInt()
        val pixels = IntArray(w * h) { bg }

        // Top app bar y=0..11 across full width
        for (y in 0..11) for (x in 0 until w) pixels[y * w + x] = bar
        // Dense card y=40..90, x=8..91
        for (y in 40..90) for (x in 8..91) pixels[y * w + x] = card
        // Bottom nav y=184..199 across full width
        for (y in 184 until h) for (x in 0 until w) pixels[y * w + x] = bar

        val elements = UiShapeDetector.detect(w, h, pixels)
        val types = elements.map { it.type }
        assertTrue("Expected TOP_APP_BAR in $types", UiElementType.TOP_APP_BAR in types)
        assertTrue("Expected CARD in $types", UiElementType.CARD in types)
        assertTrue("Expected BOTTOM_NAVIGATION in $types", UiElementType.BOTTOM_NAVIGATION in types)
        assertTrue(elements.all { it.confidence in 0.4f..0.7f })
    }

    @Test
    fun parserExtractsStructuredCloudPayloadCoercesBoundsAndAvoidsFakeConfidence() {
        val raw = """
            ```json
            {
              "screenType": "شاشة تسجيل دخول",
              "direction": "RTL",
              "isDark": false,
              "elements": [
                {
                  "type": "HEADING",
                  "bounds": {"x1": 200, "y1": 80, "x2": 800, "y2": 150},
                  "text": "أهلاً بك",
                  "state": "NONE",
                  "confidence": 0.9
                },
                {
                  "type": "FILLED_BUTTON",
                  "bounds": {"x1": -10, "y1": 700, "x2": 1200, "y2": 780},
                  "text": "دخول",
                  "icon": "login",
                  "backgroundHex": "2563eb",
                  "state": "SELECTED",
                  "confidence": 0.8
                },
                {
                  "type": "BUTTON",
                  "bounds": {"x1": 100, "y1": 100, "x2": 100, "y2": 100},
                  "confidence": 0.9
                }
              ],
              "ocrBlocks": [
                {"text": "أهلاً بك", "bounds": {"x1": 200, "y1": 80, "x2": 800, "y2": 150}, "confidence": 0.95}
              ],
              "palette": [
                {"hex": "#FFFFFF", "role": "BACKGROUND", "coveragePercent": 82.5},
                {"hex": "not-a-hex", "role": "PRIMARY", "coveragePercent": 10}
              ],
              "geometry": {"hasStatusBar": true, "hasBottomNav": false, "cornerRadius": "medium", "bodyTextSp": 14, "headingTextSp": 24},
              "assumptions": ["حجم الخط تقديري"]
            }
            ```
        """.trimIndent()

        val parsed = UiAnalysisParser.parse(raw, AnalysisSource.CLOUD, "Gemini")
        assertNotNull(parsed)
        assertEquals("شاشة تسجيل دخول", parsed!!.screenType)
        assertEquals(LayoutDirection.RTL, parsed.direction)
        assertEquals(false, parsed.isDark)
        // Degenerate zero-area button is dropped
        assertEquals(2, parsed.elements.size)
        assertEquals(NormalizedBox(0, 700, 1000, 780), parsed.elements[1].bounds)
        assertEquals("#2563EB", parsed.elements[1].backgroundHex)
        assertEquals(1, parsed.ocrBlocks.size)
        assertEquals(TextScript.ARABIC, parsed.ocrBlocks.single().script)
        assertEquals(1, parsed.palette.size)
        assertEquals("أبيض", parsed.palette.single().familyAr)
        // Confidence omitted in payload -> mean of element confidences (0.85), not fabricated when empty
        assertEquals(0.85f, parsed.confidence, 0.01f)
        assertNull(UiAnalysisParser.parse("not json at all", AnalysisSource.CLOUD, "x"))
    }

    @Test
    fun mergerReconcilesOverlappingElementsKeepsLocalMeasuredPaletteAndUnmatchedShapes() {
        val local = UiAnalysisResult(
            screenType = "غير محدد — وصف بصري محلي",
            direction = LayoutDirection.LTR,
            isDark = true,
            elements = listOf(
                UiElement("l1", UiElementType.UNKNOWN, NormalizedBox(100, 700, 900, 780), text = "Sign in", confidence = 0.5f),
                UiElement("l2", UiElementType.DIVIDER, NormalizedBox(50, 500, 950, 508), confidence = 0.55f)
            ),
            ocrBlocks = listOf(OcrBlock("Sign in", NormalizedBox(120, 710, 880, 770), TextScript.LATIN, 0.8f)),
            palette = listOf(PaletteColor("#111827", ColorRole.BACKGROUND, 80f, "رمادي داكن", "Dark gray")),
            confidence = 0.52f,
            source = AnalysisSource.LOCAL,
            sourceLabel = "محلي"
        )
        val cloud = UiAnalysisResult(
            screenType = "تسجيل دخول",
            direction = LayoutDirection.RTL,
            isDark = true,
            elements = listOf(
                UiElement("c1", UiElementType.FILLED_BUTTON, NormalizedBox(110, 705, 890, 785), text = "تسجيل الدخول", icon = "login", confidence = 0.9f)
            ),
            ocrBlocks = listOf(
                OcrBlock("تسجيل الدخول", NormalizedBox(200, 715, 800, 775), TextScript.ARABIC, 0.95f),
                OcrBlock("Sign in", NormalizedBox(120, 710, 880, 770), TextScript.LATIN, 0.7f)
            ),
            palette = listOf(
                PaletteColor("#000000", ColorRole.BACKGROUND, 75f, "أسود", "Black"),
                PaletteColor("#3B82F6", ColorRole.PRIMARY, 10f, "فاتح أزرق", "Light Blue")
            ),
            confidence = 0.9f,
            source = AnalysisSource.CLOUD,
            sourceLabel = "Gemini"
        )

        val merged = UiAnalysisMerger.merge(local, cloud)
        assertEquals(AnalysisSource.MERGED, merged.source)
        assertEquals("تسجيل دخول", merged.screenType)
        // Matched button + unmatched local divider
        assertEquals(2, merged.elements.size)
        val button = merged.elements.first { it.type == UiElementType.FILLED_BUTTON }
        assertEquals("تسجيل الدخول", button.text)
        assertTrue(merged.elements.any { it.type == UiElementType.DIVIDER })
        // Local measured BACKGROUND wins; missing PRIMARY from cloud is added
        assertEquals("#111827", merged.palette.first { it.role == ColorRole.BACKGROUND }.hex)
        assertEquals("#3B82F6", merged.palette.first { it.role == ColorRole.PRIMARY }.hex)
        // Duplicate Latin "Sign in" OCR block is deduplicated
        assertEquals(2, merged.ocrBlocks.size)
    }

    @Test
    fun serializerRoundTripsElementsOcrPaletteAndGeometry() {
        val els = listOf(
            UiElement("e1", UiElementType.TOP_APP_BAR, NormalizedBox(0, 0, 1000, 80), text = "الرئيسية", icon = "menu", state = ElementState.NONE, confidence = 0.85f)
        )
        val ocr = listOf(OcrBlock("الرئيسية", NormalizedBox(300, 20, 700, 60), TextScript.ARABIC, 0.92f, "e1"))
        val pal = listOf(PaletteColor("#FFFFFF", ColorRole.BACKGROUND, 78.5f, "أبيض", "White"))
        val geo = UiGeometry(hasStatusBar = true, hasBottomNav = true, cornerRadiusCategory = "large", bodyTextSp = 14, headingTextSp = 22)

        assertEquals(els, UiAnalysisSerializer.decodeElements(UiAnalysisSerializer.encodeElements(els)))
        assertEquals(ocr, UiAnalysisSerializer.decodeOcr(UiAnalysisSerializer.encodeOcr(ocr)))
        assertEquals(pal, UiAnalysisSerializer.decodePalette(UiAnalysisSerializer.encodePalette(pal)))
        assertEquals(geo, UiAnalysisSerializer.decodeGeometry(UiAnalysisSerializer.encodeGeometry(geo)))
    }

    @Test
    fun codeSkeletonAndPromptBuilderInjectStructuredTechnicalUiSpecWithoutBreakingQualityScore() {
        val ui = UiAnalysisResult(
            screenType = "لوحة تحكم",
            direction = LayoutDirection.RTL,
            isDark = true,
            elements = listOf(
                UiElement("1", UiElementType.TOP_APP_BAR, NormalizedBox(0, 0, 1000, 80), text = "لوحة التحكم", confidence = 0.9f),
                UiElement("2", UiElementType.FILLED_BUTTON, NormalizedBox(600, 820, 940, 900), text = "إضافة مهمة", confidence = 0.88f)
            ),
            ocrBlocks = listOf(OcrBlock("لوحة التحكم", NormalizedBox(300, 20, 700, 60), TextScript.ARABIC, 0.95f)),
            palette = listOf(
                PaletteColor("#0F172A", ColorRole.BACKGROUND, 75f, "داكن أزرق", "Dark Blue"),
                PaletteColor("#38BDF8", ColorRole.PRIMARY, 8f, "فاتح سماوي", "Light Cyan")
            ),
            geometry = UiGeometry(hasStatusBar = true, hasBottomNav = false, bodyTextSp = 14, headingTextSp = 22),
            confidence = 0.89f,
            source = AnalysisSource.MERGED,
            sourceLabel = "محلي + Gemini"
        )

        val skeleton = UiCodeSkeleton.generate(ui)
        assertTrue(skeleton.contains("TopAppBar"))
        assertTrue(skeleton.contains("Button(onClick"))
        assertTrue(skeleton.contains("إضافة مهمة"))
        assertTrue(skeleton.contains("Color(0xFF0F172A)"))

        val flat = ui.toImageAnalysisResult()
        val ctx = flat.generationContext()
        assertTrue(ctx.contains("TopAppBar (Material3)"))
        assertTrue(ctx.contains("#0F172A"))
        // rawText is never leaked as raw provider dump
        val draft = IdeaAnalyzer.analyze("واجهة لوحة تحكم مهام\n$ctx", "بناء واجهة مستوحاة من صورة", "Compose")
        val promptAr = PromptBuilder.build(draft, "Jetpack Compose", PromptLanguage.AR, isImageInspired = true, uiSpec = ui)
        assertTrue(promptAr.contains("TopAppBar (Material3)"))
        assertTrue(promptAr.contains("#38BDF8"))
        val report = QualityChecker.check(promptAr, draft, true)
        assertTrue("Expected score >= 85, got ${report.score}", report.score >= 85)
    }

    @Test
    fun databaseV5MigrationStatementsArePurelyAdditive() {
        val stmts = ForgepromDatabase.IMAGE_ANALYSIS_V5_STATEMENTS
        assertEquals(7, stmts.size)
        assertTrue(stmts.all { it.startsWith("ALTER TABLE `image_analyses` ADD COLUMN ") })
        val destructive = Regex("\\b(DROP|DELETE|TRUNCATE)\\b", RegexOption.IGNORE_CASE)
        assertTrue(stmts.none { destructive.containsMatchIn(it) })
    }
}
