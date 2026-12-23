package com.forgeprom.studio.core.ai

import com.forgeprom.studio.domain.EndpointPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** Result of a lightweight authentication + model-list check (no generation credit consumed). */
data class AuthCheckResult(
    val ok: Boolean,
    val health: ConnectionHealth,
    val messageAr: String,
    val models: List<String> = emptyList()
)

/** Abstraction for executing a single connection request (enables deterministic testing). */
interface ProviderExecutionTransport {
    suspend fun generate(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        request: GenerationRequest
    ): String

    fun stream(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        request: GenerationRequest
    ): Flow<GenerationEvent> = flow {
        emit(GenerationEvent.Completed(generate(connection, apiKey, model, request)))
    }
}

/**
 * Multi-protocol connector supporting OpenAI-compatible, Gemini, and Anthropic APIs.
 * Security invariants:
 * - Validates baseUrl via EndpointPolicy before sending any key.
 * - Disables HTTP redirects so keys are never forwarded to unapproved hosts.
 * - Never logs API keys.
 */
class ProviderConnector(
    // بوابة موافقة السحابة لاختبارات الاتصال/التوليد القصير (SEC-01).
    // الافتراضي مغلق: أي إنشاء دون ربط صريح بالإعدادات لا يرسل شيئاً.
    private val cloudConsent: suspend () -> Boolean = { false },
    private val client: OkHttpClient = ProviderHttp.client()
) : ProviderExecutionTransport {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    /**
     * Lightweight authentication + model discovery check.
     * Does NOT invoke text generation and does NOT consume generation credits.
     */
    suspend fun testAuthAndFetchModels(
        connection: ProviderConnection,
        apiKey: String
    ): AuthCheckResult = withContext(Dispatchers.IO) {
        // عنوان محلي على الجهاز لا يحتاج موافقة سحابة؛ غيره محجوب دونها.
        if (!ProviderHttp.isLocalEndpoint(connection.baseUrl) && !cloudConsent()) {
            return@withContext consentBlockedResult()
        }
        val urlErr = EndpointPolicy.validateBaseUrl(connection.baseUrl)
        if (urlErr != null) {
            return@withContext AuthCheckResult(false, ConnectionHealth.PROTOCOL_ERROR, urlErr)
        }
        if (connection.requiresKey && apiKey.isBlank()) {
            return@withContext AuthCheckResult(false, ConnectionHealth.AUTH_ERROR, "أدخل مفتاح API أولاً.")
        }
        val base = connection.baseUrl.trim().trimEnd('/')
        val request = when (connection.protocol) {
            ProviderProtocol.OPENAI_COMPAT -> Request.Builder()
                .url("$base/models")
                .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                .get()
                .build()
            ProviderProtocol.GEMINI -> Request.Builder()
                .url("$base/v1beta/models")
                .header("x-goog-api-key", apiKey)
                .get()
                .build()
            ProviderProtocol.ANTHROPIC -> Request.Builder()
                .url("$base/v1/models")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .get()
                .build()
        }

        runCatching {
            client.newCall(request).execute().use { resp ->
                val body = resp.body.readBoundedString()
                if (!resp.isSuccessful) {
                    val kind = ProviderErrorClassifier.classifyHttp(resp.code, body.take(400))
                    return@use AuthCheckResult(
                        ok = false,
                        health = kind.health,
                        messageAr = "${kind.defaultMessageAr} (HTTP ${resp.code})"
                    )
                }
                val models = parseModelIds(connection.protocol, body)
                AuthCheckResult(
                    ok = true,
                    health = ConnectionHealth.HEALTHY,
                    messageAr = if (models.isNotEmpty()) {
                        "الاتصال سليم — تم العثور على ${models.size} نموذج."
                    } else {
                        "الاتصال سليم — يمكنك إدخال معرّف النموذج يدوياً."
                    },
                    models = models
                )
            }
        }.getOrElse { err ->
            val kind = ProviderErrorClassifier.classifyThrowable(err)
            AuthCheckResult(false, kind.health, kind.defaultMessageAr)
        }
    }

    /**
     * Explicit opt-in tiny generation test (max_tokens = 8).
     * Clearly separated from auth check because it may consume provider quota/credits.
     */
    suspend fun testSmallGeneration(
        connection: ProviderConnection,
        apiKey: String,
        model: String
    ): AuthCheckResult = withContext(Dispatchers.IO) {
        if (!ProviderHttp.isLocalEndpoint(connection.baseUrl) && !cloudConsent()) {
            return@withContext consentBlockedResult()
        }
        runCatching {
            val reply = generate(
                connection = connection.copy(enabled = true),
                apiKey = apiKey,
                model = model.ifBlank { connection.defaultModel },
                request = GenerationRequest(
                    instruction = "Reply with OK.",
                    goal = "connection test",
                    tech = "",
                    assistantSystemInstruction = "Respond with OK only."
                )
            )
            AuthCheckResult(
                ok = true,
                health = ConnectionHealth.HEALTHY,
                messageAr = "نجح اختبار التوليد القصير: ${reply.take(40)}"
            )
        }.getOrElse { err ->
            val kind = ProviderErrorClassifier.classifyThrowable(err)
            AuthCheckResult(false, kind.health, err.message ?: kind.defaultMessageAr)
        }
    }

    /**
     * Analyzes an image using a Vision-capable provider connection (OpenAI-compatible,
     * Gemini, or Anthropic) while enforcing EndpointPolicy and no-redirect security.
     */
    suspend fun analyzeImageWithConnection(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        bytes: ByteArray,
        mime: String,
        note: String
    ): Result<ImageAnalysisResult> = withContext(Dispatchers.IO) {
        runCatching {
            validateBeforeCall(connection, apiKey)
            val effectiveModel = model.ifBlank { connection.defaultModel }.trim()
            if (effectiveModel.isBlank()) {
                throw ProviderCallException(ProviderFailureKind.MODEL_UNAVAILABLE, message = "لم يُحدَّد معرّف نموذج الرؤية.")
            }
            // SEC-08 — الأصل لا يغادر الجهاز: إعادة ترميز من البكسلات
            // وتنقية EXIF، ونوع MIME من الناتج المنقّى لا من الأصل.
            val sanitized = CloudImageSanitizer.sanitize(bytes)
            val b64 = android.util.Base64.encodeToString(sanitized.bytes, android.util.Base64.NO_WRAP)
            // R24 — نفس البرومبت المنظم والمحلل المشترك لكل المزودين (بدل التحليل السطري السابق)
            val promptText = UiAnalysisParser.PROMPT +
                if (note.isNotBlank()) "\nملاحظة المستخدم: " + note.trim() else ""
            val base = connection.baseUrl.trim().trimEnd('/')
            val httpReq = when (connection.protocol) {
                ProviderProtocol.OPENAI_COMPAT -> {
                    val contentArr = JSONArray()
                        .put(JSONObject().put("type", "text").put("text", promptText))
                        .put(
                            JSONObject()
                                .put("type", "image_url")
                                .put("image_url", JSONObject().put("url", "data:${sanitized.mime};base64,$b64"))
                        )
                    val body = JSONObject()
                        .put("model", effectiveModel)
                        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                    Request.Builder()
                        .url("$base/chat/completions")
                        .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                        .post(body.toString().toRequestBody(jsonMedia))
                        .build()
                }
                ProviderProtocol.GEMINI -> {
                    val parts = JSONArray()
                        .put(JSONObject().put("text", promptText))
                        .put(
                            JSONObject().put(
                                "inlineData",
                                JSONObject().put("mimeType", sanitized.mime).put("data", b64)
                            )
                        )
                    val body = JSONObject()
                        .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                        .put("generationConfig", JSONObject()
                            .put("responseMimeType", "application/json")
                            .put("responseSchema", UiAnalysisParser.geminiSchema())
                            .put("temperature", 0.2))
                    val cleanModel = effectiveModel.removePrefix("models/")
                    Request.Builder()
                        .url("$base/v1beta/models/$cleanModel:generateContent")
                        .header("x-goog-api-key", apiKey)
                        .post(body.toString().toRequestBody(jsonMedia))
                        .build()
                }
                ProviderProtocol.ANTHROPIC -> {
                    val contentArr = JSONArray()
                        .put(
                            JSONObject()
                                .put("type", "image")
                                .put(
                                    "source",
                                    JSONObject()
                                        .put("type", "base64")
                                        .put("media_type", sanitized.mime)
                                        .put("data", b64)
                                )
                        )
                        .put(JSONObject().put("type", "text").put("text", promptText))
                    val body = JSONObject()
                        .put("model", effectiveModel)
                        .put("max_tokens", 1024)
                        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                    Request.Builder()
                        .url("$base/v1/messages")
                        .header("x-api-key", apiKey)
                        .header("anthropic-version", "2023-06-01")
                        .post(body.toString().toRequestBody(jsonMedia))
                        .build()
                }
            }
            client.newCall(httpReq).execute().use { resp ->
                val raw = resp.body.readBoundedString()
                if (!resp.isSuccessful) {
                    val kind = ProviderErrorClassifier.classifyHttp(resp.code, raw.take(400))
                    throw ProviderCallException(
                        kind, resp.code,
                        "${kind.defaultMessageAr} (HTTP ${resp.code})" +
                            RetryAfter.noticeAr(RetryAfter.parse(resp.header("Retry-After"))),
                        retryAfterSeconds = RetryAfter.parse(resp.header("Retry-After"))
                    )
                }
                val text = extractGeneratedText(connection.protocol, raw)
                UiAnalysisParser.parse(text, AnalysisSource.CLOUD, "${connection.name} ($effectiveModel)")
                    ?.toImageAnalysisResult()
                    ?: run {
                        // تراجع آمن عند مخطط غير مطابق: تحليل سطري بثقة متواضعة معلنة (لا 0.85 ثابتة)
                        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
                        ImageAnalysisResult(
                            screenType = lines.firstOrNull()?.take(80) ?: "تحليل بصري (${connection.name})",
                            components = lines.drop(1).take(6),
                            colors = emptyMap(),
                            layout = lines.drop(1).take(3).joinToString(" · "),
                            states = emptyList(),
                            assumptions = listOf(
                                "رد المزود لم يطابق المخطط المنظم؛ عُرض كتحليل سطري احتياطي.",
                                "تم التحليل عبر ${connection.name} ($effectiveModel)"
                            ),
                            confidence = 0.5f,
                            rawText = text
                        )
                    }
            }
        }
    }

    /** R24 — واجهة التحليل المنظم الكامل عبر اتصال مزود مضبوط. */
    suspend fun analyzeUiImageWithConnection(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        bytes: ByteArray,
        mime: String,
        note: String
    ): Result<UiAnalysisResult> =
        analyzeImageWithConnection(connection, apiKey, model, bytes, mime, note).map { result ->
            result.ui ?: result.toUiAnalysis(AnalysisSource.CLOUD, "${connection.name} (${model.ifBlank { connection.defaultModel }})")
        }

    override suspend fun generate(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        request: GenerationRequest
    ): String = withContext(Dispatchers.IO) {
        validateBeforeCall(connection, apiKey)
        val effectiveModel = model.ifBlank { connection.defaultModel }.trim()
        if (effectiveModel.isBlank()) {
            throw ProviderCallException(ProviderFailureKind.MODEL_UNAVAILABLE, message = "لم يُحدَّد معرّف النموذج.")
        }
        val httpReq = buildRequest(connection, apiKey, effectiveModel, request, stream = false)
        client.newCall(httpReq).execute().use { resp ->
            val body = resp.body.readBoundedString()
            if (!resp.isSuccessful) {
                val kind = ProviderErrorClassifier.classifyHttp(resp.code, body.take(500))
                throw ProviderCallException(
                        kind, resp.code,
                        "${kind.defaultMessageAr} (HTTP ${resp.code})" +
                            RetryAfter.noticeAr(RetryAfter.parse(resp.header("Retry-After"))),
                        retryAfterSeconds = RetryAfter.parse(resp.header("Retry-After"))
                    )
            }
            extractGeneratedText(connection.protocol, body)
        }
    }

    override fun stream(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        request: GenerationRequest
    ): Flow<GenerationEvent> = flow {
        validateBeforeCall(connection, apiKey)
        val effectiveModel = model.ifBlank { connection.defaultModel }.trim()
        if (effectiveModel.isBlank()) {
            throw ProviderCallException(ProviderFailureKind.MODEL_UNAVAILABLE, message = "لم يُحدَّد معرّف النموذج.")
        }
        val httpReq = buildRequest(connection, apiKey, effectiveModel, request, stream = true)
        client.newCall(httpReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body.readBoundedString()
                val kind = ProviderErrorClassifier.classifyHttp(resp.code, body.take(500))
                throw ProviderCallException(
                        kind, resp.code,
                        "${kind.defaultMessageAr} (HTTP ${resp.code})" +
                            RetryAfter.noticeAr(RetryAfter.parse(resp.header("Retry-After"))),
                        retryAfterSeconds = RetryAfter.parse(resp.header("Retry-After"))
                    )
            }
            val source = resp.body?.source()
                ?: throw ProviderCallException(ProviderFailureKind.PROTOCOL_INCOMPATIBLE)
            val full = StringBuilder()
            while (!source.exhausted()) {
                val line = source.readBoundedUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.substring(5).trim()
                if (payload == "[DONE]") break
                val delta = when (connection.protocol) {
                    ProviderProtocol.OPENAI_COMPAT -> StreamingProtocol.openAiText(payload)
                    ProviderProtocol.GEMINI -> StreamingProtocol.geminiText(payload)
                    ProviderProtocol.ANTHROPIC -> StreamingProtocol.anthropicText(payload)
                }
                if (delta.isNotEmpty()) {
                    full.appendBounded(delta)
                    emit(GenerationEvent.TextDelta(delta))
                }
            }
            if (full.isEmpty()) {
                throw ProviderCallException(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, message = "لم يُرجع المزوّد نصاً.")
            }
            emit(GenerationEvent.Completed(full.toString()))
        }
    }.flowOn(Dispatchers.IO)

    private fun consentBlockedResult() = AuthCheckResult(
        ok = false,
        health = ConnectionHealth.UNTESTED,
        messageAr = "موافقة السحابة غير ممنوحة — فعّلها من الإعدادات قبل اختبار الاتصال، فالاختبار يرسل مفتاحك إلى المزوّد."
    )

    private suspend fun validateBeforeCall(connection: ProviderConnection, apiKey: String) {
        // v2.0 — دفاع في العمق: الموافقة تُفحص هنا أيضًا لا عند المستدعي
        // فقط، فلا يغادر محتوى إلى مضيف سحابي إن نسي مسارٌ ما البوابة.
        // العنوان المحلي على الجهاز نفسه مستثنى: لا يغادر المحتوى الجهاز.
        if (!ProviderHttp.isLocalEndpoint(connection.baseUrl) && !cloudConsent()) {
            throw ProviderCallException(ProviderFailureKind.CONSENT_REQUIRED)
        }
        if (!connection.enabled) {
            throw ProviderCallException(ProviderFailureKind.DISABLED_CONNECTION)
        }
        val urlErr = EndpointPolicy.validateBaseUrl(connection.baseUrl)
        if (urlErr != null) {
            throw ProviderCallException(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, message = urlErr)
        }
        if (connection.requiresKey && apiKey.isBlank()) {
            throw ProviderCallException(ProviderFailureKind.AUTH_INVALID, message = "مفتاح API غير مضبوط لهذا الاتصال.")
        }
    }

    private fun buildRequest(
        connection: ProviderConnection,
        apiKey: String,
        model: String,
        request: GenerationRequest,
        stream: Boolean
    ): Request {
        val base = connection.baseUrl.trim().trimEnd('/')
        return when (connection.protocol) {
            ProviderProtocol.OPENAI_COMPAT -> {
                val system = request.assistantSystemInstruction ?: request.cinematicSystem
                    ?: "You are a helpful AI assistant."
                val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
                request.conversationHistory.takeLast(8).forEach { turn ->
                    val role = if (turn.role == "assistant") "assistant" else "user"
                    messages.put(JSONObject().put("role", role).put("content", turn.content))
                }
                messages.put(JSONObject().put("role", "user").put("content", request.instruction))
                val body = JSONObject()
                    .put("model", model)
                    .put("messages", messages)
                    .put("stream", stream)
                Request.Builder()
                    .url("$base/chat/completions")
                    .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                    .header("Accept", if (stream) "text/event-stream" else "application/json")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }
            ProviderProtocol.GEMINI -> {
                val contents = JSONArray()
                request.conversationHistory.takeLast(8).forEach { turn ->
                    contents.put(
                        JSONObject()
                            .put("role", if (turn.role == "assistant") "model" else "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", turn.content)))
                    )
                }
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", request.instruction)))
                )
                val body = JSONObject().put("contents", contents)
                val system = request.assistantSystemInstruction ?: request.cinematicSystem
                if (!system.isNullOrBlank()) {
                    body.put(
                        "systemInstruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
                    )
                }
                val action = if (stream) "streamGenerateContent?alt=sse" else "generateContent"
                val cleanModel = model.removePrefix("models/")
                Request.Builder()
                    .url("$base/v1beta/models/$cleanModel:$action")
                    .header("x-goog-api-key", apiKey)
                    .header("Accept", if (stream) "text/event-stream" else "application/json")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }
            ProviderProtocol.ANTHROPIC -> {
                val system = request.assistantSystemInstruction ?: request.cinematicSystem
                    ?: "You are a helpful AI assistant."
                val messages = JSONArray()
                request.conversationHistory.takeLast(8).forEach { turn ->
                    val role = if (turn.role == "assistant") "assistant" else "user"
                    messages.put(JSONObject().put("role", role).put("content", turn.content))
                }
                messages.put(JSONObject().put("role", "user").put("content", request.instruction))
                val body = JSONObject()
                    .put("model", model)
                    .put("max_tokens", 2048)
                    .put("system", system)
                    .put("messages", messages)
                    .put("stream", stream)
                Request.Builder()
                    .url("$base/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("Accept", if (stream) "text/event-stream" else "application/json")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }
        }
    }

    internal fun parseModelIds(protocol: ProviderProtocol, rawJson: String): List<String> =
        runCatching {
            val root = JSONObject(rawJson)
            when (protocol) {
                ProviderProtocol.OPENAI_COMPAT, ProviderProtocol.ANTHROPIC -> {
                    val arr = root.optJSONArray("data") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                            if (id.isNotBlank()) add(id)
                        }
                    }.distinct().take(120)
                }
                ProviderProtocol.GEMINI -> {
                    val arr = root.optJSONArray("models") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                            val clean = name.removePrefix("models/")
                            if (clean.isNotBlank()) add(clean)
                        }
                    }.distinct().take(120)
                }
            }
        }.getOrDefault(emptyList())

    internal fun extractGeneratedText(protocol: ProviderProtocol, rawJson: String): String =
        runCatching {
            val root = JSONObject(rawJson)
            when (protocol) {
                ProviderProtocol.OPENAI_COMPAT -> {
                    root.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                }
                ProviderProtocol.GEMINI -> {
                    val parts = root.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                    buildString {
                        for (i in 0 until parts.length()) {
                            append(parts.optJSONObject(i)?.optString("text").orEmpty())
                        }
                    }
                }
                ProviderProtocol.ANTHROPIC -> {
                    val content = root.getJSONArray("content")
                    buildString {
                        for (i in 0 until content.length()) {
                            val item = content.optJSONObject(i)
                            if (item?.optString("type") == "text") append(item.optString("text"))
                        }
                    }
                }
            }
        }.getOrElse {
            throw ProviderCallException(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, cause = it)
        }.also {
            if (it.isBlank()) {
                throw ProviderCallException(ProviderFailureKind.PROTOCOL_INCOMPATIBLE, message = "لم يُرجع المزوّد نصاً.")
            }
        }
}
