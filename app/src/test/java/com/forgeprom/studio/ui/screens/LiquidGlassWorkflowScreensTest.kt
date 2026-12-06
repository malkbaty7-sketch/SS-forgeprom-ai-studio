package com.forgeprom.studio.ui.screens

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.settings.ThemeMode
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-w480dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidGlassWorkflowScreensTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun imageEmptyStateDispatchesPickAndBackActions() {
        var pickClicks = 0
        var backClicks = 0
        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false, blurEnabled = false) {
                ImageScreen(
                    uiState = ImageAnalysisUiState(),
                    onPickImage = { pickClicks++ },
                    onAnalyzeImage = {},
                    onGeneratePromptFromAnalysis = {},
                    onBack = { backClicks++ }
                )
            }
        }

        compose.onNodeWithText("لا توجد لقطة شاشة بعد").assertIsDisplayed()
        compose.onNodeWithText("اختيار لقطة شاشة").performClick()
        compose.onNodeWithContentDescription("رجوع").performClick()

        assertEquals(1, pickClicks)
        assertEquals(1, backClicks)
    }

    @Test
    fun imageResultsFilterByModeAndDispatchAnalysisActions() {
        var analyzeClicks = 0
        var generateClicks = 0
        val state = ImageAnalysisUiState(
            selectedImageUri = Uri.parse("content://forgeprom/test-image"),
            extractedColorsHex = listOf("#140D2C", "#E9F07E"),
            detectedComponents = listOf("Bento Grid", "Floating Dock"),
            extractedTextSummary = "نص مقروء من الواجهة"
        )
        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false, blurEnabled = false) {
                ImageScreen(
                    uiState = state,
                    onPickImage = {},
                    onAnalyzeImage = { analyzeClicks++ },
                    onGeneratePromptFromAnalysis = { generateClicks++ },
                    onBack = {}
                )
            }
        }

        compose.onNodeWithText("بدء التحليل الدقيق").performClick()
        compose.onNodeWithText("لوحة الألوان المستخرجة").assertIsDisplayed()
        compose.onNodeWithText("العناصر البصرية المكتشفة").assertIsDisplayed()

        compose.onNodeWithText("الألوان").performClick()
        compose.onNodeWithText("لوحة الألوان المستخرجة").assertIsDisplayed()

        compose.onNodeWithText("توليد الموجه وهيكلة الكود").performClick()
        assertEquals(1, analyzeClicks)
        assertEquals(1, generateClicks)
    }

    @Test
    fun resultTabsCopySaveRegenerateAndBackDispatchCallbacks() {
        var copied: String? = null
        var saveClicks = 0
        var regenerateClicks = 0
        var backClicks = 0
        val state = ResultUiState(
            title = "موتج اختبار",
            generatedPrompt = "موجّه عربي كامل للاختبار",
            composeCodeSnippet = "@Composable fun TestScreen() {}",
            qualityScore = 91,
            qualityNotes = listOf("مكتمل: الهدف")
        )
        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false, blurEnabled = false) {
                ResultScreen(
                    uiState = state,
                    onCopyContent = { copied = it },
                    onSaveToProject = { saveClicks++ },
                    onRegenerate = { regenerateClicks++ },
                    onBack = { backClicks++ }
                )
            }
        }

        compose.onNodeWithText("نتيجة التوليد").assertIsDisplayed()
        compose.onNodeWithText("موجّه عربي كامل للاختبار").assertIsDisplayed()
        compose.onNodeWithContentDescription("نسخ").performClick()
        assertEquals("موجّه عربي كامل للاختبار", copied)

        compose.onNodeWithText("فحص الجودة").performClick()
        compose.onNodeWithText("جودة الموجه ممتازة").assertIsDisplayed()
        compose.onNodeWithText("مكتمل: الهدف").assertIsDisplayed()

        compose.onNodeWithText("كود Compose").performClick()
        compose.onNodeWithText("@Composable fun TestScreen() {}").assertIsDisplayed()

        compose.onNodeWithText("حفظ في المشاريع").performClick()
        compose.onNodeWithContentDescription("إعادة التوليد").performClick()
        compose.onNodeWithContentDescription("رجوع").performClick()

        assertEquals(1, saveClicks)
        assertEquals(1, regenerateClicks)
        assertEquals(1, backClicks)
    }
}
