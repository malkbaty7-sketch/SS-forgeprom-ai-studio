package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.ConnectionHealth
import com.forgeprom.studio.core.ai.CostTier
import com.forgeprom.studio.core.ai.ProviderConnection
import com.forgeprom.studio.core.ai.ProviderProtocol
import com.forgeprom.studio.domain.EndpointPolicy
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.GlassShimmer
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.components.liquidGlass
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.launch

enum class ProviderConfigKind(
    val labelAr: String,
    val presetId: String,
    val protocol: ProviderProtocol,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val requiresKey: Boolean,
    val costTier: CostTier
) {
    GEMINI(
        "Gemini",
        "gemini",
        ProviderProtocol.GEMINI,
        "https://generativelanguage.googleapis.com",
        "gemini-2.5-pro",
        true,
        CostTier.FREE
    ),
    OPENAI(
        "OpenAI",
        "openai",
        ProviderProtocol.OPENAI_COMPAT,
        "https://api.openai.com/v1",
        "gpt-4o-mini",
        true,
        CostTier.PAID
    ),
    OLLAMA(
        "Ollama",
        "ollama_local",
        ProviderProtocol.OPENAI_COMPAT,
        "http://127.0.0.1:11434/v1",
        "qwen2.5:7b",
        false,
        CostTier.FREE
    );

    companion object {
        fun fromKey(key: String): ProviderConfigKind = when {
            key.contains("gemini", ignoreCase = true) -> GEMINI
            key.contains("ollama", ignoreCase = true) -> OLLAMA
            else -> OPENAI
        }
    }
}

@Immutable
data class ProviderConfigUiState(
    val kind: ProviderConfigKind = ProviderConfigKind.GEMINI,
    val apiKey: String = "",
    val baseUrl: String = ProviderConfigKind.GEMINI.defaultBaseUrl,
    val model: String = ProviderConfigKind.GEMINI.defaultModel,
    val availableModels: List<String> = emptyList(),
    val isTesting: Boolean = false,
    val feedback: String? = null,
    val feedbackTone: GlassNoticeTone = GlassNoticeTone.Info
)

/** نافذة إعداد مزود زجاجية مستقلة عن التخزين؛ مناسبة للمعاينة والاختبار. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderConfigSheet(
    uiState: ProviderConfigUiState,
    onDismiss: () -> Unit,
    onKindChange: (ProviderConfigKind) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onTestConnection: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.58f else 0.32f),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(30.dp),
                    tintColor = if (palette.isDark) Color(0xD9211A3D) else Color(0xF0FFFFFF),
                    blurRadius = 26.dp
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                LiquidGlassIconButton(
                    icon = Icons.Outlined.Cloud,
                    contentDescription = "إغلاق إعداد المزود",
                    onClick = onDismiss,
                    size = 40.dp,
                    tint = palette.primaryText
                )
                Column(modifier = Modifier.weight(1f)) {
                    LocalizedText(
                        text = "إعداد مزود الذكاء الاصطناعي",
                        color = palette.primaryText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LocalizedText(
                        text = "مفتاح مشفّر محلياً واختبار اتصال فوري",
                        color = palette.secondaryText,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ProviderConfigKind.entries, key = { it.name }) { kind ->
                    LiquidGlassCapsule(
                        label = kind.labelAr,
                        selected = uiState.kind == kind,
                        icon = if (kind == ProviderConfigKind.OLLAMA) Icons.Outlined.Dns else Icons.Outlined.Key,
                        onClick = { onKindChange(kind) }
                    )
                }
            }

            OutlinedTextField(
                value = uiState.apiKey,
                onValueChange = onApiKeyChange,
                label = {
                    LocalizedText(
                        if (uiState.kind.requiresKey) "مفتاح API" else "مفتاح API (اختياري للخادم المحلي)"
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = palette.secondaryText
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.baseUrl,
                onValueChange = onBaseUrlChange,
                label = { LocalizedText("عنوان API الأساسي") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.model,
                onValueChange = onModelChange,
                label = { LocalizedText("النموذج الافتراضي") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.availableModels.isNotEmpty()) {
                LocalizedText(
                    text = "نماذج متاحة من الاتصال",
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelMedium
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(uiState.availableModels.distinct().take(12), key = { it }) { model ->
                        LiquidGlassCapsule(
                            label = model,
                            selected = uiState.model == model,
                            compact = true,
                            onClick = { onModelChange(model) }
                        )
                    }
                }
            }

            if (uiState.isTesting) {
                GlassShimmer(height = 68.dp)
            }

            uiState.feedback?.let { message ->
                LiquidGlassNoticeBanner(
                    message = message,
                    tone = uiState.feedbackTone
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                LiquidGlassSecondaryButton(
                    label = if (uiState.isTesting) "جارٍ الاختبار…" else "اختبار الاتصال",
                    icon = Icons.Outlined.PlayArrow,
                    enabled = !uiState.isTesting,
                    onClick = onTestConnection,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassActionButton(
                    label = "حفظ",
                    icon = Icons.Outlined.Save,
                    enabled = !uiState.isTesting,
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                )
            }

            LocalizedText(
                text = "لن يظهر المفتاح مجدداً بعد الحفظ، ولا يُضمّن في النسخ الاحتياطي العادي.",
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

/** الغلاف المرتبط بمخزن المزودين والمفاتيح المشفّرة الحاليين. */
@Composable
fun ProviderConfigSheet(
    container: AppContainer,
    initialProvider: String,
    onDismiss: () -> Unit
) {
    val hubState by container.providerConnections.state.collectAsState()
    val toast = LocalLiquidToast.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun existingFor(kind: ProviderConfigKind): ProviderConnection? =
        hubState.connections.firstOrNull {
            it.presetId.equals(kind.presetId, ignoreCase = true) ||
                (kind == ProviderConfigKind.OLLAMA && it.presetId.equals("ollama", ignoreCase = true))
        } ?: hubState.connections.firstOrNull {
            it.protocol == kind.protocol && it.name.contains(kind.labelAr, ignoreCase = true)
        }

    var kind by remember { mutableStateOf(ProviderConfigKind.fromKey(initialProvider)) }
    var apiKey by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf(kind.defaultBaseUrl) }
    var model by remember { mutableStateOf(kind.defaultModel) }
    var availableModels by remember { mutableStateOf(emptyList<String>()) }
    var isTesting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackTone by remember { mutableStateOf(GlassNoticeTone.Info) }

    fun loadKind(next: ProviderConfigKind) {
        kind = next
        val existing = existingFor(next)
        apiKey = ""
        baseUrl = existing?.baseUrl ?: next.defaultBaseUrl
        model = existing?.defaultModel ?: next.defaultModel
        availableModels = existing?.availableModels.orEmpty()
        feedback = null
    }

    androidx.compose.runtime.LaunchedEffect(initialProvider) {
        loadKind(ProviderConfigKind.fromKey(initialProvider))
    }

    fun effectiveKey(): String = apiKey.trim().ifBlank {
        existingFor(kind)?.let { container.apiKeys.connectionKey(it.id) }.orEmpty()
    }

    fun probeConnection(): ProviderConnection {
        val existing = existingFor(kind)
        return (existing ?: ProviderConnection(
            id = "quick-${kind.name.lowercase()}",
            name = kind.labelAr,
            presetId = kind.presetId,
            protocol = kind.protocol,
            baseUrl = kind.defaultBaseUrl,
            defaultModel = kind.defaultModel,
            costTier = kind.costTier,
            requiresKey = kind.requiresKey
        )).copy(
            name = existing?.name ?: kind.labelAr,
            presetId = kind.presetId,
            protocol = kind.protocol,
            baseUrl = baseUrl.trim(),
            defaultModel = model.trim(),
            costTier = kind.costTier,
            requiresKey = kind.requiresKey,
            availableModels = availableModels
        )
    }

    fun testConnection() {
        val urlError = EndpointPolicy.validateBaseUrl(baseUrl)
        if (urlError != null) {
            feedback = urlError
            feedbackTone = GlassNoticeTone.Error
            return
        }
        if (model.isBlank()) {
            feedback = "أدخل معرّف النموذج أولاً."
            feedbackTone = GlassNoticeTone.Error
            return
        }
        val key = effectiveKey()
        if (kind.requiresKey && key.isBlank()) {
            feedback = "أدخل مفتاح API قبل اختبار الاتصال."
            feedbackTone = GlassNoticeTone.Error
            return
        }
        isTesting = true
        feedback = null
        scope.launch {
            val result = container.providerConnector.testAuthAndFetchModels(probeConnection(), key)
            availableModels = result.models
            if (model.isBlank() && result.models.isNotEmpty()) model = result.models.first()
            feedback = result.messageAr
            feedbackTone = if (result.ok) GlassNoticeTone.Success else GlassNoticeTone.Error
            existingFor(kind)?.let { existing ->
                container.providerConnections.updateHealth(
                    connectionId = existing.id,
                    health = result.health,
                    error = if (result.ok) "" else result.messageAr,
                    models = result.models.takeIf { it.isNotEmpty() }
                )
            }
            isTesting = false
        }
    }

    fun save() {
        val urlError = EndpointPolicy.validateBaseUrl(baseUrl)
        if (urlError != null) {
            feedback = urlError
            feedbackTone = GlassNoticeTone.Error
            toast.show(urlError, GlassNoticeTone.Error)
            return
        }
        if (model.isBlank()) {
            feedback = "أدخل معرّف النموذج الافتراضي."
            feedbackTone = GlassNoticeTone.Error
            return
        }
        val key = effectiveKey()
        if (kind.requiresKey && key.isBlank()) {
            feedback = "أدخل مفتاح API قبل الحفظ."
            feedbackTone = GlassNoticeTone.Error
            return
        }
        val existing = existingFor(kind)
        val newKey = when {
            apiKey.isNotBlank() -> apiKey.trim()
            existing == null && !kind.requiresKey -> ""
            else -> null
        }
        val saved = container.providerConnections.upsert(
            connection = probeConnection(),
            newApiKey = newKey
        )
        when (kind) {
            ProviderConfigKind.GEMINI -> container.apiKeys.setGeminiKey(key)
            ProviderConfigKind.OPENAI -> {
                container.apiKeys.setOpenAiKey(key)
                container.apiKeys.setOpenAiBaseUrl(baseUrl.trim())
                container.apiKeys.setOpenAiModel(model.trim())
            }
            ProviderConfigKind.OLLAMA -> Unit
        }
        toast.show("تم حفظ إعداد ${saved.name} بأمان", GlassNoticeTone.Success)
        onDismiss()
    }

    ProviderConfigSheet(
        uiState = ProviderConfigUiState(
            kind = kind,
            apiKey = apiKey,
            baseUrl = baseUrl,
            model = model,
            availableModels = availableModels,
            isTesting = isTesting,
            feedback = feedback,
            feedbackTone = feedbackTone
        ),
        onDismiss = onDismiss,
        onKindChange = ::loadKind,
        onApiKeyChange = { apiKey = it; feedback = null },
        onBaseUrlChange = { baseUrl = it; feedback = null },
        onModelChange = { model = it; feedback = null },
        onTestConnection = ::testConnection,
        onSave = ::save
    )
}
