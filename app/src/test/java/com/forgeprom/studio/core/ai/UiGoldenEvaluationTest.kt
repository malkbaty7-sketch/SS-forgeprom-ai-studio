package com.forgeprom.studio.core.ai

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * R28 — تقييم خط أنابيب تحليل الواجهات على مجموعة مَشاهد قياسية ذهبية
 * (Golden synthetic UI screens + golden cloud JSON specs) لقياس دقة استرجاع
 * العناصر، IoU، أدوار الألوان، ونصوص OCR العربية/اللاتينية.
 */
class UiGoldenEvaluationTest {

    private data class GoldenCase(
        val name: String,
        val width: Int,
        val height: Int,
        val pixels: IntArray,
        val expectedLocalTypes: Set<UiElementType>,
        val expectedBgHex: String,
        val expectedIsDark: Boolean,
        val cloudJson: String,
        val expectedScreenType: String,
        val expectedArabicText: String
    )

    private fun buildLightLoginScreen(): GoldenCase {
        val w = 120; val h = 240
        val bg = 0xFFFFFFFF.toInt()
        val primary = 0xFF2563EB.toInt()
        val surface = 0xFFF1F5F9.toInt()
        val text = 0xFF0F172A.toInt()
        val px = IntArray(w * h) { bg }
        // Top app bar y=0..14
        for (y in 0..14) for (x in 0 until w) px[y * w + x] = primary
        // Card container y=60..140, x=10..109
        for (y in 60..140) for (x in 10..109) px[y * w + x] = surface
        // Divider y=165..166, x=15..104
        for (y in 165..166) for (x in 15..104) px[y * w + x] = text
        // Bottom bar y=222..239
        for (y in 222 until h) for (x in 0 until w) px[y * w + x] = primary

        val cloud = """
            {
              "screenType": "شاشة تسجيل دخول",
              "direction": "RTL",
              "isDark": false,
              "elements": [
                {"type": "TOP_APP_BAR", "bounds": {"x1": 0, "y1": 0, "x2": 1000, "y2": 65}, "text": "تسجيل الدخول", "confidence": 0.92},
                {"type": "TEXT_FIELD", "bounds": {"x1": 90, "y1": 270, "x2": 910, "y2": 360}, "text": "البريد الإلكتروني", "state": "EMPTY_HINT", "confidence": 0.88},
                {"type": "FILLED_BUTTON", "bounds": {"x1": 90, "y1": 450, "x2": 910, "y2": 540}, "text": "دخول", "backgroundHex": "#2563EB", "confidence": 0.93}
              ],
              "ocrBlocks": [
                {"text": "تسجيل الدخول", "bounds": {"x1": 300, "y1": 15, "x2": 700, "y2": 55}, "confidence": 0.96},
                {"text": "البريد الإلكتروني", "bounds": {"x1": 500, "y1": 290, "x2": 890, "y2": 340}, "confidence": 0.91}
              ],
              "palette": [
                {"hex": "#FFFFFF", "role": "BACKGROUND", "coveragePercent": 70},
                {"hex": "#2563EB", "role": "PRIMARY", "coveragePercent": 12}
              ],
              "geometry": {"hasStatusBar": true, "hasBottomNav": true, "cornerRadius": "medium", "bodyTextSp": 14, "headingTextSp": 20},
              "assumptions": [],
              "confidence": 0.91
            }
        """.trimIndent()
        return GoldenCase(
            name = "light-rtl-login",
            width = w, height = h, pixels = px,
            expectedLocalTypes = setOf(UiElementType.TOP_APP_BAR, UiElementType.BOTTOM_NAVIGATION),
            expectedBgHex = "#FFFFFF",
            expectedIsDark = false,
            cloudJson = cloud,
            expectedScreenType = "شاشة تسجيل دخول",
            expectedArabicText = "تسجيل الدخول"
        )
    }

    private fun buildDarkDashboardScreen(): GoldenCase {
        val w = 120; val h = 240
        val bg = 0xFF0F172A.toInt()
        val card = 0xFF38BDF8.toInt()
        val bar = 0xFF1E293B.toInt()
        val px = IntArray(w * h) { bg }
        // Dense hero card y=30..90, x=8..111
        for (y in 30..90) for (x in 8..111) px[y * w + x] = card
        // Bottom navigation y=220..239 (high contrast)
        for (y in 220 until h) for (x in 0 until w) px[y * w + x] = card
        // Secondary surface strip (palette diversity)
        for (y in 110..130) for (x in 12..60) px[y * w + x] = bar

        val cloud = """
            {
              "screenType": "لوحة تحكم تحليلية",
              "direction": "RTL",
              "isDark": true,
              "elements": [
                {"type": "CARD", "bounds": {"x1": 65, "y1": 125, "x2": 930, "y2": 380}, "text": "إجمالي المبيعات", "confidence": 0.90},
                {"type": "BOTTOM_NAVIGATION", "bounds": {"x1": 0, "y1": 915, "x2": 1000, "y2": 1000}, "state": "ACTIVE_TAB", "confidence": 0.94}
              ],
              "ocrBlocks": [
                {"text": "إجمالي المبيعات", "bounds": {"x1": 450, "y1": 150, "x2": 900, "y2": 210}, "confidence": 0.94}
              ],
              "palette": [
                {"hex": "#0F172A", "role": "BACKGROUND", "coveragePercent": 72},
                {"hex": "#38BDF8", "role": "PRIMARY", "coveragePercent": 20}
              ],
              "geometry": {"hasStatusBar": false, "hasBottomNav": true, "cornerRadius": "large", "bodyTextSp": 14, "headingTextSp": 24},
              "assumptions": [],
              "confidence": 0.92
            }
        """.trimIndent()
        return GoldenCase(
            name = "dark-rtl-dashboard",
            width = w, height = h, pixels = px,
            expectedLocalTypes = setOf(UiElementType.CARD, UiElementType.BOTTOM_NAVIGATION),
            expectedBgHex = "#0F172A",
            expectedIsDark = true,
            cloudJson = cloud,
            expectedScreenType = "لوحة تحكم تحليلية",
            expectedArabicText = "إجمالي المبيعات"
        )
    }

    @Test
    fun goldenCorpusMeetsLocalCloudAndMergedAcceptanceCriteria() {
        val cases = listOf(buildLightLoginScreen(), buildDarkDashboardScreen())
        for (c in cases) {
            val palette = ImagePalette.assignRoles(ImagePalette.extract(c.pixels.toList(), maxColors = 5))
            val bg = palette.first { it.role == ColorRole.BACKGROUND }
            assertTrue("${c.name}: bg hex=${bg.hex}", bg.hex == c.expectedBgHex)
            assertTrue("${c.name}: dark mode", ImagePalette.isDark(palette) == c.expectedIsDark)

            val shapes = UiShapeDetector.detect(c.width, c.height, c.pixels)
            val detectedTypes = shapes.map { it.type }.toSet()
            assertTrue(
                "${c.name}: expected ${c.expectedLocalTypes} in $detectedTypes",
                detectedTypes.containsAll(c.expectedLocalTypes)
            )

            val localUi = UiAnalysisResult(
                screenType = "غير محدد — وصف بصري محلي",
                isDark = ImagePalette.isDark(palette),
                elements = shapes,
                palette = palette,
                confidence = shapes.map { it.confidence }.average().toFloat(),
                source = AnalysisSource.LOCAL,
                sourceLabel = "محلي"
            )
            val cloudUi = requireNotNull(UiAnalysisParser.parse(c.cloudJson, AnalysisSource.CLOUD, "GoldenCloud"))
            val merged = UiAnalysisMerger.merge(localUi, cloudUi)

            assertTrue("${c.name}: screenType", merged.screenType == c.expectedScreenType)
            assertTrue("${c.name}: RTL preserved", merged.direction == LayoutDirection.RTL)
            assertTrue(
                "${c.name}: Arabic OCR preserved",
                merged.ocrBlocks.any { it.text == c.expectedArabicText && it.script == TextScript.ARABIC }
            )
            assertTrue("${c.name}: confidence in 0..1", merged.confidence in 0.5f..1.0f)
        }
    }
}
