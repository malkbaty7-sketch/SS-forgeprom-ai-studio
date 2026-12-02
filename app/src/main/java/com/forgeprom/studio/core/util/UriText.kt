package com.forgeprom.studio.core.util

import android.content.Context
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** قراءة/كتابة نص UTF-8 عبر منتقي ملفات النظام (SAF) بحدود صريحة. */
object UriText {

    /** Read at most [maxBytes], rejecting malformed UTF-8 instead of guessing. */
    fun readLimitedBytes(context: Context, uri: Uri, maxBytes: Int): String? = runCatching {
        require(maxBytes >= 0)
        context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream(minOf(maxBytes, 64 * 1024))
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (output.size() + read > maxBytes) return null
                output.write(buffer, 0, read)
            }
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(output.toByteArray())).toString()
        }
    }.getOrNull()

    fun readLimited(context: Context, uri: Uri, maxChars: Int): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val reader = input.reader(Charsets.UTF_8)
            val buffer = CharArray(8192)
            val collected = StringBuilder()
            while (true) {
                val read = reader.read(buffer)
                if (read < 0) break
                collected.append(buffer, 0, read)
                if (collected.length > maxChars) return null
            }
            collected.toString()
        }
    }.getOrNull()

    fun write(context: Context, uri: Uri, text: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(text.toByteArray(Charsets.UTF_8))
        } != null
    }.getOrDefault(false)
}
