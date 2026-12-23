package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.util.Exporter
import com.forgeprom.studio.core.util.UriText
import com.forgeprom.studio.domain.EpisodePackCodec
import com.forgeprom.studio.domain.AspectRatio
import com.forgeprom.studio.domain.CameraMove
import com.forgeprom.studio.domain.CinematicTemplates
import com.forgeprom.studio.domain.ClipDuration
import com.forgeprom.studio.domain.EraSetting
import com.forgeprom.studio.domain.SceneLight
import com.forgeprom.studio.domain.SceneMood
import com.forgeprom.studio.domain.ShotType
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.ScreenHeading
import com.forgeprom.studio.ui.components.SectionCard
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.state.CinematicPromptViewModel
import com.forgeprom.studio.ui.state.appViewModel

/**
 * R29 — شاشة صانع برومبتات الفيديو السينمائي.
 * كل شيء محلي وفوري: قوالب واختيارات منظمة وقاموس مصطلحات يقترح
 * وصفًا إنجليزيًا قابلًا للتحرير، دون ادعاء ترجمة الجمل الحرة.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinematicPromptScreen(
    container: AppContainer,
    onSaved: (Long) -> Unit,
    onOpenProjects: () -> Unit = {},
    onCreatePrompt: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
    onOpenStoryBooks: () -> Unit = {}
) {
    val viewModel: CinematicPromptViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = LocalLiquidToast.current
    val scope = rememberCoroutineScope()
    val importEpisodeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                UriText.readLimitedBytes(context, uri, EpisodePackCodec.MAX_FILE_BYTES)
            }
            if (text == null) {
                toast.showError("تعذّر قراءة ملف حزمة الحلقة أو أنه أكبر من الحد")
            } else {
                viewModel.importBoardJson(text)
            }
        }
    }

    LaunchedEffect(state.savedProjectId) {
        val projectId = state.savedProjectId ?: return@LaunchedEffect
        viewModel.consumeSavedProject()
        onSaved(projectId)
    }

    fun copy(text: String) {
        if (Exporter.copyToClipboard(context, text)) {
            toast.showSuccess("نُسخ إلى الحافظة")
        } else {
            toast.showError("تعذّر النسخ")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "cinematic-heading") {
            ScreenHeading(
                title = "صانع برومبتات الفيديو",
                subtitle = "صورة وحركة وسلبي — محليًا دون إنترنت",
                icon = Icons.Outlined.Movie
            )
        }

        item(key = "cinematic-related") {
            RelatedLinksSection(
                links = listOf(
                    QuickLink(Icons.Outlined.Folder, "المشاريع", onOpenProjects),
                    QuickLink(Icons.Outlined.AutoAwesome, "إنشاء موجه", onCreatePrompt),
                    QuickLink(Icons.Outlined.Widgets, "القوالب", onOpenTemplates),
                    QuickLink(Icons.Outlined.MenuBook, "مكتبة الكتب", onOpenStoryBooks)
                )
            )
        }

        item(key = "cinematic-templates") {
            SectionCard(title = "قوالب جاهزة", icon = Icons.Outlined.AutoAwesome) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CinematicTemplates.all.forEach { template ->
                        LiquidGlassCapsule(
                            label = template.title,
                            compact = true,
                            onClick = { viewModel.applyTemplate(template) }
                        )
                    }
                }
            }
        }

        item(key = "cinematic-idea") {
            SectionCard(title = "فكرة المشهد", icon = Icons.Outlined.Movie) {
                OutlinedTextField(
                    value = state.ideaAr,
                    onValueChange = viewModel::onIdeaChange,
                    label = { Text("اكتب فكرة المشهد بالعربية") },
                    placeholder = { Text("مثال: الملكة في قصرها تنظر إلى حدائق سد مأرب") },
                    minLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.subjectEn,
                    onValueChange = viewModel::onSubjectChange,
                    label = { Text("وصف المشهد بالإنجليزية") },
                    placeholder = { Text("يُقترح من قاموس المصطلحات — راجعه وحرّره") },
                    minLines = 2,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LiquidGlassNoticeBanner(
                    message = "راجع الوصف الإنجليزي قبل النسخ؛ التوليد المحلي يقترح مصطلحات ولا يترجم الجمل الحرة",
                    tone = GlassNoticeTone.Info
                )
                LiquidGlassSecondaryButton(
                    label = "اقتراح من القاموس",
                    onClick = viewModel::suggestSubject,
                    icon = Icons.Outlined.AutoAwesome,
                    compact = true
                )
            }
        }

        item(key = "cinematic-character") {
            SectionCard(title = "الشخصية الثابتة", icon = Icons.Outlined.Person) {
                OutlinedTextField(
                    value = state.characterNameAr,
                    onValueChange = viewModel::onCharacterNameChange,
                    label = { Text("اسم الشخصية") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.characterEn,
                    onValueChange = viewModel::onCharacterChange,
                    label = { Text("وصف الشخصية بالإنجليزية (يُدرج حرفيًا في كل برومبت)") },
                    minLines = 2,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.wardrobeEn,
                    onValueChange = viewModel::onWardrobeChange,
                    label = { Text("الملابس بالإنجليزية (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.visualReference,
                    onValueChange = viewModel::onVisualReferenceChange,
                    label = { Text("مرجع بصري وصفي (اختياري، نص فقط)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                LiquidGlassSecondaryButton(
                    label = "حفظ كبطاقة شخصية",
                    onClick = viewModel::saveCharacterCard,
                    icon = Icons.Outlined.Save,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                )
                if (state.characters.isNotEmpty()) {
                    Text(
                        "بطاقات محفوظة — اضغط للاستعمال في اللقطات",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        state.characters.forEach { card ->
                            LiquidGlassCapsule(
                                label = card.nameAr + " · v" + card.version,
                                selected = state.selectedCharacterId == card.id,
                                onClick = { viewModel.selectCharacter(card) }
                            )
                        }
                    }
                    state.characters.firstOrNull { it.id == state.selectedCharacterId }?.let { card ->
                        LiquidGlassSecondaryButton(
                            label = "حذف البطاقة المحددة",
                            onClick = { viewModel.deleteCharacterCard(card) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item(key = "cinematic-choices") {
            SectionCard(title = "الاختيارات", icon = Icons.Outlined.Tune) {
                ChoiceRow("نسبة الأبعاد", AspectRatio.entries, state.aspect, { it.label }) {
                    viewModel.onAspectChange(it)
                }
                ChoiceRow("المدة", ClipDuration.entries, state.duration, { it.label }) {
                    viewModel.onDurationChange(it)
                }
                ChoiceRow("نوع اللقطة", ShotType.entries, state.shot, { it.label }) {
                    viewModel.onShotChange(it)
                }
                ChoiceRow("حركة الكاميرا", CameraMove.entries, state.camera, { it.label }) {
                    viewModel.onCameraChange(it)
                }
                ChoiceRow("الإضاءة", SceneLight.entries, state.light, { it.label }) {
                    viewModel.onLightChange(it)
                }
                ChoiceRow("العصر والبيئة", EraSetting.entries, state.era, { it.label }) {
                    viewModel.onEraChange(it)
                }
                ChoiceRow("المزاج", SceneMood.entries, state.mood, { it.label }) {
                    viewModel.onMoodChange(it)
                }
                SwitchRow("مشهد حي متحرك", state.liveMotion, viewModel::onLiveMotionChange)
                SwitchRow("حشمة تاريخية", state.modestDress, viewModel::onModestDressChange)
                SwitchRow("بلا نص على الشاشة", state.noOnScreenText, viewModel::onNoOnScreenTextChange)
            }
        }

        item(key = "cinematic-voiceover") {
            SectionCard(title = "سطر التعليق الصوتي (اختياري)", icon = Icons.Outlined.RecordVoiceOver) {
                OutlinedTextField(
                    value = state.voiceoverAr,
                    onValueChange = viewModel::onVoiceoverChange,
                    label = { Text("يُحفظ في الحزمة للمراجعة ولا يدخل برومبت الصورة") },
                    minLines = 2,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "cinematic-board") {
            SectionCard(title = "لوحة لقطات الحلقة SH01..SH20", icon = Icons.Outlined.Movie) {
                OutlinedTextField(
                    value = state.episodeTitle,
                    onValueChange = viewModel::onEpisodeTitleChange,
                    label = { Text("عنوان الحلقة") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val total = state.boardShots.sumOf { it.duration.seconds }
                Text(
                    "اللقطات: " + state.boardShots.size + "/20 · الزمن: " + total +
                        " من " + state.targetSeconds + " ثانية" +
                        if (total == state.targetSeconds && state.boardShots.isNotEmpty()) {
                            " (مكتمل)"
                        } else {
                            " (متبقٍ " + (state.targetSeconds - total) + ")"
                        },
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(60, 120, 200, 300).forEach { target ->
                        LiquidGlassCapsule(
                            label = target.toString() + " ثانية",
                            selected = state.targetSeconds == target,
                            onClick = { viewModel.onTargetSecondsChange(target) }
                        )
                    }
                }
                LiquidGlassSecondaryButton(
                    label = "إضافة اللقطة الحالية إلى اللوحة",
                    onClick = viewModel::addCurrentShot,
                    icon = Icons.Outlined.Movie,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                )
                state.boardShots.forEachIndexed { index, shot ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "SH" + (index + 1).toString().padStart(2, '0') + " · " +
                                shot.duration.seconds + " ثوانٍ · " + shot.ideaAr.take(50),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSecondaryButton(
                                label = "رفع",
                                onClick = { viewModel.moveShot(index, -1) },
                                enabled = index > 0,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                            LiquidGlassSecondaryButton(
                                label = "خفض",
                                onClick = { viewModel.moveShot(index, 1) },
                                enabled = index < state.boardShots.lastIndex,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                            LiquidGlassSecondaryButton(
                                label = "حذف",
                                onClick = { viewModel.removeShot(index) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                state.boardMessage?.let { message ->
                    LiquidGlassNoticeBanner(message = message, tone = GlassNoticeTone.Info)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSecondaryButton(
                        label = "حفظ الحلقة",
                        onClick = viewModel::saveEpisode,
                        icon = Icons.Outlined.Save,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    LiquidGlassSecondaryButton(
                        label = "مسح اللوحة",
                        onClick = viewModel::clearBoard,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSecondaryButton(
                        label = "تصدير حزمة MD",
                        onClick = {
                            Exporter.export(
                                context, "Forgeprom-Episode", viewModel.boardMarkdown(), "md"
                            ).onSuccess { uri ->
                                Exporter.share(context, uri, "text/markdown", "مشاركة حزمة الحلقة")
                            }.onFailure { toast.showError("تعذّر التصدير؛ أعد المحاولة") }
                        },
                        icon = Icons.Outlined.Description,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    LiquidGlassSecondaryButton(
                        label = "تصدير حزمة JSON",
                        onClick = {
                            Exporter.export(
                                context, "Forgeprom-Episode", viewModel.boardJson(), "json"
                            ).onSuccess { uri ->
                                Exporter.share(context, uri, "application/json", "مشاركة حزمة الحلقة")
                            }.onFailure { toast.showError("تعذّر التصدير؛ أعد المحاولة") }
                        },
                        icon = Icons.Outlined.Share,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
                LiquidGlassSecondaryButton(
                    label = "استيراد حزمة حلقة JSON",
                    onClick = {
                        importEpisodeLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream")
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                )
                if (state.savedEpisodes.isNotEmpty()) {
                    Text(
                        "حلقات محفوظة — اضغط لتحميلها في اللوحة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.savedEpisodes.forEach { episode ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassSecondaryButton(
                                label = episode.title,
                                onClick = { viewModel.loadEpisode(episode.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                            LiquidGlassSecondaryButton(
                                label = "حذف",
                                onClick = { viewModel.deleteEpisode(episode.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "cinematic-generate") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.error?.let { error ->
                    LiquidGlassNoticeBanner(message = error, tone = GlassNoticeTone.Error)
                }
                LiquidGlassActionButton(
                    label = "ولّد الحزمة",
                    onClick = viewModel::generate,
                    icon = Icons.Outlined.AutoAwesome,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        val pack = state.pack
        if (pack != null) {
            item(key = "cinematic-image") {
                OutputCard("برومبت الصورة (EN)", pack.imagePrompt) { copy(pack.imagePrompt) }
            }
            item(key = "cinematic-motion") {
                OutputCard("برومبت حركة الفيديو (EN)", pack.motionPrompt) { copy(pack.motionPrompt) }
            }
            item(key = "cinematic-negative") {
                OutputCard("البرومبت السلبي (EN)", pack.negativePrompt) { copy(pack.negativePrompt) }
            }
            item(key = "cinematic-review") {
                OutputCard("المراجعة العربية", pack.arabicReview) { copy(pack.arabicReview) }
            }
            item(key = "cinematic-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassSecondaryButton(
                            label = "نسخ الحزمة كاملة",
                            onClick = { copy(pack.markdown) },
                            icon = Icons.Outlined.ContentCopy,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassSecondaryButton(
                            label = if (state.saving) "جارٍ الحفظ…" else "حفظ كمشروع",
                            onClick = viewModel::saveToProject,
                            icon = Icons.Outlined.Save,
                            enabled = !state.saving,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassSecondaryButton(
                            label = "تصدير MD",
                            onClick = {
                                Exporter.export(context, "Forgeprom-Cinematic", pack.markdown, "md")
                                    .onSuccess { uri ->
                                        Exporter.share(
                                            context,
                                            uri,
                                            "text/markdown",
                                            "مشاركة حزمة البرومبت السينمائي"
                                        )
                                        container.logActivity("cinematic", "تصدير حزمة برومبت سينمائي بصيغة md")
                                    }
                                    .onFailure { toast.showError("تعذّر التصدير؛ أعد المحاولة") }
                            },
                            icon = Icons.Outlined.Description,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassSecondaryButton(
                            label = "مشاركة",
                            onClick = {
                                Exporter.shareText(
                                    context,
                                    pack.markdown,
                                    "مشاركة حزمة البرومبت السينمائي"
                                )
                            },
                            icon = Icons.Outlined.Share,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEach { option ->
                LiquidGlassCapsule(
                    label = label(option),
                    selected = option == selected,
                    compact = true,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OutputCard(title: String, content: String, onCopy: () -> Unit) {
    SectionCard(title = title, icon = Icons.Outlined.Description) {
        SelectionContainer {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }
        LiquidGlassSecondaryButton(
            label = "نسخ",
            onClick = onCopy,
            icon = Icons.Outlined.ContentCopy,
            compact = true
        )
    }
}
