package com.forgeprom.studio.core.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * سياسة تنقية الصورة قبل أي إرسال سحابي — منطق نقي قابل للاختبار.
 *
 * الصورة الأصلية لا تغادر الجهاز أبداً: تُفكّ إلى بكسلات، يُثبَّت اتجاهها،
 * ثم تُعاد ترميزها من البكسلات فقط، فلا يبقى أي EXIF (موقع/جهاز/وقت)
 * أو بيانات وصفية أخرى في الناتج، ويُشتق نوع MIME من الناتج لا من الأصل.
 */
object ImageSanitizePolicy {

    /** أقصى بُعد للصورة المرسلة سحابياً؛ يكفي لتحليل واجهة ويحدّ الحجم. */
    const val MAX_DIMENSION = 2048
    const val JPEG_QUALITY = 90

    /** سقف إدخال دفاعي عند بوابة الإرسال نفسها، فوق حد القراءة في الواجهة. */
    const val MAX_INPUT_BYTES = 10 * 1024 * 1024

    enum class OutputFormat(val mime: String) {
        JPEG("image/jpeg"),
        PNG("image/png")
    }

    data class Plan(
        val sampleSize: Int,
        val outputWidth: Int,
        val outputHeight: Int,
        val format: OutputFormat
    )

    /** تحويل اتجاه EXIF إلى دوران/انعكاس يُخبز في البكسلات قبل حذف البيانات. */
    data class OrientationTransform(val rotationDegrees: Int, val flipHorizontal: Boolean)

    fun plan(width: Int, height: Int, hasAlpha: Boolean): Plan {
        require(width > 0 && height > 0) { "أبعاد صورة غير صالحة" }
        var sample = 1
        while (max(width, height) / (sample * 2) >= MAX_DIMENSION) sample *= 2
        val sampledWidth = max(1, width / sample)
        val sampledHeight = max(1, height / sample)
        val longest = max(sampledWidth, sampledHeight)
        val scale = if (longest > MAX_DIMENSION) MAX_DIMENSION.toDouble() / longest else 1.0
        return Plan(
            sampleSize = sample,
            outputWidth = max(1, (sampledWidth * scale).roundToInt()),
            outputHeight = max(1, (sampledHeight * scale).roundToInt()),
            // الشفافية تُحفظ بـPNG؛ غيرها JPEG أصغر بلا فقد مؤثر على التحليل.
            format = if (hasAlpha) OutputFormat.PNG else OutputFormat.JPEG
        )
    }

    /** قيم اتجاه EXIF القياسية 1..8؛ أي قيمة أخرى تعني بلا تحويل. */
    fun orientationTransform(exifOrientation: Int): OrientationTransform = when (exifOrientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> OrientationTransform(0, true)
        ExifInterface.ORIENTATION_ROTATE_180 -> OrientationTransform(180, false)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> OrientationTransform(180, true)
        ExifInterface.ORIENTATION_TRANSPOSE -> OrientationTransform(90, true)
        ExifInterface.ORIENTATION_ROTATE_90 -> OrientationTransform(90, false)
        ExifInterface.ORIENTATION_TRANSVERSE -> OrientationTransform(270, true)
        ExifInterface.ORIENTATION_ROTATE_270 -> OrientationTransform(270, false)
        else -> OrientationTransform(0, false)
    }
}

/** صورة منقّاة جاهزة للإرسال السحابي: بايتات معاد ترميزها ونوعها الفعلي. */
data class SanitizedImage(
    val bytes: ByteArray,
    val mime: String,
    val width: Int,
    val height: Int
) {
    override fun equals(other: Any?): Boolean =
        other is SanitizedImage && mime == other.mime && width == other.width &&
            height == other.height && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int =
        31 * (31 * (31 * bytes.contentHashCode() + mime.hashCode()) + width) + height
}

/**
 * SEC-08 — تنقية EXIF عند بوابة الإرسال السحابي للصور.
 *
 * يُستدعى من كل مسار يرسل صورة إلى مزود سحابي (Gemini وProviderConnector
 * ببروتوكولاته الثلاثة) قبل بناء الطلب. التحليل المحلي لا يمر هنا ولا يتأثر.
 * عند تعذر فك الصورة يفشل الإرسال صراحة بدل إرسال الأصل ببياناته.
 */
object CloudImageSanitizer {

    fun sanitize(original: ByteArray): SanitizedImage {
        require(original.isNotEmpty()) { "الصورة فارغة — لم يُرسل شيء" }
        require(original.size <= ImageSanitizePolicy.MAX_INPUT_BYTES) {
            "حجم الصورة يتجاوز الحد المسموح للإرسال السحابي — لم يُرسل شيء"
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "تعذّر فكّ الصورة لتنقيتها — لم يُرسل شيء"
        }
        // الاتجاه فقط يُقرأ من EXIF ليُخبز في البكسلات؛ لا تُنسخ أي وسوم أخرى.
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(original))
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        // خطة أولى بلا شفافية لحساب التصغير، ثم تُحسم الصيغة بعد فك البكسلات.
        val sizing = ImageSanitizePolicy.plan(bounds.outWidth, bounds.outHeight, hasAlpha = false)
        val decoded = BitmapFactory.decodeByteArray(
            original, 0, original.size,
            BitmapFactory.Options().apply {
                inSampleSize = sizing.sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: throw IllegalArgumentException("تعذّر فكّ الصورة لتنقيتها — لم يُرسل شيء")

        val intermediates = mutableListOf<Bitmap>()
        try {
            var bitmap = decoded
            intermediates += bitmap
            if (bitmap.width != sizing.outputWidth || bitmap.height != sizing.outputHeight) {
                bitmap = Bitmap.createScaledBitmap(
                    bitmap, sizing.outputWidth, sizing.outputHeight, true
                )
                intermediates += bitmap
            }
            val transform = ImageSanitizePolicy.orientationTransform(orientation)
            if (transform.rotationDegrees != 0 || transform.flipHorizontal) {
                val matrix = Matrix().apply {
                    if (transform.flipHorizontal) postScale(-1f, 1f)
                    if (transform.rotationDegrees != 0) {
                        postRotate(transform.rotationDegrees.toFloat())
                    }
                }
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                intermediates += bitmap
            }
            val format = ImageSanitizePolicy.plan(
                bitmap.width, bitmap.height, hasAlpha = bitmap.hasAlpha()
            ).format
            val output = ByteArrayOutputStream()
            val compressed = when (format) {
                ImageSanitizePolicy.OutputFormat.JPEG ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, ImageSanitizePolicy.JPEG_QUALITY, output)
                ImageSanitizePolicy.OutputFormat.PNG ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
            val bytes = output.toByteArray()
            require(compressed && bytes.isNotEmpty()) {
                "تعذّرت إعادة ترميز الصورة لتنقيتها — لم يُرسل شيء"
            }
            return SanitizedImage(bytes, format.mime, bitmap.width, bitmap.height)
        } finally {
            intermediates.forEach { if (!it.isRecycled) it.recycle() }
        }
    }
}
