package com.forgeprom.studio.core.ai

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Structured failure classification for provider requests. */
enum class ProviderFailureKind(
    val failoverEligible: Boolean,
    val health: ConnectionHealth,
    val defaultMessageAr: String
) {
    AUTH_INVALID(
        failoverEligible = false,
        health = ConnectionHealth.AUTH_ERROR,
        defaultMessageAr = "مفتاح API مرفوض أو غير صالح. تحقّق من المفتاح في مركز المزوّدين."
    ),
    QUOTA_EXCEEDED(
        failoverEligible = true,
        health = ConnectionHealth.QUOTA_EXCEEDED,
        defaultMessageAr = "نفدت الحصة أو الرصيد لدى هذا المزوّد."
    ),
    MODEL_UNAVAILABLE(
        failoverEligible = true,
        health = ConnectionHealth.MODEL_UNAVAILABLE,
        defaultMessageAr = "النموذج المحدّد غير متاح حالياً لدى هذا المزوّد."
    ),
    SERVICE_UNAVAILABLE(
        failoverEligible = true,
        health = ConnectionHealth.NETWORK_ERROR,
        defaultMessageAr = "خدمة المزوّد متوقفة مؤقتاً أو تعذّر الاستمرار."
    ),
    TRANSIENT_NETWORK(
        failoverEligible = true,
        health = ConnectionHealth.NETWORK_ERROR,
        defaultMessageAr = "تعذّر الاتصال بالشبكة أو انتهت مهلة الانتظار."
    ),
    SAFETY_BLOCKED(
        failoverEligible = false,
        health = ConnectionHealth.HEALTHY,
        defaultMessageAr = "تم رفض الطلب وفق قيود السلامة لدى المزوّد."
    ),
    PROTOCOL_INCOMPATIBLE(
        failoverEligible = false,
        health = ConnectionHealth.PROTOCOL_ERROR,
        defaultMessageAr = "استجابة المزوّد غير متوافقة مع البروتوكول المحدّد."
    ),
    DISABLED_CONNECTION(
        failoverEligible = false,
        health = ConnectionHealth.UNTESTED,
        defaultMessageAr = "هذا الاتصال معطّل حالياً. فعّله من مركز المزوّدين لاستخدامه."
    ),
    CONSENT_REQUIRED(
        failoverEligible = false,
        health = ConnectionHealth.UNTESTED,
        defaultMessageAr = "موافقة السحابة غير ممنوحة — لا يُرسل أي محتوى دون موافقة صريحة."
    )
}

/** Exception carrying structured failure metadata for failover orchestration. */
class ProviderCallException(
    val kind: ProviderFailureKind,
    val httpCode: Int? = null,
    override val message: String = kind.defaultMessageAr,
    cause: Throwable? = null,
    /** v2.2 — مهلة إعادة المحاولة التي أعلنها المزوّد (Retry-After) إن وُجدت. */
    val retryAfterSeconds: Long? = null
) : RuntimeException(message, cause)

/**
 * v2.2 — قراءة ترويسة Retry-After بصيغتيها (ثوانٍ أو تاريخ HTTP)
 * بسقف ساعة؛ قيمة فاسدة أو ماضية تعني null لا انتظارًا وهميًا.
 * لا تُستخدم لإعادة إرسال تلقائية: تُعرض للمستخدم ليقرر.
 */
object RetryAfter {
    const val MAX_SECONDS = 3600L

    fun parse(header: String?, nowMillis: Long = System.currentTimeMillis()): Long? {
        val value = header?.trim().orEmpty()
        if (value.isEmpty()) return null
        value.toLongOrNull()?.let { seconds ->
            return if (seconds in 1..MAX_SECONDS) seconds else null
        }
        val date = runCatching {
            java.time.ZonedDateTime.parse(
                value, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME
            ).toInstant().toEpochMilli()
        }.getOrNull() ?: return null
        val seconds = (date - nowMillis + 999) / 1000
        return if (seconds in 1..MAX_SECONDS) seconds else null
    }

    fun noticeAr(seconds: Long?): String =
        if (seconds == null) "" else " أعلن المزوّد إعادة المحاولة بعد $seconds ثانية."
}

object ProviderErrorClassifier {

    fun classifyHttp(code: Int, bodySnippet: String = ""): ProviderFailureKind {
        val lower = bodySnippet.lowercase()
        return when (code) {
            401, 403 -> ProviderFailureKind.AUTH_INVALID
            402, 429 -> ProviderFailureKind.QUOTA_EXCEEDED
            404, 410 -> ProviderFailureKind.MODEL_UNAVAILABLE
            301, 302, 303, 307, 308 -> ProviderFailureKind.PROTOCOL_INCOMPATIBLE
            400, 422 -> when {
                containsSafetySignal(lower) -> ProviderFailureKind.SAFETY_BLOCKED
                containsQuotaSignal(lower) -> ProviderFailureKind.QUOTA_EXCEEDED
                containsModelSignal(lower) -> ProviderFailureKind.MODEL_UNAVAILABLE
                else -> ProviderFailureKind.PROTOCOL_INCOMPATIBLE
            }
            in 500..599 -> ProviderFailureKind.SERVICE_UNAVAILABLE
            else -> ProviderFailureKind.PROTOCOL_INCOMPATIBLE
        }
    }

    fun classifyThrowable(error: Throwable): ProviderFailureKind = when (error) {
        is ProviderCallException -> error.kind
        is SecurityException -> ProviderFailureKind.CONSENT_REQUIRED
        is SocketTimeoutException, is UnknownHostException, is IOException -> ProviderFailureKind.TRANSIENT_NETWORK
        else -> {
            val msg = error.message.orEmpty().lowercase()
            when {
                containsSafetySignal(msg) -> ProviderFailureKind.SAFETY_BLOCKED
                containsQuotaSignal(msg) -> ProviderFailureKind.QUOTA_EXCEEDED
                containsAuthSignal(msg) -> ProviderFailureKind.AUTH_INVALID
                else -> ProviderFailureKind.PROTOCOL_INCOMPATIBLE
            }
        }
    }

    fun isTransientRetryable(kind: ProviderFailureKind): Boolean =
        kind == ProviderFailureKind.TRANSIENT_NETWORK || kind == ProviderFailureKind.SERVICE_UNAVAILABLE

    private fun containsSafetySignal(text: String): Boolean =
        text.contains("safety") || text.contains("content_policy") ||
            text.contains("moderation") || text.contains("blocked") ||
            text.contains("refusal")

    private fun containsQuotaSignal(text: String): Boolean =
        text.contains("quota") || text.contains("rate_limit") ||
            text.contains("rate limit") || text.contains("insufficient_quota") ||
            text.contains("billing") || text.contains("credit") ||
            text.contains("exhausted")

    private fun containsModelSignal(text: String): Boolean =
        text.contains("model_not_found") || text.contains("model not found") ||
            text.contains("does not exist") || text.contains("decommissioned") ||
            text.contains("unsupported model")

    private fun containsAuthSignal(text: String): Boolean =
        text.contains("unauthorized") || text.contains("invalid api key") ||
            text.contains("invalid_api_key") || text.contains("forbidden")
}
