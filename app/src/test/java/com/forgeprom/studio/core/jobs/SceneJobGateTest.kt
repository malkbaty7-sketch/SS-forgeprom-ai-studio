package com.forgeprom.studio.core.jobs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * SEC-02 — صفر طلب شبكة بعد سحب موافقة السحابة أو تغيير عنوان البوابة.
 * محاكاة حلقة متابعة العامل: فحص البوابة قبل كل طلب، وعدّ الطلبات المنفذة.
 */
class SceneJobGateTest {

    private val origin = "https://gateway.example.com/v1"

    /** يحاكي عامل المتابعة: لا طلب إلا بعد قرار PROCEED، ويعيد عدد الطلبات. */
    private fun poll(
        consent: () -> Boolean,
        storedOrigin: String?,
        currentUrl: () -> String?,
        maxPolls: Int = 5
    ): Int {
        var requests = 0
        repeat(maxPolls) {
            val decision = SceneJobGate.decide(consent(), storedOrigin, currentUrl())
            if (decision != SceneJobGate.Decision.PROCEED) return requests
            requests++ // طلب الشبكة الوحيد المسموح بعد الفحص
        }
        return requests
    }

    @Test
    fun `consent granted and same origin allows polling`() {
        assertEquals(5, poll({ true }, origin, { origin }))
        // اختلاف شكلي فقط (شرطة أخيرة/حالة المضيف/منفذ 443) ليس تغيير عنوان
        assertEquals(5, poll({ true }, origin, { "https://GATEWAY.example.com:443/v1/" }))
    }

    @Test
    fun `revoked consent means zero network requests`() {
        assertEquals(0, poll({ false }, origin, { origin }))
        assertEquals(
            SceneJobGate.Decision.STOP_CONSENT_REVOKED,
            SceneJobGate.decide(false, origin, origin)
        )
    }

    @Test
    fun `changed gateway host means zero network requests`() {
        assertEquals(0, poll({ true }, origin, { "https://other.example.com/v1" }))
        assertEquals(0, poll({ true }, origin, { "https://gateway.example.com:8443/v1" }))
        assertEquals(0, poll({ true }, origin, { "https://gateway.example.com/v2" }))
        assertEquals(
            SceneJobGate.Decision.STOP_ORIGIN_CHANGED,
            SceneJobGate.decide(true, origin, "https://other.example.com/v1")
        )
    }

    @Test
    fun `legacy job without stored origin is never polled`() {
        assertEquals(0, poll({ true }, "", { origin }))
        assertEquals(0, poll({ true }, null, { origin }))
        assertEquals(
            SceneJobGate.Decision.STOP_ORIGIN_UNKNOWN,
            SceneJobGate.decide(true, "", origin)
        )
    }

    @Test
    fun `revoking consent mid polling stops further requests`() {
        var consent = true
        var requests = 0
        repeat(5) {
            val decision = SceneJobGate.decide(consent, origin, origin)
            if (decision != SceneJobGate.Decision.PROCEED) return@repeat
            requests++
            if (requests == 2) consent = false // سحب الموافقة بعد طلبين
        }
        assertEquals(2, requests)
    }

    @Test
    fun `changing origin mid polling stops further requests`() {
        var current = origin
        var requests = 0
        repeat(5) {
            val decision = SceneJobGate.decide(true, origin, current)
            if (decision != SceneJobGate.Decision.PROCEED) return@repeat
            requests++
            if (requests == 1) current = "https://moved.example.com/v1"
        }
        assertEquals(1, requests)
    }

    @Test
    fun `normalizeOrigin rejects unsafe or malformed urls`() {
        assertEquals(origin, SceneJobGate.normalizeOrigin("https://gateway.example.com/v1/"))
        assertEquals(
            "https://gateway.example.com:8443",
            SceneJobGate.normalizeOrigin("https://gateway.example.com:8443")
        )
        assertNull(SceneJobGate.normalizeOrigin("http://gateway.example.com/v1"))
        assertNull(SceneJobGate.normalizeOrigin("https://user:pass@gateway.example.com/v1"))
        assertNull(SceneJobGate.normalizeOrigin("https://gateway.example.com/v1?token=x"))
        assertNull(SceneJobGate.normalizeOrigin("https://gateway.example.com/v1#frag"))
        assertNull(SceneJobGate.normalizeOrigin("not a url"))
        assertNull(SceneJobGate.normalizeOrigin(""))
        assertNull(SceneJobGate.normalizeOrigin(null))
    }

    @Test
    fun `job codec round trips gateway origin and legacy jobs decode without it`() {
        val jobId = "7da74cd1-ead8-4a35-85b9-72c1b749d6b3"
        val job = QueuedSceneJob(jobId, 42L, "مشهد", 1_700_000_000_000L, origin)
        assertEquals(job, SceneJobCodec.decodeJob(SceneJobCodec.encodeJob(job)))

        val legacy = """{"jobId":"$jobId","promptId":42,"title":"مشهد","savedAt":1}"""
        val decoded = SceneJobCodec.decodeJob(legacy)
        assertEquals("", decoded?.gatewayOrigin)
        // مهمة قديمة بلا عنوان: البوابة تمنع أي طلب لها
        assertEquals(0, poll({ true }, decoded?.gatewayOrigin, { origin }))
    }
}
