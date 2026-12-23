package com.forgeprom.studio.core.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * v2.0 — مصفوفة محاكاة مزوّدين محلية (MockWebServer على 127.0.0.1):
 * بث وأخطاء ومهلات وحدود ردود لكل بروتوكول، بلا مفاتيح حقيقية وبلا شبكة
 * خارجية. هذا لا يثبت توافق مزوّد حي؛ يثبت سلوك العميل أمام ردود معروفة.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProviderMockServerTest {

    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer(); server.start() }
    @After fun tearDown() { server.shutdown() }

    private fun connection(protocol: ProviderProtocol) = ProviderConnection(
        id = "mock-${protocol.name}",
        name = "محاكاة ${protocol.name}",
        protocol = protocol,
        baseUrl = server.url("/v1").toString().trimEnd('/'),
        defaultModel = "mock-model",
        costTier = CostTier.FREE
    )

    private fun connector(consent: Boolean = true, readSeconds: Long = 10) = ProviderConnector(
        cloudConsent = { consent },
        client = ProviderHttp.client(connectSeconds = 5, readSeconds = readSeconds, callSeconds = 15)
    )

    private val request = GenerationRequest(
        instruction = "اكتب جملة",
        goal = "اختبار",
        tech = "",
        assistantSystemInstruction = "أنت مساعد"
    )

    private fun json(body: String, code: Int = 200) = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun sse(body: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "text/event-stream")
        .setBody(body)

    // ---- توليد غير متدفق لكل بروتوكول ----

    @Test fun openAiGenerateParsesTextAndSendsKeyHeader(): Unit = runBlocking {
        server.enqueue(json("""{"choices":[{"message":{"content":"مرحبا"}}]}"""))
        val text = connector().generate(connection(ProviderProtocol.OPENAI_COMPAT), "k-test", "mock-model", request)
        assertEquals("مرحبا", text)
        val recorded = server.takeRequest()
        assertEquals("Bearer k-test", recorded.getHeader("Authorization"))
        assertTrue(recorded.path!!.endsWith("/chat/completions"))
    }

    @Test fun geminiGenerateParsesText(): Unit = runBlocking {
        server.enqueue(json("""{"candidates":[{"content":{"parts":[{"text":"أهلا"}]}}]}"""))
        val text = connector().generate(connection(ProviderProtocol.GEMINI), "k-test", "mock-model", request)
        assertEquals("أهلا", text)
        assertEquals("k-test", server.takeRequest().getHeader("x-goog-api-key"))
    }

    @Test fun anthropicGenerateParsesText(): Unit = runBlocking {
        server.enqueue(json("""{"content":[{"type":"text","text":"سلام"}]}"""))
        val text = connector().generate(connection(ProviderProtocol.ANTHROPIC), "k-test", "mock-model", request)
        assertEquals("سلام", text)
        assertEquals("k-test", server.takeRequest().getHeader("x-api-key"))
    }

    // ---- بث لكل بروتوكول ----

    @Test fun openAiStreamEmitsDeltasThenCompleted(): Unit = runBlocking {
        server.enqueue(sse(
            "data: {\"choices\":[{\"delta\":{\"content\":\"مر\"}}]}\n\n" +
                "data: {\"choices\":[{\"delta\":{\"content\":\"حبا\"}}]}\n\n" +
                "data: [DONE]\n\n"
        ))
        val events = connector().stream(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request).toList()
        assertEquals("مرحبا", (events.last() as GenerationEvent.Completed).text)
        assertEquals(2, events.count { it is GenerationEvent.TextDelta })
    }

    @Test fun geminiStreamEmitsDeltasThenCompleted(): Unit = runBlocking {
        server.enqueue(sse(
            "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"أه\"}]}}]}\n\n" +
                "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"لا\"}]}}]}\n\n"
        ))
        val events = connector().stream(connection(ProviderProtocol.GEMINI), "k", "mock-model", request).toList()
        assertEquals("أهلا", (events.last() as GenerationEvent.Completed).text)
    }

    @Test fun anthropicStreamEmitsDeltasThenCompleted(): Unit = runBlocking {
        server.enqueue(sse(
            "data: {\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"سلا\"}}\n\n" +
                "data: {\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"م\"}}\n\n"
        ))
        val events = connector().stream(connection(ProviderProtocol.ANTHROPIC), "k", "mock-model", request).toList()
        assertEquals("سلام", (events.last() as GenerationEvent.Completed).text)
    }

    // ---- أخطاء مصنّفة عربيًا بلا تسريب جسم المزوّد ----

    @Test fun httpErrorsAreClassifiedForEveryProtocol(): Unit = runBlocking {
        val cases = listOf(
            401 to ProviderFailureKind.AUTH_INVALID,
            429 to ProviderFailureKind.QUOTA_EXCEEDED,
            404 to ProviderFailureKind.MODEL_UNAVAILABLE,
            500 to ProviderFailureKind.SERVICE_UNAVAILABLE
        )
        for (protocol in ProviderProtocol.entries) {
            for ((code, kind) in cases) {
                server.enqueue(json("""{"error":"secret-detail-$code"}""", code))
                val error = assertThrows(ProviderCallException::class.java) {
                    runBlocking {
                        connector().generate(connection(protocol), "k", "mock-model", request)
                    }
                }
                assertEquals("$protocol/$code", kind, error.kind)
                assertFalse(error.message!!.contains("secret-detail"))
            }
        }
    }

    @Test fun redirectIsNeverFollowedWithKey(): Unit = runBlocking {
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", server.url("/elsewhere").toString()))
        val error = assertThrows(ProviderCallException::class.java) {
            runBlocking {
                connector().generate(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request)
            }
        }
        assertEquals(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, error.kind)
        assertEquals(1, server.requestCount)
    }

    @Test fun malformedJsonIsProtocolErrorNotCrash(): Unit = runBlocking {
        server.enqueue(json("not-json"))
        val error = assertThrows(ProviderCallException::class.java) {
            runBlocking {
                connector().generate(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request)
            }
        }
        assertEquals(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, error.kind)
    }

    @Test fun oversizedBodyIsRejectedByBound(): Unit = runBlocking {
        server.enqueue(json("x".repeat(2 * 1024 * 1024 + 1024)))
        assertThrows(Exception::class.java) {
            runBlocking {
                connector().generate(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request)
            }
        }
    }

    @Test fun slowProviderTimesOutAsTransient(): Unit = runBlocking {
        server.enqueue(
            json("""{"choices":[{"message":{"content":"بطيء"}}]}""")
                .setBodyDelay(3, TimeUnit.SECONDS)
        )
        val error = assertThrows(Exception::class.java) {
            runBlocking {
                connector(readSeconds = 1)
                    .generate(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request)
            }
        }
        assertEquals(
            ProviderFailureKind.TRANSIENT_NETWORK,
            ProviderErrorClassifier.classifyThrowable(error)
        )
    }

    @Test fun emptyStreamIsProtocolError(): Unit = runBlocking {
        server.enqueue(sse("data: [DONE]\n\n"))
        assertThrows(ProviderCallException::class.java) {
            runBlocking {
                connector().stream(connection(ProviderProtocol.OPENAI_COMPAT), "k", "mock-model", request).toList()
            }
        }
    }

    // ---- الموافقة: سحابي محجوب، محلي يعمل ----

    @Test fun cloudEndpointBlockedWithoutConsentInsideConnector(): Unit = runBlocking {
        val cloud = connection(ProviderProtocol.OPENAI_COMPAT)
            .copy(baseUrl = "https://api.example.com/v1")
        val error = assertThrows(ProviderCallException::class.java) {
            runBlocking { connector(consent = false).generate(cloud, "k", "mock-model", request) }
        }
        assertEquals(ProviderFailureKind.CONSENT_REQUIRED, error.kind)
        assertEquals(0, server.requestCount)
    }

    @Test fun localEndpointWorksWithoutCloudConsent(): Unit = runBlocking {
        server.enqueue(json("""{"choices":[{"message":{"content":"محلي"}}]}"""))
        val text = connector(consent = false)
            .generate(connection(ProviderProtocol.OPENAI_COMPAT).copy(requiresKey = false), "", "mock-model", request)
        assertEquals("محلي", text)
    }

    @Test fun authCheckParsesModelList(): Unit = runBlocking {
        server.enqueue(json("""{"data":[{"id":"m1"},{"id":"m2"}]}"""))
        val result = connector().testAuthAndFetchModels(
            connection(ProviderProtocol.OPENAI_COMPAT), "k"
        )
        assertTrue(result.ok)
        assertEquals(listOf("m1", "m2"), result.models)
    }
}

// إعادة تشغيل CI بعد فشل عابر في حل تبعية mockwebserver.
