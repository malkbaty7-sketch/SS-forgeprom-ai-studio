package com.forgeprom.studio.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.2 — سحابي (Retry-After) وعصبي (ميزانية) وصور (معرّفات ورموز). */
class DeepeningRound2AiTest {

    @Test fun retryAfterSecondsAndHttpDate() {
        assertEquals(30L, RetryAfter.parse("30"))
        assertEquals(30L, RetryAfter.parse(" 30 "))
        assertNull(RetryAfter.parse("0"))
        assertNull(RetryAfter.parse("-5"))
        assertNull(RetryAfter.parse("99999"))
        assertNull(RetryAfter.parse("soon"))
        assertNull(RetryAfter.parse(null))
        // Wed, 01 Jan 2025 00:01:00 GMT = 1735689660000
        assertEquals(60L, RetryAfter.parse(
            "Wed, 01 Jan 2025 00:01:00 GMT", nowMillis = 1735689600000L))
        assertNull(RetryAfter.parse(
            "Wed, 01 Jan 2025 00:01:00 GMT", nowMillis = 1735689700000L))
        assertTrue(RetryAfter.noticeAr(30).contains("30"))
        assertEquals("", RetryAfter.noticeAr(null))
    }

    @Test fun neuralBudgetTrimsContextNotInstruction() {
        val instruction = "طلب المستخدم الحالي المهم"
        val longContext = "سياق مشروع طويل جدًا ".repeat(400)
        val fit = NeuralPromptBudget.fit(listOf(instruction, longContext), budgetTokens = 200)
        assertTrue(fit.trimmed)
        assertTrue(fit.text.startsWith(instruction))
        assertTrue(fit.text.contains("قُصّ"))
        val small = NeuralPromptBudget.fit(listOf("قصير"), budgetTokens = 200)
        assertFalse(small.trimmed)
        assertEquals("قصير", small.text)
    }

    @Test fun manualElementIdsNeverCollideAfterDelete() {
        var analysis = UiAnalysisResult(elements = listOf(
            UiElement(id = "manual-1", type = UiElementType.BUTTON),
            UiElement(id = "manual-3", type = UiElementType.BUTTON)
        ))
        analysis = UiAnalysisEditor.addElement(analysis)
        val ids = analysis.elements.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue("manual-4" in ids)
    }

    @Test fun designTokensSkipInvalidAndDuplicateColors() {
        val analysis = UiAnalysisResult(palette = listOf(
            PaletteColor("#112233", ColorRole.BACKGROUND),
            PaletteColor("#445566", ColorRole.BACKGROUND),
            PaletteColor("\", \"injected\": \"x", ColorRole.PRIMARY),
            PaletteColor("#FFAA00", ColorRole.ACCENT)
        ))
        val json = UiAnalysisEditor.designTokensJson(analysis)
        assertTrue(json.contains("#112233"))
        assertFalse(json.contains("#445566"))
        assertFalse(json.contains("injected"))
        assertTrue(json.contains("#FFAA00"))
    }
}
