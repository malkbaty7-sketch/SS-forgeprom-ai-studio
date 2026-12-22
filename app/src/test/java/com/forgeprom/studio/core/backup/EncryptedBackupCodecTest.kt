package com.forgeprom.studio.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v1.8 — نسخة مشفرة AES-GCM: ذهاب وعودة، كلمة خاطئة، وعبث بالملف. */
class EncryptedBackupCodecTest {

    private val plain = BackupDocument(
        exportedAt = "2026-12-23T00:00:00+03:00",
        projects = listOf(BackupProject(id = 1, name = "مشروع سري", createdAt = 1, updatedAt = 2))
    ).toJson()

    @Test
    fun encryptDecryptRoundTripsAndHidesContent() {
        val envelope = EncryptedBackupCodec.encrypt(
            plain, "كلمة-سر-قوية-123".toCharArray(), "2026-12-23"
        )
        assertTrue(EncryptedBackupCodec.isEncrypted(envelope))
        assertFalse("ciphertext must not leak project name", envelope.contains("مشروع سري"))
        assertFalse(envelope.contains("كلمة-سر-قوية-123"))
        val restored = EncryptedBackupCodec.decrypt(envelope, "كلمة-سر-قوية-123".toCharArray())
        assertEquals(plain, restored)
        assertEquals("مشروع سري", BackupDocument.fromJson(restored).projects.single().name)
    }

    @Test
    fun wrongPasswordFailsWithoutLeaking() {
        val envelope = EncryptedBackupCodec.encrypt(plain, "password-123".toCharArray(), "x")
        try {
            EncryptedBackupCodec.decrypt(envelope, "password-124".toCharArray())
            fail("wrong password must fail")
        } catch (_: WrongBackupPasswordException) {
            // expected: one opaque failure
        }
    }

    @Test
    fun tamperedCiphertextFailsAuthentication() {
        val envelope = EncryptedBackupCodec.encrypt(plain, "password-123".toCharArray(), "x")
        val tampered = envelope.replaceFirst("\"ciphertext\":\"A", "\"ciphertext\":\"B")
        if (tampered != envelope) {
            try {
                EncryptedBackupCodec.decrypt(tampered, "password-123".toCharArray())
                fail("tampered file must fail")
            } catch (_: WrongBackupPasswordException) {
                // expected
            }
        }
    }

    @Test
    fun samePasswordProducesDifferentSaltAndNonce() {
        val a = EncryptedBackupCodec.encrypt(plain, "password-123".toCharArray(), "x")
        val b = EncryptedBackupCodec.encrypt(plain, "password-123".toCharArray(), "x")
        assertFalse(a == b)
        assertEquals(plain, EncryptedBackupCodec.decrypt(a, "password-123".toCharArray()))
        assertEquals(plain, EncryptedBackupCodec.decrypt(b, "password-123".toCharArray()))
    }

    @Test
    fun shortPasswordAndForeignFilesAreRejected() {
        try {
            EncryptedBackupCodec.encrypt(plain, "short".toCharArray(), "x")
            fail("short password must be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
        assertFalse(EncryptedBackupCodec.isEncrypted(plain))
        assertFalse(EncryptedBackupCodec.isEncrypted("not json"))
        try {
            EncryptedBackupCodec.decrypt(plain, "password-123".toCharArray())
            fail("plain backup is not an encrypted envelope")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun downgradedIterationsAreRejected() {
        val envelope = EncryptedBackupCodec.encrypt(plain, "password-123".toCharArray(), "x")
        val weakened = envelope.replace(
            "\"iterations\":${EncryptedBackupCodec.ITERATIONS}", "\"iterations\":1000"
        )
        try {
            EncryptedBackupCodec.decrypt(weakened, "password-123".toCharArray())
            fail("weakened KDF parameters must be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}
