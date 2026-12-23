package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.domain.PlatformPack
import com.forgeprom.studio.ui.components.GlassShimmer
import com.forgeprom.studio.ui.components.PrimaryActionButton
import com.forgeprom.studio.ui.components.ScreenNotice
import androidx.compose.material.icons.outlined.Widgets
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.SectionCard
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.state.GenerationViewModel

/**
 * R6/R21 — مراجعة التحليل قبل التوليد.
 * Generation is a streaming, observable UI state owned by [GenerationViewModel].
 */
@Composable
fun AnalysisScreen(
    container: AppContainer,
    viewModel: GenerationViewModel,
    onApproved: () -> Unit,
    onBackToCreate: () -> Unit = {},
    onOpenTemplates: () -> Unit = {}
) {
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    val state by viewModel.state.collectAsState()
    val draft = state.draft

    if (draft == null) {
        ScreenNotice(
            "لا توجد فكرة للتحليل. ارجع إلى شاشة التوليد وأدخل فكرة جديدة.",
            action = "تعديل الفكرة"
        ) { onBackToCreate() }
        return
    }

    var summary by remember(draft) { mutableStateOf(draft.summary) }

    LaunchedEffect(state.resultPending) {
        if (state.resultPending) {
            viewModel.consumeResultNavigation()
            onApproved()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenNotice("راجع الفهم والافتراضات وعدّلها قبل التوليد. لا يُرسل شيء للسحابة دون موافقتك.")
        RelatedLinksSection(
            links = listOf(
                QuickLink(Icons.Outlined.AutoAwesome, "تعديل الفكرة", onBackToCreate),
                QuickLink(Icons.Outlined.Widgets, "القوالب", onOpenTemplates)
            )
        )
        Text(
            "النية المكتشفة: " + draft.intent,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
        OutlinedTextField(
            value = summary,
            onValueChange = {
                summary = it
                viewModel.updateSummary(it)
            },
            label = { Text("ملخص الفكرة (قابل للتحرير)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        SectionCard("الأهداف") {
            draft.goals.forEach { Text("• $it") }
        }
        SectionCard("الميزات المكتشفة") {
            draft.features.forEach { Text("• $it") }
        }
        SectionCard("المتطلبات والقيود") {
            (draft.requirements + draft.constraints).forEach { Text("• $it") }
        }
        SectionCard("الافتراضات (معلنة — عدّلها بردّك أو تجاهلها)") {
            if (draft.assumptions.isEmpty()) Text("لا افتراضات — الوصف كافٍ")
            draft.assumptions.forEach { Text("• $it") }
        }
        if (state.contradictions.isNotEmpty()) {
            SectionCard("تنبيهات تناقض في الوصف") {
                state.contradictions.forEach { Text("• $it") }
            }
        }
        SectionCard("أسئلة مؤثرة — إجابتك تغيّر قسمًا محددًا") {
            if (state.questions.isEmpty()) Text("لا أسئلة مؤثرة — الوصف حسم النقاط الأساسية")
            state.questions.forEach { question ->
                Text(question.textAr, style = MaterialTheme.typography.titleSmall)
                Text(
                    "يؤثر في: " + question.section.labelAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                question.options.forEach { option ->
                    OutlinedButton(
                        onClick = { viewModel.answerQuestion(question, option) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(option.labelAr) }
                }
                OutlinedButton(
                    onClick = { viewModel.skipQuestion(question) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("تخطي بافتراض معلن") }
            }
        }
        SectionCard("حزمة منصة الكود (اختياري)") {
            Text(
                "ملحق قصير بقيود المنصة التي ستلصق فيها الموجّه؛ لا اتصال بالمنصة ولا تكامل رسمي.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PlatformPack.entries.forEach { pack ->
                FilterChip(
                    selected = state.platformPack == pack,
                    onClick = { viewModel.setPlatformPack(pack) },
                    label = { Text(pack.labelAr) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        val streaming = state.generation
        if (streaming is UiState.Content && streaming.refreshing) {
            Text(
                streaming.value.takeLast(500),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.generation is UiState.Loading) {
            GlassShimmer(modifier = Modifier.fillMaxWidth())
        } else {
            PrimaryActionButton(
                onClick = {
                    viewModel.updateSummary(summary)
                    viewModel.generate(settings.promptLanguage)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Text("اعتماد وتوليد البرومبت", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
