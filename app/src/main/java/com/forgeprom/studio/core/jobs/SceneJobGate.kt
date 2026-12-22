package com.forgeprom.studio.core.jobs

import java.net.URI

/**
 * SEC-02 — بوابة متابعة مهام المشهد في الخلفية.
 *
 * مهمة الطابور مرتبطة بعنوان البوابة الأصلي وقت إنشائها وبموافقة سحابة
 * ما تزال قائمة. قبل أي طلب شبكة يُفحص الشرطان؛ سحب الموافقة أو تغيير
 * العنوان يوقف المتابعة نهائياً دون إرسال المفتاح أو معرّف المهمة إلى
 * مضيف جديد. منطق نقي بلا Android ليُختبر مباشرة.
 */
object SceneJobGate {

    enum class Decision {
        /** الموافقة قائمة والعنوان مطابق: يجوز طلب شبكة واحد ثم إعادة الفحص. */
        PROCEED,

        /** سُحبت موافقة السحابة: توقف نهائي دون أي طلب. */
        STOP_CONSENT_REVOKED,

        /** تغيّر عنوان البوابة عن عنوان إنشاء المهمة: توقف نهائي دون أي طلب. */
        STOP_ORIGIN_CHANGED,

        /** مهمة قديمة بلا عنوان محفوظ أو عنوان غير صالح: توقف نهائي دون أي طلب. */
        STOP_ORIGIN_UNKNOWN
    }

    /**
     * صورة معيارية لعنوان البوابة للمقارنة: scheme + host + port + base path.
     * تُرفض العناوين غير HTTPS أو الحاملة لبيانات اعتماد أو query/fragment،
     * لأنها لا تصلح وجهة لمفتاح ومهمة. يعيد null عند أي رفض.
     */
    fun normalizeOrigin(rawUrl: String?): String? {
        val raw = rawUrl?.trim()?.trimEnd('/') ?: return null
        if (raw.isEmpty()) return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        if (uri.userInfo != null || uri.query != null || uri.fragment != null) return null
        val port = if (uri.port == -1 || uri.port == 443) "" else ":${uri.port}"
        val path = (uri.path ?: "").trimEnd('/')
        return "https://$host$port$path"
    }

    /**
     * قرار المتابعة قبل طلب الشبكة التالي. [storedOrigin] هو العنوان
     * المعياري المحفوظ وقت إنشاء المهمة، و[currentBaseUrl] هو عنوان
     * البوابة الحالي في الإعدادات كما هو.
     */
    fun decide(
        cloudConsentGranted: Boolean,
        storedOrigin: String?,
        currentBaseUrl: String?
    ): Decision {
        if (!cloudConsentGranted) return Decision.STOP_CONSENT_REVOKED
        val stored = normalizeOrigin(storedOrigin) ?: return Decision.STOP_ORIGIN_UNKNOWN
        val current = normalizeOrigin(currentBaseUrl) ?: return Decision.STOP_ORIGIN_CHANGED
        return if (stored == current) Decision.PROCEED else Decision.STOP_ORIGIN_CHANGED
    }
}
