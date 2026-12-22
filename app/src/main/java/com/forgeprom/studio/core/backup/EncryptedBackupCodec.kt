package com.forgeprom.studio.core.backup

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** كلمة سر خاطئة أو ملف معدّل: فشل واحد لا يكشف أي محتوى. */
class WrongBackupPasswordException : Exception("Wrong backup password or corrupted file")

/**
 * v1.8 — نسخة احتياطية مشفرة اختيارية بكلمة سر المستخدم.
 *
 * تشفير قياسي فقط: PBKDF2-HMAC-SHA256 باشتقاق مفتاح AES-256، وAES-GCM
 * بملح وNonce عشوائيين لكل ملف وبيانات مصادقة مرتبطة بالترويسة.
 * كلمة السر لا تُخزَّن ولا تُرسل ولا تُسجَّل؛ فقدانها يعني فقدان النسخة،
 * ولا توجد استعادة بديلة — تقولها الواجهة صراحة قبل التصدير.
 * النسخ القديمة غير المشفرة (v1–v4) تبقى مقروءة ومسمّاة بصدق.
 */
object EncryptedBackupCodec {
    const val FORMAT = "forgeprom.backup.encrypted"
    const val VERSION = 1
    const val KDF = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 310_000
    const val MIN_PASSWORD_CHARS = 8
    /** سقف ملف مشفر: Base64 ينفخ نسخة 8 MiB إلى نحو 10.7 MiB. */
    const val MAX_ENCRYPTED_BYTES = 12 * 1024 * 1024

    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private val AAD = "$FORMAT:$VERSION".toByteArray(Charsets.UTF_8)

    fun isEncrypted(text: String): Boolean {
        if (SimpleJson.utf8Length(text) > MAX_ENCRYPTED_BYTES) return false
        val root = runCatching { SimpleJson.parse(text) as? Map<*, *> }.getOrNull()
            ?: return false
        return root["format"] == FORMAT
    }

    fun encrypt(plainJson: String, password: CharArray, exportedAt: String): String {
        require(password.size >= MIN_PASSWORD_CHARS) {
            "كلمة سر النسخة المشفرة يجب أن تكون $MIN_PASSWORD_CHARS أحرف على الأقل"
        }
        require(SimpleJson.utf8Length(plainJson) <= BackupRules.MAX_FILE_BYTES) {
            "النسخة أكبر من حد التشفير"
        }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            deriveKey(password, salt, ITERATIONS),
            GCMParameterSpec(TAG_BITS, nonce)
        )
        cipher.updateAAD(AAD)
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return SimpleJson.stringifyLimited(
            linkedMapOf<String, Any?>(
                "format" to FORMAT,
                "version" to VERSION,
                "kdf" to KDF,
                "iterations" to ITERATIONS,
                "cipher" to "AES-256-GCM",
                "exportedAt" to exportedAt,
                "salt" to encoder.encodeToString(salt),
                "nonce" to encoder.encodeToString(nonce),
                "ciphertext" to encoder.encodeToString(ciphertext)
            ),
            MAX_ENCRYPTED_BYTES
        )
    }

    /**
     * فك التشفير إلى JSON النسخة الداخلية. كلمة خاطئة أو أي تعديل في
     * الملف يفشل بوسم GCM دون كشف أي جزء من المحتوى.
     */
    fun decrypt(envelopeJson: String, password: CharArray): String {
        require(SimpleJson.utf8Length(envelopeJson) <= MAX_ENCRYPTED_BYTES) {
            "ملف النسخة المشفرة أكبر من الحد"
        }
        val root = SimpleJson.parse(envelopeJson) as? Map<*, *>
            ?: throw IllegalArgumentException("ملف النسخة المشفرة غير صالح")
        require(root["format"] == FORMAT) { "ليست نسخة Forgeprom مشفرة" }
        val version = (root["version"] as? Number)?.toLong() ?: 0L
        require(version == VERSION.toLong()) { "إصدار تشفير غير مدعوم: $version" }
        require(root["kdf"] == KDF) { "خوارزمية اشتقاق غير مدعومة" }
        val iterations = (root["iterations"] as? Number)?.toInt() ?: 0
        require(iterations in 100_000..2_000_000) { "عدد تكرارات اشتقاق خارج النطاق الآمن" }
        val decoder = Base64.getDecoder()
        val salt = decodeField(root, "salt", decoder)
        val nonce = decodeField(root, "nonce", decoder)
        val ciphertext = decodeField(root, "ciphertext", decoder)
        require(salt.size in 16..64 && nonce.size in 12..16) { "ملح أو Nonce غير صالح" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            deriveKey(password, salt, iterations),
            GCMParameterSpec(TAG_BITS, nonce)
        )
        cipher.updateAAD(AAD)
        val plain = try {
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw WrongBackupPasswordException()
        }
        val text = String(plain, Charsets.UTF_8)
        require(SimpleJson.utf8Length(text) <= BackupRules.MAX_FILE_BYTES) {
            "النسخة المفكوكة أكبر من الحد"
        }
        return text
    }

    private fun decodeField(root: Map<*, *>, key: String, decoder: Base64.Decoder): ByteArray {
        val value = root[key] as? String
            ?: throw IllegalArgumentException("حقل '$key' مفقود في النسخة المشفرة")
        return try {
            decoder.decode(value)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("حقل '$key' ليس Base64 صالحًا")
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        try {
            val key = SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
            return SecretKeySpec(key, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
