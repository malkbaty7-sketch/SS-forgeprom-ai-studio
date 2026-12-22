package com.forgeprom.studio.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.0 — لا إعادة إرسال صامتة لطلب قد يكون مدفوعًا. */
class SafeSwitchPolicyTest {

    private fun conn(tier: CostTier) = ProviderConnection(
        name = "اتصال", baseUrl = "https://api.example.com/v1",
        defaultModel = "m", costTier = tier
    )

    @Test fun paidAmbiguousFailureNeverAutoRetriesOrFailsOver() {
        for (tier in listOf(CostTier.PAID, CostTier.UNKNOWN)) {
            for (kind in listOf(
                ProviderFailureKind.TRANSIENT_NETWORK,
                ProviderFailureKind.SERVICE_UNAVAILABLE
            )) {
                assertFalse("$tier/$kind retry", SafeSwitchPolicy.mayRetrySameConnection(conn(tier), kind))
                assertFalse("$tier/$kind failover", SafeSwitchPolicy.mayFailoverAfter(conn(tier), kind))
            }
        }
    }

    @Test fun freeAmbiguousFailureMayRetryAndFailOver() {
        assertTrue(SafeSwitchPolicy.mayRetrySameConnection(
            conn(CostTier.FREE), ProviderFailureKind.TRANSIENT_NETWORK))
        assertTrue(SafeSwitchPolicy.mayFailoverAfter(
            conn(CostTier.FREE), ProviderFailureKind.SERVICE_UNAVAILABLE))
    }

    @Test fun definitiveRejectionMayFailOverEvenFromPaid() {
        // نفاد حصة/نموذج غير متاح: رفض قبل التوليد، لا فوترة توليد تضاعف.
        assertTrue(SafeSwitchPolicy.mayFailoverAfter(
            conn(CostTier.PAID), ProviderFailureKind.QUOTA_EXCEEDED))
        assertTrue(SafeSwitchPolicy.mayFailoverAfter(
            conn(CostTier.PAID), ProviderFailureKind.MODEL_UNAVAILABLE))
    }

    @Test fun authSafetyProtocolConsentNeverFailOver() {
        for (kind in listOf(
            ProviderFailureKind.AUTH_INVALID,
            ProviderFailureKind.SAFETY_BLOCKED,
            ProviderFailureKind.PROTOCOL_INCOMPATIBLE,
            ProviderFailureKind.CONSENT_REQUIRED,
            ProviderFailureKind.DISABLED_CONNECTION
        )) {
            assertFalse(kind.name, SafeSwitchPolicy.mayFailoverAfter(conn(CostTier.FREE), kind))
            assertFalse(kind.name, SafeSwitchPolicy.mayRetrySameConnection(conn(CostTier.FREE), kind))
        }
    }

    @Test fun receiptSummaryShowsAttemptsTokensAndPaidStop() {
        val receipt = RequestReceipt(
            attempts = listOf(
                ReceiptAttempt("مدفوع", "m1", CostTier.PAID, "فشل", 1200, 100),
                ReceiptAttempt("مجاني", "m2", CostTier.FREE, "نجاح", 800, 50)
            ),
            switched = true,
            stoppedForPaidSafety = true
        )
        val summary = receipt.summaryAr()
        assertTrue(summary.contains("2 محاولة"))
        assertTrue(summary.contains("مدفوع"))
        assertTrue(summary.contains("~150 رمز"))
        assertTrue(summary.contains("فوترة مزدوجة"))
        assertEquals(1, receipt.paidOrUnknownAttempts)
        assertEquals(2000L, receipt.totalDurationMs)
    }

    @Test fun tokenEstimateIsLocalAndBoundedBelow() {
        assertEquals(1L, RequestReceipt.estimateTokens(0, 0))
        assertEquals(25L, RequestReceipt.estimateTokens(40, 60))
    }

    @Test fun localEndpointDetection() {
        assertTrue(ProviderHttp.isLocalEndpoint("http://127.0.0.1:11434/v1"))
        assertTrue(ProviderHttp.isLocalEndpoint("http://localhost:11434/v1"))
        assertTrue(ProviderHttp.isLocalEndpoint("http://10.0.2.2:8080/v1"))
        assertFalse(ProviderHttp.isLocalEndpoint("https://api.openai.com/v1"))
        assertFalse(ProviderHttp.isLocalEndpoint("https://127.0.0.1.evil.example/v1"))
        assertFalse(ProviderHttp.isLocalEndpoint("not a url"))
    }
}
