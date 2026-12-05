package com.forgeprom.studio.core.ai

/**
 * R25 — تسوية نتيجة التحليل المحلي مع السحابي.
 * قواعد موثقة: النوع/النص/الأيقونة من السحابي عند توفرهما، المواضع متوسط مرجح
 * بالثقة، الألوان المقاسة محلياً أولى عند التعارض الصارخ، OCR العربية من
 * السحابي واللاتينية تُدمج مع إزالة التكرار بالتداخل، والعناصر المحلية
 * الجديدة (بلا مقابل سحابي) تُبقى بثقتها الأصلية.
 */
object UiAnalysisMerger {

    fun merge(local: UiAnalysisResult, cloud: UiAnalysisResult): UiAnalysisResult {
        val mergedElements = mutableListOf<UiElement>()
        val usedLocal = mutableSetOf<Int>()
        cloud.elements.forEach { cloudEl ->
            var bestIdx = -1; var bestIou = 0f
            local.elements.forEachIndexed { idx, localEl ->
                if (idx in usedLocal) return@forEachIndexed
                val iou = cloudEl.bounds.iou(localEl.bounds)
                if (iou > bestIou) { bestIou = iou; bestIdx = idx }
            }
            if (bestIdx >= 0 && bestIou >= IOU_MATCH_THRESHOLD) {
                usedLocal += bestIdx
                val localEl = local.elements[bestIdx]
                mergedElements += mergePair(cloudEl, localEl)
            } else {
                mergedElements += cloudEl
            }
        }
        local.elements.forEachIndexed { idx, localEl ->
            if (idx !in usedLocal) mergedElements += localEl
        }

        val mergedOcr = mergeOcr(local.ocrBlocks, cloud.ocrBlocks, mergedElements)

        val palette = mergePalette(local.palette, cloud.palette)
        val confidence = mergedElements.map { it.confidence }.average().toFloat()
            .takeIf { it.isFinite() && mergedElements.isNotEmpty() }
            ?: ((local.confidence + cloud.confidence) / 2f)

        return UiAnalysisResult(
            screenType = cloud.screenType.takeIf { it.isNotBlank() && it != "غير محدد" } ?: local.screenType,
            direction = if (cloud.direction == LayoutDirection.LTR && local.direction != LayoutDirection.LTR)
                local.direction else cloud.direction,
            isDark = cloud.isDark ?: local.isDark,
            elements = mergedElements,
            ocrBlocks = mergedOcr,
            palette = palette,
            geometry = UiGeometry(
                hasStatusBar = cloud.geometry.hasStatusBar || local.geometry.hasStatusBar,
                hasBottomNav = cloud.geometry.hasBottomNav || local.geometry.hasBottomNav,
                cornerRadiusCategory = cloud.geometry.cornerRadiusCategory.ifBlank { local.geometry.cornerRadiusCategory },
                bodyTextSp = cloud.geometry.bodyTextSp ?: local.geometry.bodyTextSp,
                headingTextSp = cloud.geometry.headingTextSp ?: local.geometry.headingTextSp
            ),
            assumptions = (cloud.assumptions + local.assumptions).distinct().take(12),
            confidence = confidence.coerceIn(0f, 1f),
            source = AnalysisSource.MERGED,
            sourceLabel = "محلي + ${cloud.sourceLabel}"
        )
    }

    private fun mergePair(cloud: UiElement, local: UiElement): UiElement {
        val cw = cloud.confidence.coerceIn(0.01f, 1f)
        val lw = local.confidence.coerceIn(0.01f, 1f)
        val bounds = NormalizedBox(
            x1 = weighted(cloud.bounds.x1, local.bounds.x1, cw, lw),
            y1 = weighted(cloud.bounds.y1, local.bounds.y1, cw, lw),
            x2 = weighted(cloud.bounds.x2, local.bounds.x2, cw, lw),
            y2 = weighted(cloud.bounds.y2, local.bounds.y2, cw, lw)
        ).coerced()
        return cloud.copy(
            type = if (cloud.type == UiElementType.UNKNOWN) local.type else cloud.type,
            bounds = bounds,
            text = cloud.text?.takeIf { it.isNotBlank() } ?: local.text,
            icon = cloud.icon ?: local.icon,
            backgroundHex = cloud.backgroundHex ?: local.backgroundHex,
            contentHex = cloud.contentHex ?: local.contentHex,
            state = if (cloud.state == ElementState.NONE) local.state else cloud.state,
            confidence = maxOf(cloud.confidence, local.confidence)
        )
    }

    private fun weighted(a: Int, b: Int, wa: Float, wb: Float): Int =
        ((a * wa + b * wb) / (wa + wb)).toInt()

    private fun mergeOcr(
        local: List<OcrBlock>, cloud: List<OcrBlock>, elements: List<UiElement>
    ): List<OcrBlock> {
        val merged = mutableListOf<OcrBlock>()
        fun attach(block: OcrBlock): OcrBlock {
            val cx = block.bounds.centerX.toInt(); val cy = block.bounds.centerY.toInt()
            val owner = elements.firstOrNull { it.bounds.containsPoint(cx, cy) }
            return if (owner != null && block.elementId == null) block.copy(elementId = owner.id) else block
        }
        cloud.forEach { merged += attach(it) }
        local.forEach { localBlock ->
            val duplicate = merged.any { existing ->
                existing.bounds.iou(localBlock.bounds) > 0.5f &&
                    existing.text.trim().equals(localBlock.text.trim(), ignoreCase = true)
            }
            if (!duplicate) merged += attach(localBlock)
        }
        return merged
    }

    private fun mergePalette(local: List<PaletteColor>, cloud: List<PaletteColor>): List<PaletteColor> {
        if (local.isEmpty()) return cloud
        if (cloud.isEmpty()) return local
        // المحلي مقاس فعلياً من البكسلات: أدواره أولى، والسحابي يملأ النواقص فقط
        val localRoles = local.map { it.role }.toSet()
        return local + cloud.filter { it.role !in localRoles }
    }

    private const val IOU_MATCH_THRESHOLD = 0.30f
}
