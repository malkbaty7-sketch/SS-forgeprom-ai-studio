package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.ProviderConnection
import com.forgeprom.studio.core.ai.ProviderProtocol
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.ui.components.GlassElevation
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.GlassShimmer
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LiquidGlassSurface
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.launch

enum class PromptOutputType(
    val labelAr: String,
    val defaultGoal: String,
    val defaultTech: String
) {
    ANDROID_APP("تطبيق أندرويد", "تطبيق كامل", "Kotlin Compose"),
    WEBSITE("موقع ويب", "واجهة فقط", "Next.js"),
    SMART_PROMPT("موجه ذكي", "غير متأكد", "اقترح لي")
}

enum class PromptAdvancedOption(val labelAr: String, val instruction: String) {
    RTL("العربية RTL", "دعم العربية RTL بشكل كامل من اليمين إلى اليسار."),
    DARK_MODE("الوضع الداكن", "دعم الوضعين الفاتح والداكن بألوان متوازنة."),
    OFFLINE("يعمل دون إنترنت", "توفير سلوك محلي واضح وقابل للاستخدام دون إنترنت."),
    TESTS("اختبارات", "تضمين اختبارات وحدة وواجهة للحالات الأساسية."),
    ACCESSIBILITY("إمكانية الوصول", "الالتزام بإمكانية الوصول وأحجام اللمس والتباين."),
    MOTION("حركات ناعمة", "إضافة انتقالات وحركات خفيفة تراعي تقليل الحركة.")
}

@Immutable
data class PromptEngineOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiresCloud: Boolean = false
)

@Immutable
data class PromptBuilderUiState(
    val idea: String = "",
    val outputType: PromptOutputType = PromptOutputType.ANDROID_APP,
    val goal: String = PromptOutputType.ANDROID_APP.defaultGoal,
    val tech: String = PromptOutputType.ANDROID_APP.defaultTech,
    val engineId: String = "local.rules",
    val model: String = "القواعد المحلية",
    val modelOptions: List<String> = listOf("القواعد المحلية"),
    val advancedOptions: Set<PromptAdvancedOption> = emptySet(),
    val reviewBeforeGenerate: Boolean = true,
    val isGenerating: Boolean = false,
    val error: String? = null
)

data class PromptBuilderSeed(
    val idea: String = "",
    val goal: String = PromptOutputType.ANDROID_APP.defaultGoal,
    val tech: String = PromptOutputType.ANDROID_APP.defaultTech,
    val templateId: String? = null
)

private val builderGoals = listOf(
    "تطبيق كامل", "ميزة لتطبيق موجود", "واجهة فقط",
    "تحسين واجهة", "إصلاح خطأ", "إعادة هيكلة", "غير متأكد"
)

private val builderTechs = listOf(
    "اقترح لي", "Kotlin Compose", "Next.js", "React", "Flutter",
    "React Native", "SwiftUI", "HTML/CSS/Tailwind"
)

private val defaultEngineOptions = listOf(
    PromptEngineOption("local.rules", "المحرك المحلي القاعدي", "سريع وخاص ويعمل دون إنترنت"),
    PromptEngineOption("local.neural", "النموذج العصبي المحلي", "اختياري عند تثبيت حزمة متوافقة"),
    PromptEngineOption("cloud.gemini", "Google Gemini", "يتطلب مفتاحاً وموافقة سحابية", true),
    PromptEngineOption("cloud.openai_compat", "OpenAI / متوافق", "يتطلب مفتاحاً وموافقة سحابية", true),
    PromptEngineOption("cloud.anthropic", "Anthropic Claude", "يتطلب مفتاحاً وموافقة سحابية", true)
)

private fun defaultModelFor(container: AppContainer, engineId: String): String = when (engineId) {
    "local.neural" -> "حزمة MediaPipe المحلية"
    "cloud.gemini" -> "gemini-2.0-flash"
    "cloud.openai_compat" -> container.apiKeys.openAiModel().ifBlank { "gpt-4o-mini" }
    "cloud.anthropic" -> container.apiKeys.anthropicModel().ifBlank { "claude-3-5-haiku-latest" }
    else -> "القواعد المحلية"
}

private fun modelOptionsFor(
    container: AppContainer,
    engineId: String,
    connections: List<ProviderConnection>
): List<String> {
    val protocol = when (engineId) {
        "cloud.openai_compat" -> ProviderProtocol.OPENAI_COMPAT
        "cloud.anthropic" -> ProviderProtocol.ANTHROPIC
        else -> null
    }
    val discovered = protocol?.let { expected ->
        connections.asSequence()
            .filter { it.enabled && it.protocol == expected }
            .flatMap { sequenceOf(it.defaultModel) + it.availableModels.asSequence() }
            .filter { it.isNotBlank() }
            .toList()
    }.orEmpty()
    return (listOf(defaultModelFor(container, engineId)) + discovered).distinct().take(12)
}

/** واجهة بناء الموجه المستقلة؛ لا تعتمد على ViewModel أو Room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptBuilderScreen(
    uiState: PromptBuilderUiState,
    engineOptions: List<PromptEngineOption> = defaultEngineOptions,
    onIdeaChange: (String) -> Unit,
    onOutputTypeChange: (PromptOutputType) -> Unit,
    onGoalChange: (String) -> Unit,
    onTechChange: (String) -> Unit,
    onEngineChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onToggleAdvancedOption: (PromptAdvancedOption) -> Unit,
    onReviewBeforeGenerateChange: (Boolean) -> Unit,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    onOpenProviders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LiquidGlassTheme.colors
    LiquidMeshBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "builder-heading") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack,
                        size = 42.dp,
                        tint = palette.primaryText
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        LocalizedText(
                            text = "ابنِ موجّهك بدقة",
                            color = palette.primaryText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        LocalizedText(
                            text = "من فكرة حرة إلى موجه تنفيذي واضح",
                            color = palette.secondaryText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item(key = "idea") {
                LiquidBentoCard(
                    title = "ما الذي تريد بناءه؟",
                    subtitle = "اكتب بالفكرة الطبيعية؛ يمكنك تعديل كل التفاصيل لاحقاً",
                    icon = Icons.Outlined.AutoAwesome,
                    accentTint = palette.accentPrimary
                ) {
                    OutlinedTextField(
                        value = uiState.idea,
                        onValueChange = onIdeaChange,
                        label = { LocalizedText("صف فكرتك أو المشكلة التي تريد حلها") },
                        placeholder = { LocalizedText("مثال: أريد تطبيق أندرويد عربي لإدارة المهام يعمل دون إنترنت…") },
                        minLines = 5,
                        shape = RoundedCornerShape(18.dp),
                        colors = liquidGlassTextFieldColors(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "output-type") {
                BuilderSectionTitle("نوع المخرج", "اختر الوجهة التي سيُهيّأ لها الموجّه")
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(PromptOutputType.entries, key = { it.name }) { type ->
                        val icon = when (type) {
                            PromptOutputType.ANDROID_APP -> Icons.Outlined.PhoneAndroid
                            PromptOutputType.WEBSITE -> Icons.Outlined.Web
                            PromptOutputType.SMART_PROMPT -> Icons.Outlined.Science
                        }
                        LiquidGlassCapsule(
                            label = type.labelAr,
                            icon = icon,
                            selected = uiState.outputType == type,
                            onClick = { onOutputTypeChange(type) }
                        )
                    }
                }
            }

            item(key = "goal-tech") {
                LiquidBentoCard(
                    title = "الهدف والتقنية",
                    subtitle = "قيم افتراضية ذكية حسب نوع المخرج",
                    icon = Icons.Outlined.Tune,
                    accentTint = palette.accentCyan
                ) {
                    LocalizedText(
                        text = "نوع الطلب",
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        builderGoals.forEach { goal ->
                            LiquidGlassCapsule(
                                label = goal,
                                selected = uiState.goal == goal,
                                compact = true,
                                onClick = { onGoalChange(goal) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LocalizedText(
                        text = "التقنية المستهدفة",
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        builderTechs.forEach { tech ->
                            LiquidGlassCapsule(
                                label = tech,
                                selected = uiState.tech == tech,
                                compact = true,
                                onClick = { onTechChange(tech) }
                            )
                        }
                    }
                }
            }

            item(key = "engine") {
                LiquidBentoCard(
                    title = "نموذج التوليد",
                    subtitle = "المحرك المحلي هو الافتراضي الخاص؛ السحابة بموافقتك فقط",
                    icon = Icons.Outlined.Bolt,
                    accentTint = palette.accentGold
                ) {
                    engineOptions.forEach { option ->
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(17.dp),
                            elevation = GlassElevation.UltraThin,
                            highlighted = uiState.engineId == option.id,
                            accentTint = if (uiState.engineId == option.id) palette.actionBlue else null,
                            blurEnabled = false,
                            onClick = { onEngineChange(option.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (option.requiresCloud) Icons.Outlined.Web else Icons.Outlined.Code,
                                    contentDescription = null,
                                    tint = if (uiState.engineId == option.id) palette.actionBlue else palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    LocalizedText(
                                        text = option.title,
                                        color = palette.primaryText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LocalizedText(
                                        text = option.subtitle,
                                        color = palette.secondaryText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (uiState.engineId == option.id) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LocalizedText(
                        text = "النموذج المحدد",
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        uiState.modelOptions.forEach { model ->
                            LiquidGlassCapsule(
                                label = model,
                                selected = uiState.model == model,
                                compact = true,
                                onClick = { onModelChange(model) }
                            )
                        }
                    }
                }
            }

            item(key = "advanced") {
                LiquidBentoCard(
                    title = "خيارات متقدمة",
                    subtitle = "كبسولات تُضاف كمتطلبات واضحة إلى الموجّه",
                    icon = Icons.Outlined.Tune,
                    accentTint = palette.bentoPurple
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PromptAdvancedOption.entries.forEach { option ->
                            LiquidGlassCapsule(
                                label = option.labelAr,
                                selected = option in uiState.advancedOptions,
                                compact = true,
                                onClick = { onToggleAdvancedOption(option) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LiquidGlassCapsule(
                        label = if (uiState.reviewBeforeGenerate) "مراجعة التحليل قبل التوليد" else "توليد مباشر إلى النتيجة",
                        selected = uiState.reviewBeforeGenerate,
                        icon = Icons.Outlined.Language,
                        onClick = { onReviewBeforeGenerateChange(!uiState.reviewBeforeGenerate) }
                    )
                }
            }

            if (uiState.isGenerating) {
                item(key = "loading-shimmer") {
                    GlassShimmer(height = 92.dp)
                }
            }

            uiState.error?.let { message ->
                item(key = "error") {
                    LiquidGlassNoticeBanner(message = message, tone = GlassNoticeTone.Error)
                    Spacer(Modifier.height(8.dp))
                    LiquidGlassSecondaryButton(
                        label = "إعداد مزوّد الذكاء الاصطناعي",
                        onClick = onOpenProviders,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "generate") {
                LiquidGlassActionButton(
                    label = if (uiState.isGenerating) {
                        "جارٍ تجهيز الموجّه…"
                    } else if (uiState.reviewBeforeGenerate) {
                        "تحليل ومتابعة التوليد"
                    } else {
                        "توليد الموجّه الآن"
                    },
                    icon = Icons.Outlined.Bolt,
                    enabled = uiState.idea.isNotBlank() && !uiState.isGenerating,
                    onClick = onGenerate,
                    modifier = Modifier.fillMaxWidth()
                )
                LocalizedText(
                    text = "لن يُرسل محتوى إلى أي مزوّد سحابي دون موافقة صريحة من الإعدادات.",
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun BuilderSectionTitle(title: String, subtitle: String) {
    val palette = LocalLiquidPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LocalizedText(
            text = title,
            color = palette.primaryText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        LocalizedText(
            text = subtitle,
            color = palette.secondaryText,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/** الغلاف المرتبط بالجلسة وViewModel الحاليين دون تعديلهما. */
@Composable
fun PromptBuilderScreen(
    container: AppContainer,
    viewModel: GenerationViewModel,
    seed: PromptBuilderSeed?,
    onAnalyzed: () -> Unit,
    onGenerated: () -> Unit,
    onBack: () -> Unit,
    onOpenProviders: () -> Unit,
    onConsumeSeed: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
        lifecycle = lifecycleOwner.lifecycle
    )
    val hubState by container.providerConnections.state.collectAsStateWithLifecycle()
    val generationState by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalLiquidToast.current
    val scope = rememberCoroutineScope()

    var idea by remember { mutableStateOf("") }
    var outputType by remember { mutableStateOf(PromptOutputType.ANDROID_APP) }
    var goal by remember { mutableStateOf(PromptOutputType.ANDROID_APP.defaultGoal) }
    var tech by remember { mutableStateOf(PromptOutputType.ANDROID_APP.defaultTech) }
    var engineId by remember {
        mutableStateOf(settings.engineGeneral.takeIf { id -> defaultEngineOptions.any { it.id == id } } ?: "local.rules")
    }
    var selectedModel by remember { mutableStateOf(defaultModelFor(container, engineId)) }
    val modelOptions = remember(engineId, hubState.connections) {
        modelOptionsFor(container, engineId, hubState.connections)
    }
    var advancedOptions by remember { mutableStateOf(emptySet<PromptAdvancedOption>()) }
    var reviewBeforeGenerate by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var directGenerationRequested by remember { mutableStateOf(false) }

    val isGenerating = generationState.generation is UiState.Loading ||
        (generationState.generation as? UiState.Content)?.refreshing == true

    LaunchedEffect(engineId, hubState.connections) {
        selectedModel = defaultModelFor(container, engineId)
    }

    LaunchedEffect(seed) {
        if (seed != null) {
            idea = seed.idea
            goal = seed.goal
            tech = seed.tech
            outputType = when (seed.tech) {
                PromptOutputType.ANDROID_APP.defaultTech -> PromptOutputType.ANDROID_APP
                PromptOutputType.WEBSITE.defaultTech -> PromptOutputType.WEBSITE
                else -> PromptOutputType.SMART_PROMPT
            }
            onConsumeSeed()
        }
    }

    LaunchedEffect(Unit) {
        if (viewModel.state.value.resultPending) viewModel.consumeResultNavigation()
    }

    LaunchedEffect(generationState.resultPending) {
        if (generationState.resultPending && directGenerationRequested) {
            directGenerationRequested = false
            viewModel.consumeResultNavigation()
            onGenerated()
        }
    }

    LaunchedEffect(generationState.error) {
        generationState.error?.let { toast.showError(it) }
    }

    fun changeOutputType(next: PromptOutputType) {
        val previous = outputType
        outputType = next
        if (goal == previous.defaultGoal) goal = next.defaultGoal
        if (tech == previous.defaultTech) tech = next.defaultTech
    }

    fun hasCloudKey(id: String): Boolean = when (id) {
        "cloud.gemini" -> container.apiKeys.geminiKey().isNotBlank()
        "cloud.openai_compat" -> container.apiKeys.openAiKey().isNotBlank()
        "cloud.anthropic" -> container.apiKeys.anthropicKey().isNotBlank()
        else -> true
    }

    fun changeEngine(next: String) {
        engineId = next
        selectedModel = defaultModelFor(container, next)
        error = null
    }

    fun generate() {
        val cleanIdea = idea.trim()
        if (cleanIdea.isEmpty()) {
            error = "اكتب فكرتك أولاً."
            return
        }
        val selectedEngine = defaultEngineOptions.firstOrNull { it.id == engineId }
        if (selectedEngine?.requiresCloud == true && !settings.cloudConsent) {
            error = "المزود السحابي يحتاج موافقة صريحة من الإعدادات قبل الإرسال."
            toast.show(error.orEmpty(), GlassNoticeTone.Error)
            return
        }
        if (selectedEngine?.requiresCloud == true && !hasCloudKey(engineId)) {
            error = "لا يوجد مفتاح صالح لهذا المزود. أضفه من مركز المزودين أولاً."
            toast.show(error.orEmpty(), GlassNoticeTone.Error)
            return
        }

        error = null
        val enrichedIdea = buildString {
            append(cleanIdea)
            if (advancedOptions.isNotEmpty()) {
                append("\n\nمتطلبات إضافية مختارة:\n")
                advancedOptions.forEach { option -> append("• ").append(option.instruction).append('\n') }
            }
        }.trim()
        scope.launch {
            when (engineId) {
                "cloud.openai_compat" -> container.apiKeys.setOpenAiModel(selectedModel)
                "cloud.anthropic" -> container.apiKeys.setAnthropicModel(selectedModel)
            }
            container.settings.setEngineForTask("general", engineId)
            viewModel.analyze(enrichedIdea, goal, tech)
            if (reviewBeforeGenerate) {
                onAnalyzed()
            } else {
                directGenerationRequested = true
                viewModel.generate(settings.promptLanguage)
            }
        }
    }

    PromptBuilderScreen(
        uiState = PromptBuilderUiState(
            idea = idea,
            outputType = outputType,
            goal = goal,
            tech = tech,
            engineId = engineId,
            model = selectedModel,
            modelOptions = modelOptions,
            advancedOptions = advancedOptions,
            reviewBeforeGenerate = reviewBeforeGenerate,
            isGenerating = isGenerating,
            error = error
        ),
        onIdeaChange = { idea = it; error = null },
        onOutputTypeChange = ::changeOutputType,
        onGoalChange = { goal = it },
        onTechChange = { tech = it },
        onEngineChange = ::changeEngine,
        onModelChange = { selectedModel = it },
        onToggleAdvancedOption = { option ->
            advancedOptions = if (option in advancedOptions) advancedOptions - option else advancedOptions + option
        },
        onReviewBeforeGenerateChange = { reviewBeforeGenerate = it },
        onGenerate = ::generate,
        onBack = onBack,
        onOpenProviders = onOpenProviders
    )
}
