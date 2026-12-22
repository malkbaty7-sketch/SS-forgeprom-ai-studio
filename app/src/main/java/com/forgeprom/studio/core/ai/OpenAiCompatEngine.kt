package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.jobs.PendingSceneStore
import com.forgeprom.studio.core.jobs.SceneJobGate
import com.forgeprom.studio.core.security.ApiKeyStore
import com.forgeprom.studio.core.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import android.os.SystemClock
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal class BillingHttpException(val status: Int) : java.io.IOException()
internal class UsageHttpException(val status: Int) : java.io.IOException()

/**
 * R5 — محرك متوافق مع OpenAI (متعدد المزودين: OpenAI، Groq، Together، إلخ)
 * عبر baseUrl وmodel قابلين للتهيئة. يستخدم فقط بعد بوابة الموافقة.
 */
class OpenAiCompatEngine(
    private val apiKeyStore: ApiKeyStore,
    private val pendingScenes: PendingSceneStore? = null,
    /** SEC-02 — فحص موافقة حي قبل إرسال مهمة الطابور وقبل كل استعلام عنها. مرفوض افتراضياً. */
    private val cloudConsent: suspend () -> Boolean = { false }
) : AiEngine {
    override val id = "cloud.openai_compat"
    override val label = "متوافق OpenAI (سحابي اختياري)"
    override val isLocal = false

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val jobsClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    override suspend fun status(settings: AppSettings): EngineStatus {
        val hasKey = apiKeyStore.openAiKey().isNotBlank()
        return EngineStatus(
            id = id,
            label = label,
            isReady = hasKey,
            statusLabel = when {
                !hasKey -> "غير مهيأ — أضف المفتاح والعنوان في الإعدادات"
                !settings.cloudConsent -> "مفتاح موجود لكن موافقة السحابة غير ممنوحة"
                else -> "جاهز — " + apiKeyStore.openAiModel() + " @ " + apiKeyStore.openAiBaseUrl()
            }
        )
    }

    override suspend fun generate(request: GenerationRequest): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = apiKeyStore.openAiKey()
                require(key.isNotBlank()) { "مفتاح API غير مضبوط" }
                val systemInstruction = request.assistantSystemInstruction ?: request.cinematicSystem ?:
                    "You generate professional coding PROMPTS (not code) for AI code platforms. " +
                    "Always include: role, objective, context, request type, tech stack, UI spec, states, interactions, accessibility, anti-bloat code quality constraints, acceptance criteria, output format. State assumptions explicitly."
                val messages = JSONArray().put(
                    JSONObject().put("role", "system").put("content", systemInstruction)
                )
                if (request.assistantSystemInstruction != null) {
                    request.conversationHistory.takeLast(6).forEach { turn ->
                        val role = if (turn.role == "assistant") "assistant" else "user"
                        messages.put(JSONObject().put("role", role).put("content", turn.content))
                    }
                    messages.put(JSONObject().put("role", "user").put("content", request.instruction))
                } else {
                    messages.put(JSONObject().put("role", "user").put(
                        "content",
                        if (request.cinematicSystem != null) request.instruction
                        else "Goal: " + request.goal + "\nTech: " + request.tech +
                            (if (request.projectContext.isNotBlank()) "\nProject context: " + request.projectContext else "") +
                            "\nRequest: " + request.instruction
                    ))
                }
                val body = requestPayload(messages)
                if (request.useGatewayQueue) return@runCatching queuedResult(key, body, request)
                val url = apiKeyStore.openAiBaseUrl().trimEnd('/') + "/chat/completions"
                val httpRequest = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + key)
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
                client.newCall(httpRequest).execute().use { resp ->
                    val text = resp.body.readBoundedString()
                    require(resp.isSuccessful) { "فشل الطلب (HTTP " + resp.code + ")" }
                    JSONObject(text)
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                }
            }
        }


    /** Streaming chat completions (SSE) for OpenAI-compatible providers. */
    override fun stream(request: GenerationRequest): Flow<GenerationEvent> = flow {
        if (request.useGatewayQueue) {
            emit(GenerationEvent.Completed(generate(request).getOrThrow()))
            return@flow
        }
        val key = apiKeyStore.openAiKey()
        require(key.isNotBlank()) { "مفتاح API غير مضبوط" }
        val messages = JSONArray().put(
            JSONObject().put("role", "system").put(
                "content",
                request.assistantSystemInstruction ?: request.cinematicSystem ?: DEFAULT_SYSTEM
            )
        )
        if (request.assistantSystemInstruction != null) {
            request.conversationHistory.takeLast(6).forEach { turn ->
                messages.put(JSONObject().put("role", if (turn.role == "assistant") "assistant" else "user")
                    .put("content", turn.content))
            }
            messages.put(JSONObject().put("role", "user").put("content", request.instruction))
        } else {
            messages.put(JSONObject().put("role", "user").put(
                "content",
                if (request.cinematicSystem != null) request.instruction
                else "Goal: " + request.goal + "\nTech: " + request.tech +
                    (if (request.projectContext.isNotBlank()) "\nProject context: " + request.projectContext else "") +
                    "\nRequest: " + request.instruction
            ))
        }
        val body = requestPayload(messages).put("stream", true)
        val url = apiKeyStore.openAiBaseUrl().trimEnd('/') + "/chat/completions"
        val httpRequest = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Accept", "text/event-stream")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(httpRequest).execute().use { resp ->
            require(resp.isSuccessful) { "فشل الطلب (HTTP " + resp.code + ")" }
            val source = requireNotNull(resp.body).source()
            val full = StringBuilder()
            while (!source.exhausted()) {
                val line = source.readBoundedUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.substring(5).trim()
                if (StreamingProtocol.openAiDone(data)) break
                val text = StreamingProtocol.openAiText(data)
                if (text.isNotEmpty()) {
                    full.appendBounded(text)
                    emit(GenerationEvent.TextDelta(text))
                }
            }
            require(full.isNotEmpty()) { "لم يُرجع المزوّد نصاً." }
            emit(GenerationEvent.Completed(full.toString()))
        }
    }.flowOn(Dispatchers.IO)

    private fun requestPayload(messages: JSONArray): JSONObject =
        JSONObject().put("model", apiKeyStore.openAiModel()).put("messages", messages)

    private companion object {
        const val DEFAULT_SYSTEM = "You generate professional coding PROMPTS (not code) for AI code platforms. " +
            "Always include: role, objective, context, request type, tech stack, UI spec, states, interactions, accessibility, anti-bloat code quality constraints, acceptance criteria, output format. State assumptions explicitly."
    }

    private suspend fun queuedResult(key: String, payload: JSONObject, request: GenerationRequest): String {
        val base = apiKeyStore.openAiBaseUrl().trimEnd('/').toHttpUrl()
        require(base.isHttps && base.username.isEmpty() && base.password.isEmpty() &&
            base.query == null && base.fragment == null) { "يلزم عنوان HTTPS للبوابة" }
        val gatewayOrigin = requireNotNull(SceneJobGate.normalizeOrigin(base.toString())) {
            "يلزم عنوان HTTPS للبوابة"
        }
        // SEC-02 — لا إرسال لمهمة طابور دون موافقة سحابة قائمة الآن.
        require(cloudConsent()) { "موافقة السحابة غير ممنوحة — لم تُرسل المهمة" }
        val jobs = base.newBuilder().addPathSegment("jobs").build()
        val submit = Request.Builder().url(jobs).header("Authorization", "Bearer $key")
            .post(payload.toString().toRequestBody(jsonMedia)).build()
        val id = jobsClient.newCall(submit).execute().use { response ->
            require(response.code == 202) { "تعذر إرسال المهمة (HTTP ${response.code})" }
            JSONObject(response.body.readBoundedString()).getString("id")
        }
        require(id.matches(Regex("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")))
        // تُسجَّل المهمة فوراً كي يستأنفها عامل الخلفية إن أُغلق التطبيق.
        pendingScenes?.enqueue(
            jobId = id,
            promptId = request.promptId,
            title = request.instruction.lineSequence().firstOrNull()?.take(80).orEmpty().ifBlank { "مشهد مولّد" },
            gatewayOrigin = gatewayOrigin
        )
        val status = Request.Builder().url(jobs.newBuilder().addPathSegment(id).build())
            .header("Authorization", "Bearer $key").build()
        val deadline = SystemClock.elapsedRealtime() + 120_000
        while (SystemClock.elapsedRealtime() < deadline) {
            delay(2000)
            // SEC-02 — قبل كل استعلام: سحب الموافقة أو تغيير عنوان
            // البوابة يوقف المتابعة نهائياً دون أي طلب جديد.
            val decision = SceneJobGate.decide(
                cloudConsent(), gatewayOrigin, apiKeyStore.openAiBaseUrl()
            )
            if (decision != SceneJobGate.Decision.PROCEED) {
                pendingScenes?.clearJob(id)
                error("توقفت متابعة المهمة: سُحبت موافقة السحابة أو تغيّر عنوان البوابة")
            }
            val data = jobsClient.newCall(status).execute().use { response ->
                require(response.isSuccessful) { "تعذر الاستعلام عن المهمة (HTTP ${response.code})" }
                JSONObject(response.body.readBoundedString())
            }
            when (data.getString("status")) {
                "done" -> {
                    pendingScenes?.clearJob(id)
                    return data.getJSONObject("result").getJSONArray("choices")
                        .getJSONObject(0).getJSONObject("message").getString("content")
                }
                "queued", "running" -> Unit
                else -> {
                    pendingScenes?.clearJob(id)
                    error("لم تنجح مهمة التوليد")
                }
            }
        }
        error("انتهت مهلة متابعة المهمة؛ قد يستمر التنفيذ على الخادم")
    }

    internal suspend fun webSearch(query: String): JSONArray = withContext(Dispatchers.IO) {
        val base = apiKeyStore.openAiBaseUrl().trimEnd('/').toHttpUrl()
        require(base.isHttps && base.username.isEmpty() && base.password.isEmpty() &&
            base.query == null && base.fragment == null)
        val key = apiKeyStore.openAiKey()
        require(key.isNotBlank())
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegment("web").addPathSegment("search").build())
            .header("Authorization", "Bearer $key")
            .post(JSONObject().put("query", query).toString().toRequestBody(jsonMedia)).build()
        jobsClient.newBuilder().callTimeout(15, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
            check(response.isSuccessful) {
                when (response.code) {
                    401, 403 -> "تحقّق من رمز حساب البوابة."
                    404 -> "البحث غير متاح على عنوان البوابة المهيّأ."
                    429 -> "بلغت حد الطلبات. انتظر ثم أعد المحاولة."
                    else -> "تعذّر البحث الآن. حاول مرة أخرى."
                }
            }
            JSONObject(response.body.readBoundedString()).getJSONArray("results")
        }
    }

    internal suspend fun billingInvoices(): JSONArray = withContext(Dispatchers.IO) {
        val base = apiKeyStore.openAiBaseUrl().trimEnd('/').toHttpUrl()
        require(base.isHttps && base.username.isEmpty() && base.password.isEmpty() &&
            base.query == null && base.fragment == null)
        val key = apiKeyStore.openAiKey()
        require(key.isNotBlank())
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegment("billing").addPathSegment("invoices").build())
            .header("Authorization", "Bearer $key").build()
        jobsClient.newBuilder().callTimeout(20, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw BillingHttpException(response.code)
            JSONObject(response.body.readBoundedString()).getJSONArray("invoices").also { invoices ->
                for (i in 0 until invoices.length()) invoices.getJSONObject(i)
            }
        }
    }

    /** سجل الاستهلاك لآخر 30 يوماً للحساب نفسه — قراءة فقط ولا يغيّر نتيجة التوليد. */
    internal suspend fun usageDays(): JSONArray = withContext(Dispatchers.IO) {
        val base = apiKeyStore.openAiBaseUrl().trimEnd('/').toHttpUrl()
        require(base.isHttps && base.username.isEmpty() && base.password.isEmpty() &&
            base.query == null && base.fragment == null)
        val key = apiKeyStore.openAiKey()
        require(key.isNotBlank())
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegment("usage").build())
            .header("Authorization", "Bearer $key").build()
        jobsClient.newBuilder().callTimeout(20, TimeUnit.SECONDS).build().newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw UsageHttpException(response.code)
            JSONObject(response.body.readBoundedString()).getJSONArray("days").also { days ->
                for (i in 0 until days.length()) days.getJSONObject(i)
            }
        }
    }

    suspend fun storyIndex(book: String, action: String, body: JSONObject? = null): JSONObject =
        storyIndexSession(book)(action, body)

    // Capture the destination and account once so a resumed replacement cannot switch indexes.
    internal fun storyIndexSession(book: String): suspend (String, JSONObject?) -> JSONObject {
        val base = apiKeyStore.openAiBaseUrl().trimEnd('/').toHttpUrl()
        require(base.isHttps && base.username.isEmpty() && base.password.isEmpty() &&
            base.query == null && base.fragment == null)
        val key = apiKeyStore.openAiKey()
        require(key.isNotBlank())
        return { action, body ->
            withContext(Dispatchers.IO) {
                val path = base.newBuilder().addPathSegment("story").addPathSegment(book)
                val request = Request.Builder().header("Authorization", "Bearer $key")
                when (action) {
                    "chapters", "search" -> request.url(path.addPathSegment(action).build())
                        .post(requireNotNull(body).toString().toRequestBody(jsonMedia))
                    "delete" -> request.url(path.build()).delete()
                    else -> error("Unknown story action")
                }
                jobsClient.newBuilder().callTimeout(45, TimeUnit.SECONDS).build()
                    .newCall(request.build()).execute().use { response ->
                        require(response.isSuccessful) { "HTTP ${response.code}" }
                        JSONObject(response.body.readBoundedString())
                    }
            }
        }
    }

    // R24 — تحليل صور عبر ProviderConnector بنفس المخطط المنظم المشترك،
    // باستخدام عنوان/نموذج/مفتاح المحرك المدمج المضبوط في الإعدادات.
    override suspend fun analyzeImage(bytes: ByteArray, mime: String, note: String): Result<ImageAnalysisResult> {
        val key = apiKeyStore.openAiKey()
        if (key.isBlank()) return Result.failure(
            IllegalStateException("مفتاح OpenAI متوافق غير مضبوط — أضفه في الإعدادات لتحليل الصور.")
        )
        val connection = ProviderConnection(
            name = "متوافق OpenAI (مدمج)",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = apiKeyStore.openAiBaseUrl(),
            defaultModel = apiKeyStore.openAiModel()
        )
        return ProviderConnector().analyzeImageWithConnection(connection, key, connection.defaultModel, bytes, mime, note)
    }
}
