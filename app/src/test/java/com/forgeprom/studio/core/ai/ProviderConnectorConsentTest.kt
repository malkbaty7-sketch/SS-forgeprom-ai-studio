package com.forgeprom.studio.core.ai

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ProviderConnectorConsentTest {

    private val connection = ProviderConnection(
        name = "اختبار",
        baseUrl = "https://example.com/v1",
        defaultModel = "model"
    )

    @Test
    fun connectionTestIsBlockedWithoutCloudConsent() = runBlocking {
        // الافتراضي مغلق: لا شبكة ولا إرسال مفتاح دون موافقة صريحة (SEC-01)
        val result = ProviderConnector().testAuthAndFetchModels(connection, "test-key")
        assertFalse(result.ok)
        assertEquals(ConnectionHealth.UNTESTED, result.health)
        assertTrue(result.messageAr.contains("موافقة السحابة"))
    }

    @Test
    fun smallGenerationTestIsBlockedWithoutCloudConsent() = runBlocking {
        val connector = ProviderConnector(cloudConsent = { false })
        val result = connector.testSmallGeneration(connection, "test-key", "model")
        assertFalse(result.ok)
        assertEquals(ConnectionHealth.UNTESTED, result.health)
    }

    @Test
    fun boundedBodyReaderRejectsOversizedResponses() {
        val body = "x".repeat(2048).toResponseBody("application/json".toMediaType())
        assertThrows(IOException::class.java) { body.readBoundedString(maxBytes = 1024) }
    }

    @Test
    fun boundedBodyReaderReadsNormalResponses() {
        val body = "{\"ok\":true}".toResponseBody("application/json; charset=utf-8".toMediaType())
        assertEquals("{\"ok\":true}", body.readBoundedString())
    }
}
