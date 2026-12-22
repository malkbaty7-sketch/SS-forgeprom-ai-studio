package com.forgeprom.studio.core.ai

import okhttp3.ResponseBody
import okio.BufferedSource
import java.io.IOException
import java.nio.charset.Charset

/**
 * حدود ذاكرة لردود المزودين (SEC-05): مزود معطوب أو خبيث لا يجب أن يجمّد
 * الهاتف أو يقتل العملية برد ضخم أو سطر بث لا نهائي.
 */
internal const val MAX_PROVIDER_BODY_BYTES: Long = 2L * 1024 * 1024
internal const val MAX_STREAM_LINE_BYTES: Long = 1024L * 1024
internal const val MAX_STREAM_TEXT_CHARS: Int = 2_000_000

/** يقرأ جسم الرد كاملاً لكن بسقف بايتات صارم؛ يتجاوزه خطأ لا ذاكرة منهارة. */
internal fun ResponseBody?.readBoundedString(maxBytes: Long = MAX_PROVIDER_BODY_BYTES): String {
    if (this == null) return ""
    val charset: Charset = contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
    val source = source()
    val buffer = okio.Buffer()
    var total = 0L
    while (true) {
        val read = source.read(buffer, 8192L)
        if (read == -1L) break
        total += read
        if (total > maxBytes) {
            throw IOException("رد المزوّد أكبر من الحد المسموح (${maxBytes / 1024} KiB) — أُوقف التحميل حمايةً للذاكرة.")
        }
    }
    return buffer.readString(charset)
}

/**
 * سطر SSE واحد بسقف طول. إصدار Okio المدمج مع OkHttp هنا لا يقبل حدًّا في
 * readUtf8Line، لذا نتحقق من موضع نهاية السطر داخل السقف قبل القراءة،
 * والسطر الأطول خطأ بروتوكول لا ذاكرة منهارة.
 */
internal fun BufferedSource.readBoundedUtf8Line(): String? {
    if (exhausted()) return null
    val newline = indexOf('\n'.code.toByte(), 0L, MAX_STREAM_LINE_BYTES + 1)
    if (newline == -1L && request(MAX_STREAM_LINE_BYTES + 1)) {
        throw IOException("سطر بث المزوّد أطول من الحد المسموح (${MAX_STREAM_LINE_BYTES / 1024} KiB) — أُوقف حمايةً للذاكرة.")
    }
    return readUtf8Line()
}

/** يلحق قطعة بث مع سقف إجمالي للنص المجمّع. */
internal fun StringBuilder.appendBounded(delta: String): StringBuilder {
    if (length + delta.length > MAX_STREAM_TEXT_CHARS) {
        throw IOException("نص البث تجاوز الحد المسموح ($MAX_STREAM_TEXT_CHARS حرف) — أُوقف حمايةً للذاكرة.")
    }
    return append(delta)
}
