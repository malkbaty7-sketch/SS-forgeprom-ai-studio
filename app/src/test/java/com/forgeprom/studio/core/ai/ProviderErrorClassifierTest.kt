package com.forgeprom.studio.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class ProviderErrorClassifierTest {

    @Test
    fun authErrorsAreNotFailoverEligible() {
        val kind401 = ProviderErrorClassifier.classifyHttp(401, "invalid_api_key")
        val kind403 = ProviderErrorClassifier.classifyHttp(403, "forbidden")
        assertEquals(ProviderFailureKind.AUTH_INVALID, kind401)
        assertEquals(ProviderFailureKind.AUTH_INVALID, kind403)
        assertFalse(kind401.failoverEligible)
        assertFalse(kind403.failoverEligible)
    }

    @Test
    fun quotaAndModelAndServerErrorsAreFailoverEligible() {
        assertTrue(ProviderErrorClassifier.classifyHttp(429, "rate_limit").failoverEligible)
        assertTrue(ProviderErrorClassifier.classifyHttp(402, "insufficient_quota").failoverEligible)
        assertTrue(ProviderErrorClassifier.classifyHttp(404, "model_not_found").failoverEligible)
        assertTrue(ProviderErrorClassifier.classifyHttp(503, "service unavailable").failoverEligible)
    }

    @Test
    fun safetyRefusalIsNotFailoverEligible() {
        val kind = ProviderErrorClassifier.classifyHttp(400, "blocked by safety content_policy")
        assertEquals(ProviderFailureKind.SAFETY_BLOCKED, kind)
        assertFalse(kind.failoverEligible)
    }

    @Test
    fun redirectsAreClassifiedAsProtocolIncompatible() {
        val kind = ProviderErrorClassifier.classifyHttp(302, "")
        assertEquals(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, kind)
        assertFalse(kind.failoverEligible)
    }

    @Test
    fun timeoutsAreTransientAndRetryable() {
        val kind = ProviderErrorClassifier.classifyThrowable(SocketTimeoutException("timeout"))
        assertEquals(ProviderFailureKind.TRANSIENT_NETWORK, kind)
        assertTrue(kind.failoverEligible)
        assertTrue(ProviderErrorClassifier.isTransientRetryable(kind))
    }
}
