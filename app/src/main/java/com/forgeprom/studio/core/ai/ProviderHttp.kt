package com.forgeprom.studio.core.ai

import okhttp3.OkHttpClient
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * v2.0 — مصنع OkHttp واحد لكل عملاء المزوّدين.
 *
 * ثوابت لا تتغير بين محرك وآخر:
 * - لا إعادة توجيه أبدًا، فلا يصل المفتاح إلى مضيف غير معتمد.
 * - لا إعادة محاولة اتصال صامتة داخل OkHttp: طلب توليد مدفوع قد يكون وصل
 *   المزوّد وبدأت فوترته؛ قرار أي إعادة إرسال يملكه [SafeSwitchPolicy]
 *   ويظهر للمستخدم في الإيصال، لا طبقة الشبكة.
 * - مهلات صريحة لكل عميل بدل الافتراضيات المتفرقة.
 */
object ProviderHttp {

    fun client(
        connectSeconds: Long = 20,
        readSeconds: Long = 120,
        callSeconds: Long = 180
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectSeconds, TimeUnit.SECONDS)
        .readTimeout(readSeconds, TimeUnit.SECONDS)
        .callTimeout(callSeconds, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    private val LOCAL_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2", "::1")

    /**
     * عنوان على الجهاز نفسه (Ollama محلي مثلًا): لا يغادر المحتوى الجهاز،
     * فلا يحتاج موافقة سحابة. أي مضيف آخر سحابي مهما كان اسمه.
     */
    fun isLocalEndpoint(baseUrl: String): Boolean {
        val host = runCatching { URI(baseUrl.trim()).host?.lowercase() }.getOrNull()
        return host != null && host in LOCAL_HOSTS
    }
}
