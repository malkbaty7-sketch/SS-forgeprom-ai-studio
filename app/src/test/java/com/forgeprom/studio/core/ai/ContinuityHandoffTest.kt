package com.forgeprom.studio.core.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class ContinuityHandoffTest {

    @Test
    fun buildsHandoffPacketWithDecisionsPartialDraftAndBudgetCap() {
        val snapshot = ContinuitySnapshot(
            conversationId = 7L,
            goal = "تطوير مركز المزوّدين",
            constraints = listOf("لا تخزّن المفاتيح في النسخ الاحتياطي"),
            decisions = listOf("استخدام EncryptedSharedPreferences"),
            summary = "تم الانتهاء من المرحلة الأولى",
            completedItems = listOf("نموذج الاتصال"),
            remainingItems = listOf("شاشة الواجهة"),
            partialDraft = "الخطوة التالية هي إنشاء شاشة"
        )

        val packet = ContinuityPacketBuilder.buildHandoffPrompt(
            snapshot = snapshot,
            currentRequest = "أكمل التنفيذ",
            recentTurns = listOf(ConversationTurn("user", "ابدأ بالمرحلة الثانية")),
            maxChars = 2_000
        )

        assertTrue(packet.length <= 2_000)
        assertTrue(packet.contains("تطوير مركز المزوّدين"))
        assertTrue(packet.contains("EncryptedSharedPreferences"))
        assertTrue(packet.contains("الخطوة التالية هي إنشاء شاشة"))
        assertTrue(packet.contains("أكمل التنفيذ"))
    }

    @Test
    fun updatesSnapshotFromTurnAndExtractsDecisions() {
        val updated = ContinuityPacketBuilder.updateFromTurn(
            existing = null,
            conversationId = 3L,
            userMessage = "نريد بناء ميزة التبديل\nقررنا استخدام وضع المجاني فقط افتراضياً",
            assistantReply = "تم اعتماد وضع المجاني فقط",
            modelLabel = "OpenRouter · deepseek"
        )

        assertTrue(updated.goal.contains("نريد بناء ميزة التبديل"))
        assertTrue(updated.decisions.any { it.contains("قررنا استخدام وضع المجاني فقط") })
        assertTrue(updated.partialDraft.isEmpty())
    }
}
