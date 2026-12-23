package com.forgeprom.studio.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.AnalysisSource
import com.forgeprom.studio.core.ai.ImageAnalysisResult
import com.forgeprom.studio.core.ai.ImagePalette
import com.forgeprom.studio.core.ai.LocalImageAnalyzer
import com.forgeprom.studio.core.ai.OcrBlock
import com.forgeprom.studio.core.ai.PaletteColor
import com.forgeprom.studio.core.ai.UiAnalysisMerger
import com.forgeprom.studio.core.ai.UiAnalysisEditor
import com.forgeprom.studio.core.ai.UiAnalysisResult
import com.forgeprom.studio.core.ai.UiElementType
import com.forgeprom.studio.core.ai.UiCodeSkeleton
import com.forgeprom.studio.core.ai.UiElement
import com.forgeprom.studio.core.ai.generationContext
import com.forgeprom.studio.core.ai.toImageAnalysisResult
import com.forgeprom.studio.core.ai.toUiAnalysis
import com.forgeprom.studio.core.registry.FeatureRegistry
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.core.util.Connectivity
import com.forgeprom.studio.ui.components.GlassElevation
import com.forgeprom.studio.ui.components.GlassShimmer
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.LiquidEmptyState
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSurface
import com.forgeprom.studio.ui.components.LiquidPillTab
import com.forgeprom.studio.ui.components.LiquidTopMenuButton
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** أوضاع عرض نتائج تحليل الصورة داخل الواجهة الزجاجية. */
enum class ImageAnalysisDisplayMode(val labelAr: String) {
    COMPREHENSIVE("تحليل شامل"),
    COLORS("الألوان"),
    ELEMENTS("العناصر"),
    TEXTS("النصوص")
}

/** حالة مستقلة لشاشة تحليل الصور؛ جاهزة للربط بأي ViewModel دون تعديل طبقة البيانات. */
@Immutable
data class ImageAnalysisUiState(
    val selectedImageUri: Uri? = null,
    val isAnalyzing: Boolean = false,
    val extractedColorsHex: List<String> = emptyList(),
    val detectedComponents: List<String> = emptyList(),
    val extractedTextSummary: String = ""
)

/**
 * شاشة تحليل الصور المستقلة بنظام Liquid Glass.
 *
 * تحافظ على التوقيع الوارد في خطة الترقية: اختيار صورة، بدء التحليل، عرض الألوان
 * والعناصر والنصوص، ثم تمرير النتيجة إلى شاشة التوليد. يمكن استخدامها مباشرة مع
 * [ImageAnalysisUiState] أو عبر الغلاف المرتبط بـ [AppContainer] أدناه.
 */
@Composable
fun ImageScreen(
    uiState: ImageAnalysisUiState,
    onPickImage: () -> Unit,
    onAnalyzeImage: () -> Unit,
    onGeneratePromptFromAnalysis: () -> Unit,
    onBack: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(ImageAnalysisDisplayMode.COMPREHENSIVE) }

    LiquidMeshBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ImageGlassTopBar(onBack = onBack, onPickImage = onPickImage)
            ImageAnalysisModeTabs(
                selected = selectedMode,
                onSelect = { selectedMode = it }
            )

            if (uiState.selectedImageUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidEmptyState(
                        title = "لا توجد لقطة شاشة بعد",
                        subtitle = "ارفع صورة لأي واجهة تطبيق لاستخراج ألوانها، عناصرها، وتحويلها إلى موجه دقيق وهيكلة Compose.",
                        ctaText = "اختيار لقطة شاشة",
                        onCtaClick = onPickImage
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "selected-image") {
                        SelectedImageGlassCard(
                            previewBitmap = null,
                            imageLabel = "لقطة الشاشة المحددة",
                            isAnalyzing = uiState.isAnalyzing,
                            onPickImage = onPickImage,
                            onAnalyzeImage = onAnalyzeImage,
                            analyzeLabel = "بدء التحليل الدقيق"
                        )
                    }

                    if (uiState.extractedColorsHex.isNotEmpty() &&
                        (selectedMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                            selectedMode == ImageAnalysisDisplayMode.COLORS)
                    ) {
                        item(key = "colors") {
                            ExtractedColorsGlassCard(colors = uiState.extractedColorsHex)
                        }
                    }

                    if (uiState.detectedComponents.isNotEmpty() &&
                        (selectedMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                            selectedMode == ImageAnalysisDisplayMode.ELEMENTS)
                    ) {
                        item(key = "components") {
                            DetectedComponentsGlassCard(components = uiState.detectedComponents)
                        }
                    }

                    if (uiState.extractedTextSummary.isNotBlank() &&
                        (selectedMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                            selectedMode == ImageAnalysisDisplayMode.TEXTS)
                    ) {
                        item(key = "texts") {
                            ExtractedTextGlassCard(text = uiState.extractedTextSummary)
                        }
                    }

                    if (uiState.extractedColorsHex.isNotEmpty() || uiState.extractedTextSummary.isNotBlank()) {
                        item(key = "generate") {
                            LiquidGlassActionButton(
                                label = "توليد الموجه وهيكلة الكود",
                                icon = Icons.Rounded.Bolt,
                                onClick = onGeneratePromptFromAnalysis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * الغلاف المرتبط ببيانات التطبيق الحالية.
 *
 * لا يغيّر ViewModels أو Room: يستخدم نفس محلل الصور وبوابة الموافقة وجلسة التوليد
 * وقاعدة البيانات، لكنه يعرضها بالتصميم الزجاجي الجديد مع معاينة الصورة الفعلية
 * ومراجعة العناصر والنصوص ونسخ هيكل Compose.
 */
@Composable
fun ImageScreen(
    container: AppContainer,
    generationViewModel: GenerationViewModel,
    onUseAnalysis: () -> Unit,
    onBack: () -> Unit = {},
    onOpenMenu: (() -> Unit)? = null,
    onCreatePrompt: () -> Unit = {},
    onOpenProjects: () -> Unit = {},
    onOpenTemplates: () -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
        lifecycle = lifecycleOwner.lifecycle
    )
    val hubState by container.providerConnections.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val toast = LocalLiquidToast.current

    var cloudMode by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var legalOnly by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ImageAnalysisResult?>(null) }
    var uiState by remember { mutableStateOf<UiAnalysisResult?>(null) }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var showCode by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedConnectionId by remember { mutableStateOf<String?>(null) }
    var displayMode by remember { mutableStateOf(ImageAnalysisDisplayMode.COMPREHENSIVE) }

    val cloudConnections = hubState.connections.filter { it.enabled }
    val activeConnection = cloudConnections.firstOrNull { it.id == selectedConnectionId }
    val activeConnectionName = activeConnection?.name ?: "Gemini"

    LaunchedEffect(imageUri) {
        val uri = imageUri
        previewBitmap = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                    var sample = 1
                    while (maxOf(opts.outWidth, opts.outHeight) / sample > 1024) sample *= 2
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(
                            it,
                            null,
                            BitmapFactory.Options().apply { inSampleSize = sample }
                        )
                    }
                }.getOrNull()
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
        result = null
        uiState = null
        selectedElementId = null
        showCode = false
        error = null
    }

    fun reportError(message: String) {
        error = message
        toast.showError(message)
    }

    fun analyzeSelectedImage() {
        error = null
        result = null
        uiState = null
        selectedElementId = null
        showCode = false
        val uri = imageUri
        if (uri == null) {
            reportError("اختر صورة أولاً")
            return
        }
        if (!legalOnly) {
            reportError("يجب الإقرار بأن الاستخدام استلهام فقط")
            return
        }
        val activeConn = cloudConnections.firstOrNull { it.id == selectedConnectionId }
        if (cloudMode && !settings.cloudConsent) {
            reportError("موافقة السحابة غير ممنوحة — فعّلها من الإعدادات أولاً (لا يُرسل شيء دون موافقة)")
            return
        }
        if (cloudMode && !Connectivity.isOnline(context)) {
            reportError("لا اتصال بالإنترنت — التحليل سحابي")
            return
        }
        if (cloudMode && activeConn == null && container.apiKeys.geminiKey().isBlank()) {
            reportError("أدخل مفتاح Gemini من الإعدادات أو اختر اتصال مزود مفعّل")
            return
        }
        if (cloudMode && activeConn != null && activeConn.requiresKey &&
            container.apiKeys.connectionKey(activeConn.id).isBlank()
        ) {
            reportError("مفتاح الاتصال (${activeConn.name}) غير مضبوط في مركز المزودين")
            return
        }

        val useCloud = cloudMode
        busy = true
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { readBoundedImage(it) }
                        ?: throw IllegalArgumentException("تعذّر قراءة الصورة")
                }
                val localRes = LocalImageAnalyzer.analyze(bytes)
                val analysis = if (useCloud) {
                    container.engines.cloudGate().getOrThrow()
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val cloudRes = if (activeConn != null) {
                        val key = container.apiKeys.connectionKey(activeConn.id)
                        container.providerConnector.analyzeImageWithConnection(
                            activeConn,
                            key,
                            activeConn.defaultModel,
                            bytes,
                            mime,
                            note
                        ).getOrThrow()
                    } else {
                        container.engines.engineById("cloud.gemini")
                            .analyzeImage(bytes, mime, note).getOrThrow()
                    }
                    val localUi = localRes.ui ?: localRes.toUiAnalysis(AnalysisSource.LOCAL, "محلي")
                    val cloudUi = cloudRes.ui ?: cloudRes.toUiAnalysis(
                        AnalysisSource.CLOUD,
                        activeConn?.name ?: "Gemini"
                    )
                    UiAnalysisMerger.merge(localUi, cloudUi).toImageAnalysisResult()
                } else {
                    localRes
                }
                result = analysis
                uiState = analysis.ui ?: analysis.toUiAnalysis(
                    if (useCloud) AnalysisSource.CLOUD else AnalysisSource.LOCAL,
                    if (useCloud) (activeConn?.name ?: "Gemini") else "محلي"
                )
                val providerLabel = activeConn?.name ?: "Gemini"
                container.logActivity(
                    "image",
                    if (useCloud) "تحليل صورة عبر $providerLabel" else "تحليل صورة محلي"
                )
                toast.showSuccess("اكتمل التحليل — ${analysis.colors.size} ألوان و${uiState?.elements?.size ?: 0} عنصراً")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportError(
                    if (e is IllegalArgumentException || e is SecurityException) {
                        e.message ?: "تعذّر تحليل الصورة."
                    } else {
                        "تعذّر تحليل الصورة. تحقّق من الملف وإعدادات المحرك."
                    }
                )
            } finally {
                busy = false
            }
        }
    }

    fun adoptAnalysis() {
        val current = result ?: return
        val effective = uiState?.toImageAnalysisResult() ?: current
        val session = container.session
        session.clear()
        session.isImageInspired = true
        session.sourceInstruction = note.ifBlank { "واجهة مستوحاة من صورة: " + effective.screenType }
        session.goal = "بناء واجهة مستوحاة من صورة (استلهام فقط)"
        session.tech = ""
        session.imageAnalysis = effective
        session.draft = com.forgeprom.studio.domain.IdeaAnalyzer.analyze(
            session.sourceInstruction + "\n" + effective.generationContext(),
            session.goal,
            session.tech
        )
        generationViewModel.loadFromSession()
        onUseAnalysis()
    }

    // v2.0 — تحرير عناصر محلي كامل؛ هيكل Compose يُعاد توليده من المعدّل.
    fun updateElementText(elementId: String, text: String) {
        val current = uiState ?: return
        val updated = UiAnalysisEditor.renameElement(current, elementId, text)
        uiState = updated
        result = updated.toImageAnalysisResult()
    }

    fun cycleElementType(elementId: String) {
        val current = uiState ?: return
        val element = current.elements.firstOrNull { it.id == elementId } ?: return
        val types = listOf(
            UiElementType.BUTTON, UiElementType.TEXT, UiElementType.HEADING,
            UiElementType.TEXT_FIELD, UiElementType.CARD, UiElementType.IMAGE,
            UiElementType.ICON, UiElementType.CHIP, UiElementType.LIST_ITEM
        )
        val next = types[(types.indexOf(element.type) + 1).mod(types.size)]
        val updated = UiAnalysisEditor.retypeElement(current, elementId, next)
        uiState = updated
        result = updated.toImageAnalysisResult()
    }

    fun addManualElement() {
        val current = uiState ?: return
        val updated = UiAnalysisEditor.addElement(current)
        uiState = updated
        result = updated.toImageAnalysisResult()
        selectedElementId = updated.elements.lastOrNull()?.id
    }

    fun deleteElement(elementId: String) {
        val current = uiState ?: return
        val updated = UiAnalysisEditor.deleteElement(current, elementId)
        uiState = updated
        result = updated.toImageAnalysisResult()
        if (selectedElementId == elementId) selectedElementId = null
    }

    LiquidMeshBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ImageGlassTopBar(onBack = onBack, onPickImage = { picker.launch("image/*") }, onOpenMenu = onOpenMenu)
            ImageAnalysisModeTabs(
                selected = displayMode,
                onSelect = { displayMode = it }
            )

            if (imageUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidEmptyState(
                        title = "لا توجد لقطة شاشة بعد",
                        subtitle = "ارفع صورة لأي واجهة تطبيق لاستخراج ألوانها، عناصرها، وتحويلها إلى موجه دقيق وهيكلة Compose.",
                        ctaText = "اختيار لقطة شاشة",
                        onCtaClick = { picker.launch("image/*") }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (busy) {
                        item(key = "analysis-loading-shimmer") {
                            GlassShimmer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp),
                                shape = RoundedCornerShape(22.dp)
                            )
                        }
                    }

                    item(key = "analysis-options") {
                        ImageAnalysisOptionsCard(
                            cloudMode = cloudMode,
                            onCloudModeChange = {
                                cloudMode = it
                                result = null
                                uiState = null
                                error = null
                            },
                            cloudConnections = cloudConnections.map { it.id to it.name },
                            selectedConnectionId = selectedConnectionId,
                            onSelectConnection = { selectedConnectionId = it },
                            legalOnly = legalOnly,
                            onLegalOnlyChange = { legalOnly = it },
                            note = note,
                            onNoteChange = { note = it },
                            busy = busy
                        )
                    }

                    item(key = "selected-image") {
                        SelectedImageGlassCard(
                            previewBitmap = previewBitmap,
                            imageLabel = "لقطة الشاشة المحددة",
                            isAnalyzing = busy,
                            onPickImage = { picker.launch("image/*") },
                            onAnalyzeImage = ::analyzeSelectedImage,
                            analyzeLabel = if (busy) {
                                "جارٍ التحليل…"
                            } else if (cloudMode) {
                                "تحليل الصورة عبر $activeConnectionName + دمج محلي"
                            } else {
                                "تحليل الصورة محليًا"
                            },
                            elements = uiState?.elements.orEmpty(),
                            selectedElementId = selectedElementId,
                            onSelectElement = { selectedElementId = it },
                            showElementBoxes = displayMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                                displayMode == ImageAnalysisDisplayMode.ELEMENTS
                        )
                    }

                    error?.let { message ->
                        item(key = "error") {
                            LiquidGlassNoticeBanner(message = message)
                        }
                    }

                    val analysis = result
                    if (analysis != null) {
                        val currentUi = uiState ?: analysis.ui
                        val palette = currentUi?.palette.orEmpty()
                        val colorHexes = if (palette.isNotEmpty()) {
                            palette.map { it.hex }
                        } else {
                            analysis.colors.values.toList()
                        }
                        val elements = currentUi?.elements.orEmpty()
                        val ocrBlocks = currentUi?.ocrBlocks.orEmpty()

                        item(key = "analysis-summary") {
                            AnalysisSummaryGlassCard(
                                analysis = analysis,
                                uiAnalysis = currentUi,
                                sourceLabel = if (cloudMode) activeConnectionName else "محلي"
                            )
                        }

                        if (colorHexes.isNotEmpty() &&
                            (displayMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                                displayMode == ImageAnalysisDisplayMode.COLORS)
                        ) {
                            item(key = "colors") {
                                if (palette.isNotEmpty()) {
                                    ExtractedPaletteGlassCard(palette = palette)
                                } else {
                                    ExtractedColorsGlassCard(colors = colorHexes)
                                }
                            }
                        }

                        if (elements.isNotEmpty() &&
                            (displayMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                                displayMode == ImageAnalysisDisplayMode.ELEMENTS)
                        ) {
                            item(key = "elements") {
                                DetectedElementsReviewCard(
                                    elements = elements,
                                    selectedElementId = selectedElementId,
                                    onSelectElement = { selectedElementId = it },
                                    onUpdateElementText = ::updateElementText,
                                    onCycleElementType = ::cycleElementType,
                                    onAddElement = ::addManualElement,
                                    onDeleteElement = ::deleteElement
                                )
                            }
                        }

                        if (ocrBlocks.isNotEmpty() &&
                            (displayMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                                displayMode == ImageAnalysisDisplayMode.TEXTS)
                        ) {
                            item(key = "ocr") {
                                ExtractedOcrGlassCard(blocks = ocrBlocks)
                            }
                        }

                        if (showCode && currentUi != null &&
                            (displayMode == ImageAnalysisDisplayMode.COMPREHENSIVE ||
                                displayMode == ImageAnalysisDisplayMode.ELEMENTS)
                        ) {
                            item(key = "compose-code") {
                                ComposeCodeGlassCard(
                                    code = UiCodeSkeleton.generate(currentUi),
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(UiCodeSkeleton.generate(currentUi)))
                                    }
                                )
                            }
                        }

                        item(key = "analysis-actions") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (currentUi != null) {
                                    LiquidGlassActionButton(
                                        label = if (showCode) "إخفاء هيكل Compose" else "معاينة هيكل Compose المقترح",
                                        icon = Icons.Rounded.Code,
                                        onClick = { showCode = !showCode },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (currentUi != null) {
                                    LiquidGlassActionButton(
                                        label = "نسخ رموز التصميم التقريبية",
                                        icon = Icons.Outlined.ContentCopy,
                                        onClick = {
                                            clipboard.setText(
                                                AnnotatedString(
                                                    UiAnalysisEditor.designTokensMarkdown(currentUi)
                                                )
                                            )
                                            toast.showSuccess("نُسخت رموز التصميم التقريبية")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                LiquidGlassActionButton(
                                    label = "اعتماد التحليل وفتح شاشة التحليل",
                                    icon = Icons.Outlined.CheckCircle,
                                    onClick = ::adoptAnalysis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item(key = "feature-status") {
                        ImageFeatureStatusCard()
                    }

                    item(key = "image-related") {
                        RelatedLinksSection(
                            links = listOf(
                                QuickLink(Icons.Outlined.AutoAwesome, "إنشاء موجه", onCreatePrompt),
                                QuickLink(Icons.Outlined.Folder, "المشاريع", onOpenProjects),
                                QuickLink(Icons.Outlined.Widgets, "القوالب", onOpenTemplates)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageGlassTopBar(
    onBack: () -> Unit,
    onPickImage: () -> Unit,
    onOpenMenu: (() -> Unit)? = null
) {
    val palette = LocalLiquidPalette.current
    val backIcon = Icons.AutoMirrored.Rounded.ArrowBack

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassIconButton(
            icon = backIcon,
            contentDescription = "رجوع",
            onClick = onBack,
            size = 44.dp,
            tint = palette.primaryText
        )
        LocalizedText(
            text = "تحليل الواجهات",
            color = palette.primaryText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassIconButton(
                icon = Icons.Rounded.AddPhotoAlternate,
                contentDescription = "اختيار صورة",
                onClick = onPickImage,
                size = 44.dp,
                tint = palette.primaryText
            )
            if (onOpenMenu != null) {
                LiquidTopMenuButton(
                    expanded = false,
                    onClick = onOpenMenu,
                    modifier = Modifier
                )
            }
        }
    }
}

@Composable
private fun ImageAnalysisModeTabs(
    selected: ImageAnalysisDisplayMode,
    onSelect: (ImageAnalysisDisplayMode) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ImageAnalysisDisplayMode.entries, key = { it.name }) { mode ->
            LiquidPillTab(
                title = mode.labelAr,
                selected = selected == mode,
                onClick = { onSelect(mode) }
            )
        }
    }
}

@Composable
private fun ImageAnalysisOptionsCard(
    cloudMode: Boolean,
    onCloudModeChange: (Boolean) -> Unit,
    cloudConnections: List<Pair<String, String>>,
    selectedConnectionId: String?,
    onSelectConnection: (String?) -> Unit,
    legalOnly: Boolean,
    onLegalOnlyChange: (Boolean) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    busy: Boolean
) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LocalizedText(
                text = "نمط التحليل",
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidPillTab(
                    title = "محلي دون اتصال",
                    selected = !cloudMode,
                    onClick = { if (!busy) onCloudModeChange(false) },
                    modifier = Modifier.weight(1f)
                )
                LiquidPillTab(
                    title = "سحابي + محلي",
                    selected = cloudMode,
                    onClick = { if (!busy) onCloudModeChange(true) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (cloudMode) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "gemini-built-in") {
                        LiquidGlassCapsule(
                            label = "Gemini (مدمج)",
                            selected = selectedConnectionId == null,
                            compact = true,
                            enabled = !busy,
                            onClick = { onSelectConnection(null) }
                        )
                    }
                    items(cloudConnections, key = { it.first }) { connection ->
                        LiquidGlassCapsule(
                            label = connection.second,
                            selected = selectedConnectionId == connection.first,
                            compact = true,
                            enabled = !busy,
                            onClick = { onSelectConnection(connection.first) }
                        )
                    }
                }
                if (cloudConnections.isEmpty()) {
                    LocalizedText(
                        text = "لا اتصالات مهيأة في مركز المزودين — يمكنك استخدام Gemini المدمج أو إضافتها من شاشة المزودين.",
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = legalOnly,
                        role = Role.Checkbox,
                        enabled = !busy,
                        onClick = { onLegalOnlyChange(!legalOnly) }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = legalOnly, onCheckedChange = null, enabled = !busy)
                Spacer(Modifier.width(4.dp))
                LocalizedText(
                    text = "ألتزم أن الاستخدام استلهام فقط ولا أنسخ تصميماً محمياً",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                enabled = !busy,
                label = { LocalizedText("ملاحظة للمحلل (اختياري)") },
                placeholder = { LocalizedText("مثال: ركّز على شريط التنقل السفلي والأزرار") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            LocalizedText(
                text = "التحليل المحلي لا يرسل الصورة. أي تحليل سحابي يتطلب موافقتك الصريحة من الإعدادات، وقبل الإرسال تُعاد ترميز الصورة وتُنقّى من بيانات EXIF (الموقع والجهاز).",
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SelectedImageGlassCard(
    previewBitmap: Bitmap?,
    imageLabel: String,
    isAnalyzing: Boolean,
    onPickImage: () -> Unit,
    onAnalyzeImage: () -> Unit,
    analyzeLabel: String,
    elements: List<UiElement> = emptyList(),
    selectedElementId: String? = null,
    onSelectElement: (String?) -> Unit = {},
    showElementBoxes: Boolean = false
) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Elevated,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LocalizedText(
                    text = imageLabel,
                    color = palette.primaryText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onPickImage, enabled = !isAnalyzing) {
                    LocalizedText("تغيير الصورة", color = palette.actionBlue)
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
            ) {
                val bitmap = previewBitmap
                if (bitmap != null) {
                    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "الصورة المرفوعة",
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(aspect.coerceIn(0.3f, 3f)),
                        contentScale = ContentScale.FillBounds
                    )
                    if (showElementBoxes) {
                        elements.forEachIndexed { index, element ->
                            if (!element.bounds.isDegenerate) {
                                val selected = selectedElementId == element.id
                                Box(
                                    modifier = Modifier
                                        .offset(
                                            x = (element.bounds.x1 / 1000f * maxWidth.value).dp,
                                            y = (element.bounds.y1 / 1000f * maxHeight.value).dp
                                        )
                                        .size(
                                            width = (element.bounds.width / 1000f * maxWidth.value).dp.coerceAtLeast(2.dp),
                                            height = (element.bounds.height / 1000f * maxHeight.value).dp.coerceAtLeast(2.dp)
                                        )
                                        .background(
                                            if (selected) palette.actionBlue.copy(alpha = 0.28f) else Color.Transparent
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) palette.activePillBg else palette.actionBlue
                                        )
                                        .clickable { onSelectElement(element.id) }
                                ) {
                                    LocalizedText(
                                        text = "${index + 1}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                if (isAnalyzing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.activePillBg)
                            Spacer(Modifier.height(10.dp))
                            LocalizedText(
                                text = "جاري استخراج التصميم بالذكاء الاصطناعي...",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            LiquidGlassActionButton(
                label = analyzeLabel,
                icon = Icons.Rounded.AutoAwesome,
                onClick = onAnalyzeImage,
                enabled = !isAnalyzing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AnalysisSummaryGlassCard(
    analysis: ImageAnalysisResult,
    uiAnalysis: UiAnalysisResult?,
    sourceLabel: String
) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LocalizedText(
                text = "ملخص التحليل",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            LocalizedText(
                text = "نوع الشاشة: ${uiAnalysis?.screenType ?: analysis.screenType}",
                color = palette.primaryText,
                style = MaterialTheme.typography.bodyMedium
            )
            LocalizedText(
                text = buildString {
                    append("المصدر: $sourceLabel")
                    uiAnalysis?.let {
                        append(" · الاتجاه: ${it.direction.name}")
                        it.isDark?.let { dark -> append(if (dark) " · نمط داكن" else " · نمط فاتح") }
                    }
                },
                color = palette.secondaryText,
                style = MaterialTheme.typography.bodySmall
            )
            LocalizedText(
                text = analysis.layout,
                color = palette.primaryText,
                style = MaterialTheme.typography.bodySmall
            )
            if (analysis.components.isNotEmpty()) {
                LocalizedText(
                    text = "المكونات: ${analysis.components.joinToString("، ")}",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (analysis.states.isNotEmpty()) {
                LocalizedText(
                    text = "الحالات: ${analysis.states.joinToString("، ")}",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (analysis.assumptions.isNotEmpty()) {
                LocalizedText(
                    text = "افتراضات: ${analysis.assumptions.joinToString("، ")}",
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val confidence = ((uiAnalysis?.confidence ?: analysis.confidence) * 100).toInt()
            LinearProgressIndicator(
                progress = { (confidence / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = palette.actionBlue,
                trackColor = palette.inactivePillBg
            )
            LocalizedText(
                text = "الثقة التقديرية: $confidence%",
                color = palette.actionBlue,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ExtractedColorsGlassCard(colors: List<String>) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LocalizedText(
                text = "لوحة الألوان المستخرجة",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(colors, key = { it }) { hex ->
                    ColorSwatch(hex = hex)
                }
            }
        }
    }
}

@Composable
private fun ExtractedPaletteGlassCard(palette: List<PaletteColor>) {
    val colors = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LocalizedText(
                text = "لوحة الألوان المستخرجة",
                color = colors.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(palette, key = { "${it.role.name}-${it.hex}" }) { swatch ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ColorSwatch(hex = swatch.hex)
                        Spacer(Modifier.height(4.dp))
                        LocalizedText(
                            text = swatch.role.labelAr,
                            color = colors.secondaryText,
                            style = MaterialTheme.typography.labelSmall
                        )
                        LocalizedText(
                            text = "${swatch.coveragePercent.toInt()}%",
                            color = colors.secondaryText,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(hex: String) {
    val palette = LocalLiquidPalette.current
    val rgb = ImagePalette.hexToRgb(hex)
    val parsed = rgb?.let { Color(it.first, it.second, it.third) } ?: palette.bentoPurple
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(parsed)
                .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
        )
        Spacer(Modifier.height(6.dp))
        LocalizedText(
            text = hex,
            color = palette.secondaryText,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun DetectedComponentsGlassCard(components: List<String>) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LocalizedText(
                text = "العناصر البصرية المكتشفة",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            components.forEach { component ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = palette.activePillBg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    LocalizedText(
                        text = component,
                        color = palette.primaryText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DetectedElementsReviewCard(
    elements: List<UiElement>,
    selectedElementId: String?,
    onSelectElement: (String?) -> Unit,
    onUpdateElementText: (String, String) -> Unit,
    onCycleElementType: (String) -> Unit,
    onAddElement: () -> Unit,
    onDeleteElement: (String) -> Unit
) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LocalizedText(
                text = "العناصر المكتشفة — اضغط للمراجعة",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            elements.forEach { element ->
                val selected = selectedElementId == element.id
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectElement(if (selected) null else element.id) },
                    shape = RoundedCornerShape(18.dp),
                    elevation = GlassElevation.UltraThin,
                    highlighted = selected,
                    accentTint = if (selected) palette.actionBlue else null,
                    blurEnabled = false,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LocalizedText(
                                text = "${element.type.labelAr} (${element.type.technicalLabel})",
                                color = palette.primaryText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            LocalizedText(
                                text = "${(element.confidence * 100).toInt()}%",
                                color = palette.actionBlue,
                                style = MaterialTheme.typography.labelSmall
                            )
                            IconButton(onClick = { onDeleteElement(element.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "حذف العنصر",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        LocalizedText(
                            text = "الموضع النسبي: [${element.bounds.x1},${element.bounds.y1}..${element.bounds.x2},${element.bounds.y2}]" +
                                (element.icon?.let { " · أيقونة: $it" } ?: ""),
                            color = palette.secondaryText,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (selected) {
                            OutlinedTextField(
                                value = element.text.orEmpty(),
                                onValueChange = { onUpdateElementText(element.id, it) },
                                label = { LocalizedText("نص العنصر") },
                                shape = RoundedCornerShape(14.dp),
                                colors = liquidGlassTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            LiquidGlassActionButton(
                                label = "تغيير نوع العنصر",
                                icon = Icons.Outlined.Edit,
                                onClick = { onCycleElementType(element.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (!element.text.isNullOrBlank()) {
                            LocalizedText(
                                text = "النص: ${element.text}",
                                color = palette.primaryText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            LiquidGlassActionButton(
                label = "إضافة عنصر يدويًا",
                icon = Icons.Rounded.AddPhotoAlternate,
                onClick = onAddElement,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ExtractedTextGlassCard(text: String) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LocalizedText(
                text = "النصوص المقروءة",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            SelectionContainer {
                LocalizedText(
                    text = text,
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ExtractedOcrGlassCard(blocks: List<OcrBlock>) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Regular,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LocalizedText(
                text = "النصوص المقروءة (${blocks.size})",
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    blocks.take(30).forEach { block ->
                        LocalizedText(
                            text = "• [${block.script.name}] ${block.text}",
                            color = palette.primaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeCodeGlassCard(
    code: String,
    onCopy: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = GlassElevation.Elevated,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LocalizedText(
                    text = "هيكل Compose المقترح",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "نسخ الهيكل",
                        tint = palette.actionBlue
                    )
                }
            }
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF161229))
                        .padding(14.dp)
                ) {
                    LocalizedText(
                        text = code,
                        color = Color(0xFFE2E8F0),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            lineHeight = 20.sp,
                            textDirection = TextDirection.Ltr
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageFeatureStatusCard() {
    val colors = LiquidGlassTheme.colors
    val feature = FeatureRegistry.byId("IMAGE.ANALYZE")
    LiquidBentoCard(
        title = feature?.name ?: "تحليل الصور",
        subtitle = feature?.statusNote.orEmpty(),
        icon = Icons.Outlined.Image,
        accentTint = colors.accentCyan,
        elevation = GlassElevation.UltraThin
    ) {
        LocalizedText(
            text = "التحليل السحابي يرسل الصورة إلى المزوّد المحدد فقط بعد موافقتك الصريحة، وبعد إعادة ترميزها وتنقيتها من بيانات EXIF (الموقع والجهاز). التحليل المحلي لا يرسل الصورة، ومخرجاته وصف تقريبي للاستلهام وليست كوداً أصلياً.",
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun readBoundedImage(input: InputStream): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(result.size() + count <= 5 * 1024 * 1024) {
            "حجم الصورة يتجاوز 5 ميبيبايت."
        }
        result.write(buffer, 0, count)
    }
    return result.toByteArray()
}
