package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.withTransaction
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.UiCodeSkeleton
import com.forgeprom.studio.core.backup.SimpleJson
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.data.ImageAnalysisEntity
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.util.Exporter
import com.forgeprom.studio.domain.Critique
import com.forgeprom.studio.domain.QualityChecker
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.GlassShimmer
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidTopMenuButton
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LiquidPillTab
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.ScreenNotice
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** حالة مستقلة لشاشة النتيجة؛ جاهزة للربط بأي ViewModel دون تعديل طبقة البيانات. */
@Immutable
data class ResultUiState(
    val title: String = "موجه واجهة الزجاج السائل",
    val dateLabel: String = "2026/12/06",
    val generatedPrompt: String = "",
    val composeCodeSnippet: String = "",
    val qualityScore: Int = 92,
    val qualityNotes: List<String> = emptyList(),
    val isSaved: Boolean = false
)

private enum class ResultTab(val labelAr: String) {
    PROMPT("الموجه"),
    QUALITY("فحص الجودة"),
    COMPOSE("كود Compose")
}

/**
 * شاشة النتيجة المستقلة بنظام Liquid Glass.
 *
 * التوقيع الأساسي يطابق خطة الترقية، مع معاملات اختيارية تسمح للغلاف المرتبط
 * ببيانات التطبيق بتحرير الموجّه وإظهار حالة إعادة التوليد وإضافة تفاصيل الحفظ
 * والتصدير دون فقدان أي وظيفة موجودة.
 */
@Composable
fun ResultScreen(
    uiState: ResultUiState,
    onCopyContent: (String) -> Unit,
    onSaveToProject: () -> Unit,
    onRegenerate: () -> Unit,
    onBack: () -> Unit,
    onPromptChange: ((String) -> Unit)? = null,
    isRegenerating: Boolean = false,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit = {},
    onOpenMenu: (() -> Unit)? = null
) {
    val palette = LocalLiquidPalette.current
    var selectedTab by remember { mutableStateOf(ResultTab.PROMPT) }
    val backIcon = Icons.AutoMirrored.Rounded.ArrowBack

    LiquidMeshBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "إعادة التوليد",
                        onClick = onRegenerate,
                        enabled = !isRegenerating,
                        size = 44.dp,
                        tint = palette.primaryText
                    )
                    if (onOpenMenu != null) {
                        LiquidTopMenuButton(expanded = false, onClick = onOpenMenu)
                    }
                }
            }

            if (isRegenerating) {
                GlassShimmer(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                Spacer(Modifier.height(8.dp))
                LocalizedText(
                    text = "جارٍ إعادة التوليد…",
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(12.dp))

            LocalizedText(
                text = "نتيجة التوليد",
                color = palette.primaryText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ResultTab.entries, key = { it.name }) { tab ->
                    LiquidPillTab(
                        title = tab.labelAr,
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab }
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp)
                        .shadow(20.dp, RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .background(palette.glassSurface)
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 46.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.inactivePillBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                LocalizedText(
                                    text = uiState.title,
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                LocalizedText(
                                    text = uiState.dateLabel,
                                    color = palette.secondaryText,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val textToCopy = when (selectedTab) {
                                    ResultTab.COMPOSE -> uiState.composeCodeSnippet
                                    ResultTab.QUALITY -> uiState.qualityNotes.joinToString("\n")
                                    ResultTab.PROMPT -> uiState.generatedPrompt
                                }
                                onCopyContent(textToCopy)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "نسخ",
                                tint = palette.actionBlue
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = palette.glassBorderBottom)
                    Spacer(Modifier.height(16.dp))

                    when (selectedTab) {
                        ResultTab.PROMPT -> {
                            if (onPromptChange != null) {
                                OutlinedTextField(
                                    value = uiState.generatedPrompt,
                                    onValueChange = onPromptChange,
                                    label = { LocalizedText("الموجه النهائي — قابل للتحرير") },
                                    minLines = 10,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.primaryText,
                                        unfocusedTextColor = palette.primaryText,
                                        focusedContainerColor = palette.glassSurface,
                                        unfocusedContainerColor = palette.glassSurface,
                                        focusedBorderColor = palette.actionBlue,
                                        unfocusedBorderColor = palette.glassBorderBottom,
                                        focusedLabelColor = palette.actionBlue,
                                        unfocusedLabelColor = palette.secondaryText,
                                        cursorColor = palette.actionBlue
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                SelectionContainer {
                                    LocalizedText(
                                        text = uiState.generatedPrompt.ifBlank {
                                            "صمم واجهة أندرويد بنمط الزجاج السائل (Liquid Glass) مع تدرج كحلي وبنفسجي عميق..."
                                        },
                                        color = palette.primaryText,
                                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
                                    )
                                }
                            }
                        }

                        ResultTab.QUALITY -> {
                            ResultQualityContent(
                                score = uiState.qualityScore,
                                notes = uiState.qualityNotes
                            )
                        }

                        ResultTab.COMPOSE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF161229))
                                    .padding(14.dp)
                            ) {
                                SelectionContainer {
                                    LocalizedText(
                                        text = uiState.composeCodeSnippet.ifBlank {
                                            "// كود Jetpack Compose المولد سيظهر هنا"
                                        },
                                        color = Color(0xFFE2E8F0),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 20.sp,
                                            textDirection = TextDirection.Ltr
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .height(54.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(palette.activePillBg)
                        .border(5.dp, palette.actionBlue, CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (uiState.isSaved) "تم الحفظ" else "حفظ في المشاريع"
                        ) { onSaveToProject() }
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isSaved) {
                            Icons.Rounded.BookmarkAdded
                        } else {
                            Icons.Rounded.BookmarkAdd
                        },
                        contentDescription = null,
                        tint = palette.activePillText,
                        modifier = Modifier.size(20.dp)
                    )
                    LocalizedText(
                        text = if (uiState.isSaved) "تم الحفظ" else "حفظ في المشاريع",
                        color = palette.activePillText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            footer()

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ResultQualityContent(
    score: Int,
    notes: List<String>
) {
    val palette = LocalLiquidPalette.current
    val safeScore = score.coerceIn(0, 100)
    val scoreColor = when {
        safeScore >= 85 -> Color(0xFF138A6E)
        safeScore >= 70 -> Color(0xFF9A6A00)
        else -> Color(0xFFB3261E)
    }
    val scoreBackground = when {
        safeScore >= 85 -> Color(0xFFE8F7F2)
        safeScore >= 70 -> Color(0xFFFFF4CC)
        else -> Color(0xFFFFE4E1)
    }
    val qualityLabel = when {
        safeScore >= 85 -> "جودة الموجه ممتازة"
        safeScore >= 70 -> "جودة الموجه جيدة"
        safeScore >= 50 -> "جودة الموجه تحتاج تحسيناً"
        else -> "جودة الموجّه منخفضة"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(scoreBackground),
            contentAlignment = Alignment.Center
        ) {
            LocalizedText(
                text = "$safeScore%",
                color = scoreColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            LocalizedText(
                text = qualityLabel,
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            LocalizedText(
                text = "الدرجة محسوبة من فحص الأقسام الفعلية للموجّه",
                color = palette.secondaryText,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (notes.isEmpty()) {
        Spacer(Modifier.height(14.dp))
        LocalizedText(
            text = "لا ملاحظات إضافية متاحة.",
            color = palette.secondaryText,
            style = MaterialTheme.typography.bodyMedium
        )
    } else {
        Spacer(Modifier.height(14.dp))
        notes.forEach { note ->
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = scoreColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                LocalizedText(
                    text = note,
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * الغلاف المرتبط بجلسة التوليد وقاعدة البيانات الحالية.
 *
 * يحافظ على تحرير الموجّه، الحفظ في مشروع جديد، التصدير TXT/MD/JSON، تفاصيل الفهم
 * والنقد، وإعادة التوليد عبر [GenerationViewModel] الموجود — دون أي تعديل على
 * ViewModel أو Room.
 */
@Composable
fun ResultScreen(
    container: AppContainer,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit = {},
    onRegenerate: () -> Unit = {},
    viewModel: GenerationViewModel? = null,
    onOpenMenu: (() -> Unit)? = null,
    onOpenProjects: () -> Unit = {},
    onCreateNew: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
    onOpenPromptLibrary: () -> Unit = {},
    onOpenEditor: (Long) -> Unit = {}
) {
    val session = container.session
    val draft = session.draft
    if (session.promptText.isBlank() || draft == null) {
        ScreenNotice(
            "لا توجد نتيجة لعرضها. ارجع إلى التوليد وأنشئ موجّهًا جديدًا.",
            action = "إنشاء جديد"
        ) { onCreateNew() }
        return
    }

    val context = LocalContext.current
    val toast = com.forgeprom.studio.ui.components.LocalLiquidToast.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val generationState = if (viewModel != null) {
        viewModel.state.collectAsStateWithLifecycle().value
    } else {
        null
    }
    val isRegenerating = generationState?.generation is UiState.Loading ||
        (generationState?.generation as? UiState.Content)?.refreshing == true

    var promptText by remember { mutableStateOf(session.promptText) }
    var qualityReport by remember { mutableStateOf(session.report) }
    var critique by remember { mutableStateOf(session.critique) }
    var projectName by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }
    val dateLabel = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()) }

    LaunchedEffect(generationState?.prompt, generationState?.resultPending) {
        val regenerated = generationState?.prompt
        if (!regenerated.isNullOrBlank() && regenerated != promptText) {
            promptText = regenerated
            session.promptText = regenerated
            qualityReport = session.report
            critique = session.critique
            isSaved = false
            saveError = false
        }
        if (generationState?.resultPending == true) {
            viewModel?.consumeResultNavigation()
        }
    }

    fun updatePrompt(value: String) {
        promptText = value
        session.promptText = value
        val checked = QualityChecker.check(value, draft, session.isImageInspired)
        qualityReport = checked
        session.report = checked
        val nextCritique = Critique.critique(draft, checked)
        critique = nextCritique
        session.critique = nextCritique
        isSaved = false
    }

    fun saveToProject(openEditorAfterSave: Boolean = false) {
        if (saving || promptText.isBlank()) return
        saving = true
        saveError = false
        val name = projectName.trim().ifBlank { "موجه — " + draft.summary.take(30) }
        val content = promptText
        scope.launch {
            try {
                var savedPromptId = 0L
                val projectId = container.db.withTransaction {
                    val id = container.db.projectDao().insert(
                        ProjectEntity(name = name, description = draft.summary, kind = "prompt")
                    )
                    savedPromptId = container.db.promptDao().insert(
                        PromptEntity(
                            projectId = id,
                            title = draft.summary.take(50),
                            content = content,
                            goal = session.goal,
                            tech = session.tech,
                            qualityScore = qualityReport?.score ?: 0,
                            isImageInspired = session.isImageInspired
                        )
                    )
                    session.imageAnalysis?.let { image ->
                        val ui = image.ui
                        container.db.imageAnalysisDao().insert(
                            ImageAnalysisEntity(
                                projectId = id,
                                screenType = image.screenType,
                                componentsJson = SimpleJson.stringify(image.components),
                                colorsJson = SimpleJson.stringify(image.colors),
                                layout = image.layout,
                                statesJson = SimpleJson.stringify(image.states),
                                assumptionsJson = SimpleJson.stringify(image.assumptions),
                                confidence = image.confidence,
                                elementsJson = if (ui != null) {
                                    com.forgeprom.studio.core.ai.UiAnalysisSerializer.encodeElements(ui.elements)
                                } else {
                                    "[]"
                                },
                                ocrJson = if (ui != null) {
                                    com.forgeprom.studio.core.ai.UiAnalysisSerializer.encodeOcr(ui.ocrBlocks)
                                } else {
                                    "[]"
                                },
                                paletteJson = if (ui != null) {
                                    com.forgeprom.studio.core.ai.UiAnalysisSerializer.encodePalette(ui.palette)
                                } else {
                                    "[]"
                                },
                                geometryJson = if (ui != null) {
                                    com.forgeprom.studio.core.ai.UiAnalysisSerializer.encodeGeometry(ui.geometry)
                                } else {
                                    "{}"
                                },
                                direction = ui?.direction?.name ?: "LTR",
                                isDark = ui?.isDark,
                                sourceLabel = ui?.sourceLabel.orEmpty()
                            )
                        )
                    }
                    id
                }
                container.logActivity("save", "حفظ موجه في مشروع: " + name)
                toast.showSuccess("تم الحفظ في المشروع")
                isSaved = true
                if (openEditorAfterSave && savedPromptId > 0L) onOpenEditor(savedPromptId)
                else onSaved(projectId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                saveError = true
            } finally {
                saving = false
            }
        }
    }

    val qualityNotes = buildList {
        qualityReport?.findings?.let { addAll(it) }
        critique?.suggestions?.let { addAll(it) }
    }.distinct()

    val resultState = ResultUiState(
        title = draft.summary.ifBlank { "موجه واجهة الزجاج السائل" },
        dateLabel = dateLabel,
        generatedPrompt = promptText,
        composeCodeSnippet = session.imageAnalysis?.ui?.let { UiCodeSkeleton.generate(it) }.orEmpty(),
        qualityScore = qualityReport?.score ?: 0,
        qualityNotes = qualityNotes,
        isSaved = isSaved
    )

    ResultScreen(
        uiState = resultState,
        onCopyContent = { text ->
            if (text.isNotBlank()) {
                clipboard.setText(AnnotatedString(text))
                toast.showSuccess("تم النسخ إلى الحافظة")
            }
        },
        onSaveToProject = { saveToProject() },
        onRegenerate = {
            isSaved = false
            saveError = false
            onRegenerate()
        },
        onBack = onBack,
        onPromptChange = ::updatePrompt,
        isRegenerating = isRegenerating,
        onOpenMenu = onOpenMenu,
        footer = {
            ResultWorkspaceFooter(
                draft = draft,
                critique = critique,
                projectName = projectName,
                onProjectNameChange = { projectName = it },
                saving = saving,
                saveError = saveError,
                generationError = generationState?.error,
                onExport = { format -> export(context, container, promptText, format, toast) },
                onSaveAndOpenEditor = { saveToProject(openEditorAfterSave = true) },
                relatedLinks = listOf(
                    QuickLink(Icons.Outlined.Folder, "مشاريعي", onOpenProjects),
                    QuickLink(Icons.Outlined.AutoAwesome, "إنشاء جديد", onCreateNew),
                    QuickLink(Icons.Outlined.Widgets, "القوالب", onOpenTemplates),
                    QuickLink(Icons.Outlined.History, "مكتبة الموجهات", onOpenPromptLibrary)
                )
            )
        }
    )
}

@Composable
private fun ResultWorkspaceFooter(
    draft: com.forgeprom.studio.domain.AnalysisDraft,
    critique: com.forgeprom.studio.domain.CritiqueData?,
    projectName: String,
    onProjectNameChange: (String) -> Unit,
    saving: Boolean,
    saveError: Boolean,
    generationError: String?,
    onExport: (String) -> Unit,
    onSaveAndOpenEditor: () -> Unit = {},
    relatedLinks: List<QuickLink> = emptyList()
) {
    val colors = LiquidGlassTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        generationError?.let { message ->
            LiquidGlassNoticeBanner(message = message)
        }
        if (saving) {
            LiquidGlassNoticeBanner(message = "جارٍ الحفظ في المشروع…")
        }
        if (saveError) {
            LiquidGlassNoticeBanner(message = "تعذّر الحفظ. أعد المحاولة من زر الحفظ؛ سيبقى النص كما هو.")
        }

        LiquidBentoCard(
            title = "الحفظ والتصدير",
            subtitle = "احفظ الموجّه في مشروع جديد أو صدّره بصيغة مناسبة",
            icon = Icons.Outlined.Save,
            accentTint = colors.accentSecondary
        ) {
            OutlinedTextField(
                value = projectName,
                onValueChange = onProjectNameChange,
                label = { LocalizedText("اسم مشروع لحفظ الموجّه فيه (اختياري)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassSecondaryButton(
                    label = "Markdown",
                    icon = Icons.Outlined.Download,
                    compact = true,
                    onClick = { onExport("md") },
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassSecondaryButton(
                    label = "TXT",
                    icon = Icons.Outlined.Download,
                    compact = true,
                    onClick = { onExport("txt") },
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassSecondaryButton(
                    label = "JSON",
                    icon = Icons.Outlined.Download,
                    compact = true,
                    onClick = { onExport("json") },
                    modifier = Modifier.weight(1f)
                )
            }
            LocalizedText(
                text = "التصدير بترميز UTF-8 يحافظ على العربية تماماً. JSON يتضمن البرومبت والتحليل معاً.",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        LiquidBentoCard(
            title = "تفاصيل الفهم والنقد",
            subtitle = "كل ما استند إليه التوليد وفحص الجودة",
            icon = Icons.Outlined.CheckCircle,
            accentTint = colors.accentPrimary
        ) {
            ResultDetailSection("النية", draft.intent)
            ResultDetailSection("الملخص", draft.summary)
            ResultDetailSection("الأهداف", draft.goals)
            ResultDetailSection("الميزات", draft.features)
            ResultDetailSection("المتطلبات", draft.requirements)
            ResultDetailSection("القيود", draft.constraints)
            ResultDetailSection("الافتراضات", draft.assumptions)
            ResultDetailSection("الأسئلة المفتوحة", draft.questions)
            critique?.let {
                ResultDetailSection("نقاط القوة", it.strengths)
                ResultDetailSection("النواقص", it.weaknesses)
                ResultDetailSection("المخاطر", it.risks)
                ResultDetailSection("اقتراحات التحسين", it.suggestions)
            }
        }

        RelatedLinksSection(
            links = listOf(
                QuickLink(Icons.Outlined.Edit, "حفظ وفتح في المحرر", onSaveAndOpenEditor)
            ) + relatedLinks
        )
    }
}

@Composable
private fun ResultDetailSection(
    title: String,
    text: String
) {
    if (text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        LocalizedText(
            text = title,
            color = LiquidGlassTheme.colors.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        LocalizedText(
            text = text,
            color = LiquidGlassTheme.colors.textSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ResultDetailSection(
    title: String,
    items: List<String>
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        LocalizedText(
            text = title,
            color = LiquidGlassTheme.colors.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        items.forEach { item ->
            LocalizedText(
                text = "• $item",
                color = LiquidGlassTheme.colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun export(
    context: android.content.Context,
    container: AppContainer,
    promptText: String,
    ext: String,
    toast: com.forgeprom.studio.ui.components.LiquidToastController
) {
    val draft = container.session.draft ?: run {
        toast.showError("لا توجد نتيجة للتصدير.")
        return
    }
    val draftJson = JSONObject()
        .put("intent", draft.intent)
        .put("summary", draft.summary)
        .put("goals", JSONArray(draft.goals))
        .put("features", JSONArray(draft.features))
        .put("requirements", JSONArray(draft.requirements))
        .put("constraints", JSONArray(draft.constraints))
        .put("assumptions", JSONArray(draft.assumptions))
        .put("questions", JSONArray(draft.questions))
        .toString()

    val content = when (ext) {
        "json" -> Exporter.toJson(promptText, draftJson)
        else -> promptText
    }
    val mime = when (ext) {
        "json" -> "application/json"
        "md" -> "text/markdown"
        else -> "text/plain"
    }
    val result = Exporter.export(context, "Forgeprom-Prompt", content, ext)
    result.onSuccess { uri ->
        Exporter.share(context, uri, mime, "مشاركة البرومبت")
        container.logActivity("export", "تصدير برومبت بصيغة " + ext)
    }.onFailure {
        toast.showError("فشل التصدير: " + it.message)
    }
}
