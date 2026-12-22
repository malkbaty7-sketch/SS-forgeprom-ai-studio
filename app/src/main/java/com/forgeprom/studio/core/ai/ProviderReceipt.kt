package com.forgeprom.studio.core.ai

/**
 * v2.0 — إيصال طلب مرئي وسياسة تبديل آمنة.
 *
 * القاعدة الحاكمة: لا يُعاد إرسال طلب قد يكون مدفوعًا صامتًا أبدًا.
 * الفشل «الغامض» (مهلة/انقطاع/5xx بعد إرسال الطلب، أو نص جزئي وصل)
 * قد يعني أن المزوّد نفّذ وفوتر؛ إعادة الإرسال تلقائيًا — للمزوّد نفسه
 * أو لبديل مدفوع — قد تضاعف الكلفة. لذلك:
 * - إعادة المحاولة التلقائية للمزوّد نفسه: للمجاني فقط.
 * - التبديل التلقائي بعد فشل غامض: فقط إن كان المزوّد الفاشل مجانيًا.
 * - التبديل بعد رفض قاطع قبل التوليد (نفاد حصة/نموذج غير متاح) آمن:
 *   لم يبدأ توليد ولم تُفوتر كلفة توليد.
 * - أخطاء المصادقة/السلامة/البروتوكول/الموافقة لا تُخفى بتبديل أصلًا.
 * عند المنع يعود القرار للمستخدم برسالة صريحة، ويُسجَّل كل ذلك في الإيصال.
 */
object SafeSwitchPolicy {

    /** فشل قد يكون الطلب معه قد نُفّذ وفُوتر لدى المزوّد. */
    fun isAmbiguous(kind: ProviderFailureKind): Boolean =
        kind == ProviderFailureKind.TRANSIENT_NETWORK ||
            kind == ProviderFailureKind.SERVICE_UNAVAILABLE

    /** رفض قاطع قبل بدء التوليد: التبديل لا يضاعف كلفة. */
    fun isDefinitiveRejection(kind: ProviderFailureKind): Boolean =
        kind == ProviderFailureKind.QUOTA_EXCEEDED ||
            kind == ProviderFailureKind.MODEL_UNAVAILABLE

    /** إعادة محاولة تلقائية للمزوّد نفسه بعد فشل عابر. */
    fun mayRetrySameConnection(conn: ProviderConnection, kind: ProviderFailureKind): Boolean =
        conn.costTier == CostTier.FREE && ProviderErrorClassifier.isTransientRetryable(kind)

    /**
     * تبديل تلقائي إلى بديل بعد فشل [failed]. البديل نفسه مسموح به سلفًا
     * (allowAutoFailover + سياسة التوجيه) ويُعلَن للمستخدم؛ الخطر الذي
     * نمنعه هو مضاعفة كلفة طلب غامض المصير لدى مزوّد مدفوع/مجهول الكلفة.
     */
    fun mayFailoverAfter(failed: ProviderConnection, kind: ProviderFailureKind): Boolean = when {
        !kind.failoverEligible -> false
        isDefinitiveRejection(kind) -> true
        isAmbiguous(kind) -> failed.costTier == CostTier.FREE
        else -> false
    }

    const val AMBIGUOUS_PAID_NOTICE_AR =
        "توقف التبديل التلقائي: قد يكون الطلب وصل المزوّد المدفوع أو مجهول الكلفة وبدأت فوترته، " +
            "فلا يُعاد إرساله صامتًا. راجع إيصال الطلب ثم أعد المحاولة يدويًا إن رغبت."
}

/** محاولة واحدة داخل إيصال طلب: بلا محتوى وبلا مفتاح، أسماء وأرقام فقط. */
data class ReceiptAttempt(
    val connectionName: String,
    val model: String,
    val costTier: CostTier,
    val outcomeAr: String,
    val durationMs: Long,
    val estimatedTokens: Long
)

/**
 * إيصال طلب توليد واحد كما يراه المستخدم: من حاول، كم مرة، كم استغرق،
 * وتقدير رموز محلي تقريبي (ليس فوترة المزوّد ولا يدّعي دقتها).
 * لا يُحفظ على القرص ولا يدخل النسخ الاحتياطي؛ يعيش في حالة المحادثة فقط.
 */
data class RequestReceipt(
    val attempts: List<ReceiptAttempt>,
    val switched: Boolean,
    val stoppedForPaidSafety: Boolean = false
) {
    val totalDurationMs: Long get() = attempts.sumOf { it.durationMs }
    val totalEstimatedTokens: Long get() = attempts.sumOf { it.estimatedTokens }
    val paidOrUnknownAttempts: Int get() = attempts.count { it.costTier != CostTier.FREE }

    fun summaryAr(): String {
        if (attempts.isEmpty()) return "إيصال الطلب: لا محاولات شبكة."
        val chain = attempts.joinToString(" ← ") { "${it.connectionName} (${it.model})" }
        val seconds = (totalDurationMs / 100L) / 10.0
        return buildString {
            append("إيصال الطلب: ")
            append(attempts.size).append(" محاولة: ").append(chain)
            append(" · ~").append(totalEstimatedTokens).append(" رمز مقدّر محليًا")
            append(" · ").append(seconds).append(" ث")
            if (switched) append(" · حدث تبديل مُعلن")
            if (stoppedForPaidSafety) append(" · أُوقف التبديل حمايةً من فوترة مزدوجة")
            append(" · التقدير تقريبي وليس فاتورة المزوّد")
        }
    }

    companion object {
        /** تقدير رموز محلي خشن وموحّد: ~4 أحرف/رمز، بلا أي شبكة. */
        fun estimateTokens(requestChars: Int, responseChars: Int): Long =
            ((requestChars + responseChars) / 4L).coerceAtLeast(1L)
    }
}
