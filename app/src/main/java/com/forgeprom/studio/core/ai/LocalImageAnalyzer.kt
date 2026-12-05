package com.forgeprom.studio.core.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * محلل بصري محلي بالكامل (ML Kit مدمج + خوارزميات نقية) — لا تُرسل الصورة
 * ولا النص المقروء إلى أي مزود.
 * R22/R23: يملأ الآن التحليل المنظم: لوحة ألوان بأدوار ونسب، OCR لاتيني كامل
 * النص مع المواضع، عناصر شكلية مكتشفة بالهيورستكس، وهندسة مقدرة.
 * حدٌّ معلن: OCR المحلي لاتيني فقط (ML Kit لا يدعم العربية).
 */
internal object LocalImageAnalyzer {
    suspend fun analyze(bytes: ByteArray): ImageAnalysisResult = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "صيغة الصورة غير مدعومة." }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }))
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.65f).build())
            val labels = try { Tasks.await(labeler.process(image)).sortedByDescending { it.confidence }.take(5) }
                finally { labeler.close() }
            ensureActive()

            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val ocrBlocks = try {
                val visionText = Tasks.await(recognizer.process(image))
                visionText.textBlocks.flatMap { block ->
                    val lines = block.lines.takeIf { it.isNotEmpty() }?.let { ls ->
                        ls.map { line -> Triple(line.text, line.boundingBox, line.confidence) }
                    } ?: listOf(Triple(block.text, block.boundingBox, block.confidence))
                    lines.mapNotNull { (text, rect, conf) ->
                        val clean = text.trim()
                        if (clean.isEmpty() || rect == null) null else OcrBlock(
                            text = clean,
                            bounds = NormalizedBox(
                                x1 = rect.left * 1000 / bitmap.width,
                                y1 = rect.top * 1000 / bitmap.height,
                                x2 = rect.right * 1000 / bitmap.width,
                                y2 = rect.bottom * 1000 / bitmap.height
                            ).coerced(),
                            script = detectTextScript(clean),
                            confidence = if (conf > 0f) conf.coerceIn(0f, 1f) else 0.75f
                        )
                    }
                }
            } finally { recognizer.close() }
            ensureActive()

            // لوحة ألوان مقاسة من البكسلات (Median-Cut + أدوار)
            val sampled = samplePixels(bitmap)
            val palette = ImagePalette.assignRoles(ImagePalette.extract(sampled))

            // عناصر شكلية بالهيورستكس على شبكة مصغرة
            val shapeElements = detectShapes(bitmap)

            // ربط OCR بالعناصر الحاوية + عناصر نصية مستقلة لما تبقى
            val elements = attachOcrToElements(shapeElements, ocrBlocks)

            val positions = ocrBlocks.map { it.bounds.centerY / 1000f }
            val layout = describeTextLayout(bitmap.width, bitmap.height, positions)
            val geometry = estimateGeometry(bitmap, elements, ocrBlocks)
            val direction = if (ocrBlocks.any { it.script == TextScript.ARABIC }) LayoutDirection.RTL
                else LayoutDirection.LTR

            val ui = UiAnalysisResult(
                screenType = "غير محدد — وصف بصري محلي",
                direction = direction,
                isDark = ImagePalette.isDark(palette),
                elements = elements,
                ocrBlocks = ocrBlocks,
                palette = palette,
                geometry = geometry,
                assumptions = listOf(
                    "العناصر الشكلية تقديرية بالهيورستكس وقد تخطئ في التصنيف؛ راجعها قبل الاعتماد.",
                    "OCR المحلي لاتيني فقط ولا يدعم العربية؛ النص العربي يحتاج تحليلاً سحابياً بموافقتك الصريحة.",
                    "تسميات ML Kit تصف الصورة إجمالًا ولا تعني كشف عناصر واجهة بذاتها."
                ),
                confidence = uiConfidence(elements, labels.firstOrNull()?.confidence ?: 0f),
                source = AnalysisSource.LOCAL,
                sourceLabel = "محلي (ML Kit)"
            )

            val legacyColors = palette.associate { it.role.name.lowercase(Locale.ROOT) to it.hex }
                .ifEmpty { dominantImageColors(sampled.asSequence()).mapIndexed { i, c -> "لون ${i + 1}" to c }.toMap() }
            val components = (labels.map { it.text } + elements.map { it.type.labelAr }.distinct())
                .distinct().ifEmpty { listOf("لا توجد تسميات بصرية موثوقة") }
            ImageAnalysisResult(
                screenType = ui.screenType,
                components = components,
                colors = legacyColors,
                layout = layout + if (elements.isNotEmpty()) "؛ عناصر شكلية مكتشفة: ${elements.size}" else "",
                states = elements.mapNotNull {
                    if (it.state == ElementState.NONE) null else "${it.type.labelAr}: ${it.state.labelAr}"
                }.distinct(),
                assumptions = ui.assumptions,
                confidence = ui.confidence,
                rawText = ocrBlocks.joinToString("\n") { it.text },
                ui = ui
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun samplePixels(bitmap: Bitmap): List<Int> {
        val step = maxOf(1, maxOf(bitmap.width, bitmap.height) / 90)
        val out = ArrayList<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                out += bitmap.getPixel(x, y)
                x += step
            }
            y += step
        }
        return out
    }

    private fun detectShapes(bitmap: Bitmap): List<UiElement> {
        val targetW = 200
        val targetH = (targetW.toFloat() * bitmap.height / bitmap.width).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        return try {
            val pixels = IntArray(targetW * targetH)
            scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
            UiShapeDetector.detect(targetW, targetH, pixels)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun attachOcrToElements(
        shapes: List<UiElement>, ocr: List<OcrBlock>
    ): List<UiElement> {
        val claimed = mutableSetOf<Int>()
        val withText = shapes.map { el ->
            val inside = ocr.mapIndexedNotNull { idx, block ->
                val cx = block.bounds.centerX.toInt(); val cy = block.bounds.centerY.toInt()
                if (el.bounds.containsPoint(cx, cy)) idx else null
            }
            inside.forEach { claimed += it }
            if (inside.isEmpty()) el else el.copy(
                text = inside.map { ocr[it].text }
                    .sortedWith(compareBy({ ocr[it].bounds.y1 }, { ocr[it].bounds.x1 }))
                    .joinToString(" ").take(120)
            )
        }
        val standalone = ocr.mapIndexedNotNull { idx, block ->
            if (idx in claimed) null else UiElement(
                id = "ocr-$idx",
                type = UiElementType.TEXT,
                bounds = block.bounds,
                text = block.text,
                confidence = (block.confidence * 0.9f).coerceIn(0f, 1f)
            )
        }
        return (withText + standalone).sortedWith(
            compareBy<UiElement> { (it.bounds.centerY / 60f).toInt() }.thenBy { it.bounds.centerX }
        )
    }

    private fun estimateGeometry(
        bitmap: Bitmap, elements: List<UiElement>, ocr: List<OcrBlock>
    ): UiGeometry {
        fun bucketSp(normHeight: Int): Int? {
            if (normHeight <= 0) return null
            val screenHeightDp = 360f * bitmap.height / bitmap.width
            val textDp = normHeight / 1000f * screenHeightDp
            val sp = textDp * 0.72f
            val buckets = listOf(11, 12, 14, 16, 18, 20, 24, 28, 34)
            return buckets.minByOrNull { kotlin.math.abs(it - sp) }
        }
        val heights = ocr.map { it.bounds.height }.sorted()
        val body = heights.getOrNull(heights.size / 2)?.let { bucketSp(it) }
        val heading = heights.lastOrNull()?.let { bucketSp((it * 1.3f).toInt()) }
        return UiGeometry(
            hasStatusBar = elements.any { it.type == UiElementType.TOP_APP_BAR && it.bounds.y1 < 60 },
            hasBottomNav = elements.any { it.type == UiElementType.BOTTOM_NAVIGATION },
            cornerRadiusCategory = "",
            bodyTextSp = body,
            headingTextSp = heading
        )
    }

    private fun uiConfidence(elements: List<UiElement>, labelConfidence: Float): Float {
        if (elements.isEmpty()) return labelConfidence.coerceIn(0f, 1f)
        val avg = elements.map { it.confidence }.average().toFloat()
        return ((avg * 2 + labelConfidence) / 3f).coerceIn(0f, 1f)
    }
}

internal fun describeTextLayout(width: Int, height: Int, positions: List<Float>): String {
    val shape = when {
        width > height -> "أفقي"
        width < height -> "عمودي"
        else -> "مربع"
    }
    if (positions.isEmpty()) return "$shape؛ لم تُكتشف كتل نص لاتيني."
    val upper = positions.count { it < 1f / 3 }
    val lower = positions.count { it >= 2f / 3 }
    return "$shape؛ كتل نص لاتيني: $upper أعلى، ${positions.size - upper - lower} وسط، $lower أسفل."
}

internal fun dominantImageColors(pixels: Sequence<Int>): List<String> = pixels
    .filter { it ushr 24 >= 128 }
    .groupingBy { (it and 0x00F0F0F0) or ((it and 0x00F0F0F0) shr 4) }
    .eachCount().entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
    .take(4).map { String.format(Locale.ROOT, "#%06X", it.key) }
