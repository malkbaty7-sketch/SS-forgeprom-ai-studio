package com.forgeprom.studio.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SEC-08 — منطق تنقية الصورة قبل الإرسال السحابي.
 * إعادة الترميز نفسها Android (Bitmap) وتُتحقق على جهاز/CI؛ هنا تُثبَّت
 * السياسة القابلة للاختبار: التصغير، الصيغة/MIME من الناتج، والاتجاه.
 */
class ImageSanitizerTest {

    @Test
    fun `small opaque image stays same size and becomes jpeg`() {
        val plan = ImageSanitizePolicy.plan(800, 600, hasAlpha = false)
        assertEquals(1, plan.sampleSize)
        assertEquals(800, plan.outputWidth)
        assertEquals(600, plan.outputHeight)
        assertEquals(ImageSanitizePolicy.OutputFormat.JPEG, plan.format)
        assertEquals("image/jpeg", plan.format.mime)
    }

    @Test
    fun `transparent image becomes png to keep alpha`() {
        val plan = ImageSanitizePolicy.plan(800, 600, hasAlpha = true)
        assertEquals(ImageSanitizePolicy.OutputFormat.PNG, plan.format)
        assertEquals("image/png", plan.format.mime)
    }

    @Test
    fun `large image is sampled and capped at max dimension keeping aspect`() {
        val plan = ImageSanitizePolicy.plan(8192, 4096, hasAlpha = false)
        assertEquals(4, plan.sampleSize)
        assertEquals(ImageSanitizePolicy.MAX_DIMENSION, plan.outputWidth)
        assertEquals(ImageSanitizePolicy.MAX_DIMENSION / 2, plan.outputHeight)

        // أبعاد لا تقبل القسمة النظيفة على قوى الاثنين تُقاس بدقة إلى السقف
        val odd = ImageSanitizePolicy.plan(5000, 3000, hasAlpha = false)
        assertEquals(ImageSanitizePolicy.MAX_DIMENSION, odd.outputWidth)
        assertTrue(odd.outputHeight in 1228..1230)
        assertTrue(maxOf(odd.outputWidth, odd.outputHeight) <= ImageSanitizePolicy.MAX_DIMENSION)
    }

    @Test
    fun `portrait image caps height not width`() {
        val plan = ImageSanitizePolicy.plan(3000, 6000, hasAlpha = false)
        assertEquals(ImageSanitizePolicy.MAX_DIMENSION, plan.outputHeight)
        assertTrue(plan.outputWidth < plan.outputHeight)
    }

    @Test
    fun `invalid dimensions are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            ImageSanitizePolicy.plan(0, 600, hasAlpha = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ImageSanitizePolicy.plan(800, -1, hasAlpha = false)
        }
    }

    @Test
    fun `every exif orientation maps to a pixel transform`() {
        // قيم EXIF القياسية 1..8 (ORIENTATION_* في android.media.ExifInterface)
        val expected = mapOf(
            1 to (0 to false),   // NORMAL
            2 to (0 to true),    // FLIP_HORIZONTAL
            3 to (180 to false), // ROTATE_180
            4 to (180 to true),  // FLIP_VERTICAL
            5 to (90 to true),   // TRANSPOSE
            6 to (90 to false),  // ROTATE_90
            7 to (270 to true),  // TRANSVERSE
            8 to (270 to false)  // ROTATE_270
        )
        expected.forEach { (orientation, transform) ->
            val actual = ImageSanitizePolicy.orientationTransform(orientation)
            assertEquals("orientation $orientation", transform.first, actual.rotationDegrees)
            assertEquals("orientation $orientation", transform.second, actual.flipHorizontal)
        }
        // قيمة مجهولة/غير معرفة: بلا تحويل، والبيانات تُحذف على أي حال
        val unknown = ImageSanitizePolicy.orientationTransform(0)
        assertEquals(0, unknown.rotationDegrees)
        assertEquals(false, unknown.flipHorizontal)
    }

    @Test
    fun `sanitizer rejects empty and oversized input before any send`() {
        assertThrows(IllegalArgumentException::class.java) {
            CloudImageSanitizer.sanitize(ByteArray(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CloudImageSanitizer.sanitize(ByteArray(ImageSanitizePolicy.MAX_INPUT_BYTES + 1))
        }
    }
}
