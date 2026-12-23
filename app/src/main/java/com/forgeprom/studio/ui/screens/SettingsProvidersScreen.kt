package com.forgeprom.studio.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.forgeprom.studio.R
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.ai.ConnectionHealth
import com.forgeprom.studio.core.ai.CostTier
import com.forgeprom.studio.core.ai.DailyProviderUsage
import com.forgeprom.studio.core.ai.ProviderConnection
import com.forgeprom.studio.core.ai.ProviderMetrics
import com.forgeprom.studio.core.ai.ProviderPreset
import com.forgeprom.studio.core.ai.ProviderPresets
import com.forgeprom.studio.core.ai.ProviderProtocol
import com.forgeprom.studio.core.ai.ProviderRoutingPolicy
import com.forgeprom.studio.core.ai.ProviderTaskType
import com.forgeprom.studio.core.ai.ProviderHttp
import com.forgeprom.studio.domain.PrivacyReport
import com.forgeprom.studio.core.registry.FeatureRegistry
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.core.settings.LanguageStore
import com.forgeprom.studio.core.settings.PromptLanguage
import com.forgeprom.studio.domain.EndpointPolicy
import com.forgeprom.studio.ui.components.GlassElevation
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.LiquidBentoMetricTile
import com.forgeprom.studio.ui.components.LiquidBentoRow
import com.forgeprom.studio.ui.components.LiquidDialog
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassIconOrb
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LiquidGlassSectionHeader
import com.forgeprom.studio.ui.components.LiquidGlassSegment
import com.forgeprom.studio.ui.components.LiquidGlassSegmentedControl
import com.forgeprom.studio.ui.components.LiquidGlassStatusPill
import com.forgeprom.studio.ui.components.LiquidGlassSurface
import com.forgeprom.studio.ui.components.PhaseNote
import com.forgeprom.studio.ui.components.liquidGlass
import com.forgeprom.studio.ui.components.liquidGlassSwitchColors
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.theme.AppThemeMode
import com.forgeprom.studio.ui.theme.GlassStyle
import com.forgeprom.studio.ui.theme.LiquidGlassColors
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.LocalLiquidHazeState
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import com.forgeprom.studio.ui.theme.toAppThemeMode
import com.forgeprom.studio.ui.theme.toThemeMode
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** القسم النشط داخل شاشة الإعدادات ومركز المزوّدين الموحّدة. */
enum class SettingsProvidersTab {
    SETTINGS,
    PROVIDERS
}

/**
 * واجهة الإعدادات ومركز المزوّدين المستقلة بتصميم Liquid Glass المرجعي:
 * - بطاقة **المظهر والإحساس** (3 معاينات: تلقائي، فاتح، داكن + نمط الزجاج السائل/بسيط + تقليل الشفافية).
 * - بطاقة **مركز مزودي الذكاء الاصطناعي والنسخ الاحتياطي** (Gemini، OpenAI & Anthropic، Ollama، Room Backup).
 */
@Composable
fun SettingsProvidersScreen(
    themeMode: AppThemeMode,
    glassStyle: GlassStyle,
    reduceTransparency: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onGlassStyleChange: (GlassStyle) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit,
    onOpenProviderConfig: (String) -> Unit,
    onBackupClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current

    LiquidMeshBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "standalone-settings-title") {
                LocalizedText(
                    text = "الإعدادات",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .semantics { heading() }
                )
            }

            item(key = "standalone-appearance-card") {
                AppearanceAndFeelGlassCard(
                    themeMode = themeMode,
                    glassStyle = glassStyle,
                    reduceTransparency = reduceTransparency,
                    onThemeModeChange = onThemeModeChange,
                    onGlassStyleChange = onGlassStyleChange,
                    onReduceTransparencyChange = onReduceTransparencyChange
                )
            }

            item(key = "standalone-providers-card") {
                ProviderQuickHubGlassCard(
                    geminiSubtitle = "مفعّل · تحليل الصور وتوليد الموجهات",
                    openAiAnthropicSubtitle = "إدارة مفاتيح GPT و Claude",
                    ollamaSubtitle = "ربط النماذج المحلية عبر الشبكة",
                    onOpenProviderConfig = onOpenProviderConfig,
                    onBackupClick = onBackupClick
                )
            }
        }
    }
}

/** تنسيق الحد اليومي للتوكنات بشكل مقروء ومختصر. */
fun formatTokenBudget(limit: Long): String = when {
    limit <= 0L -> "بلا حد"
    limit >= 1_000_000L && limit % 1_000_000L == 0L -> "${limit / 1_000_000L}M"
    limit >= 1_000L -> "${limit / 1_000L}K"
    else -> limit.toString()
}

private fun healthTone(health: ConnectionHealth, colors: LiquidGlassColors): Pair<Color, Color> =
    when (health) {
        ConnectionHealth.HEALTHY -> colors.success to colors.successContainer
        ConnectionHealth.UNTESTED -> colors.textSecondary to colors.glassChip
        ConnectionHealth.QUOTA_EXCEEDED,
        ConnectionHealth.MODEL_UNAVAILABLE -> colors.warning to colors.warningContainer
        ConnectionHealth.AUTH_ERROR,
        ConnectionHealth.NETWORK_ERROR,
        ConnectionHealth.PROTOCOL_ERROR -> colors.danger to colors.dangerContainer
    }

private fun costTierTone(tier: CostTier, colors: LiquidGlassColors): Pair<Color, Color> =
    when (tier) {
        CostTier.FREE -> colors.success to colors.successContainer
        CostTier.PAID -> colors.warning to colors.warningContainer
        CostTier.UNKNOWN -> colors.textSecondary to colors.glassChip
    }

/**
 * شاشة موحّدة بتصميم Liquid Glass تجمع:
 * - **الإعدادات**: المظهر الحيّ، لغة الواجهة، لغة الموجّه، بوابة موافقة السحابة،
 *   مفاتيح API السريعة المشفّرة، الفوترة/الاستهلاك، تشخيص الميزات، النسخ الاحتياطي، والحساب.
 * - **مركز المزوّدين**: سياسة المساعد التلقائي، التوجيه حسب المهمة، إدارة اتصالات غير محدودة،
 *   فحص المصادقة والاختبار، مؤشرات الموثوقية والزمن، الميزانية اليومية للتوكنات،
 *   والتصدير/الاستيراد بدون مفاتيح.
 */
@Composable
fun SettingsProvidersScreen(
    container: AppContainer,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit = {},
    initialTab: SettingsProvidersTab = SettingsProvidersTab.SETTINGS,
    bottomBarClearance: Dp = 104.dp
) {
    val colors = LiquidGlassTheme.colors
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    val hubState by container.providerConnections.state.collectAsState()
    var activeTab by remember { mutableStateOf(initialTab) }
    var providerConfig by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialTab) {
        activeTab = initialTab
    }

    val enabledProviders = remember(hubState.connections) {
        hubState.connections.count { it.enabled }
    }
    val encryptedStorage = remember(container) { container.apiKeys.isEncrypted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomBarClearance
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) ترويسة الشاشة
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassIconOrb(
                icon = if (activeTab == SettingsProvidersTab.SETTINGS) Icons.Outlined.Tune else Icons.Outlined.Cloud,
                size = 44.dp,
                tint = if (activeTab == SettingsProvidersTab.SETTINGS) colors.accentPrimary else colors.accentCyan
            )
            Column(modifier = Modifier.weight(1f)) {
                LocalizedText(
                    text = if (activeTab == SettingsProvidersTab.SETTINGS) "الإعدادات" else "مزوّدو الذكاء الاصطناعي",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                LocalizedText(
                    text = "المظهر، الخصوصية، وإدارة مزوّدي التوليد",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2) لمحة بينتو سريعة لحالة الأمان والسحابة والمزوّدين
        LiquidBentoRow(spacing = 10.dp) {
            LiquidBentoMetricTile(
                icon = if (settings.cloudConsent) Icons.Outlined.Cloud else Icons.Outlined.CloudOff,
                value = if (settings.cloudConsent) "مفعّلة" else "محلي",
                label = "السحابة",
                sublabel = if (settings.cloudConsent) "بموافقتك" else "لا إرسال خارجي",
                accentColor = if (settings.cloudConsent) colors.success else colors.accentSecondary,
                onClick = { activeTab = SettingsProvidersTab.SETTINGS },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            LiquidBentoMetricTile(
                icon = Icons.Outlined.Key,
                value = "$enabledProviders/${hubState.connections.size}",
                label = "المزوّدون",
                sublabel = if (hubState.routingPolicy == ProviderRoutingPolicy.FREE_ONLY) "مجاني فقط" else "مختلط",
                accentColor = colors.accentCyan,
                onClick = { activeTab = SettingsProvidersTab.PROVIDERS },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            LiquidBentoMetricTile(
                icon = Icons.Outlined.Lock,
                value = if (encryptedStorage) "AES" else "مؤقت",
                label = "التشفير",
                sublabel = if (encryptedStorage) "مشفّر محلياً" else "ذاكرة مؤقتة",
                accentColor = if (encryptedStorage) colors.accentPrimary else colors.warning,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // 3) مفتاح التبديل الزجاجي بين الإعدادات ومركز المزوّدين
        LiquidGlassSegmentedControl(
            segments = listOf(
                LiquidGlassSegment(
                    value = SettingsProvidersTab.SETTINGS,
                    label = "الإعدادات",
                    icon = Icons.Outlined.Tune
                ),
                LiquidGlassSegment(
                    value = SettingsProvidersTab.PROVIDERS,
                    label = "مركز المزوّدين",
                    icon = Icons.Outlined.Cloud,
                    badge = hubState.connections.size.takeIf { it > 0 }?.toString()
                )
            ),
            selected = activeTab,
            onSelect = { activeTab = it }
        )

        // 4) المحتوى النشط مع انتقال زجاجي ناعم
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "settings-providers-pane"
        ) { tab ->
            when (tab) {
                SettingsProvidersTab.SETTINGS -> SettingsGlassPane(
                    container = container,
                    settings = settings,
                    onBackup = onBackup,
                    onAbout = onAbout,
                    onSignOut = onSignOut,
                    onOpenProvidersTab = { activeTab = SettingsProvidersTab.PROVIDERS },
                    onOpenProviderConfig = { providerConfig = it }
                )

                SettingsProvidersTab.PROVIDERS -> ProvidersGlassPane(
                    container = container,
                    cloudConsent = settings.cloudConsent,
                    onOpenSettingsTab = { activeTab = SettingsProvidersTab.SETTINGS }
                )
            }
        }
    }

    providerConfig?.let { provider ->
        ProviderConfigSheet(
            container = container,
            initialProvider = provider,
            onDismiss = { providerConfig = null }
        )
    }
}

@Composable
private fun SettingsGlassPane(
    container: AppContainer,
    settings: AppSettings,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit,
    onOpenProvidersTab: () -> Unit,
    onOpenProviderConfig: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val toast = com.forgeprom.studio.ui.components.LocalLiquidToast.current

    var geminiKey by remember { mutableStateOf("") }
    var openAiKey by remember { mutableStateOf("") }
    var anthropicKey by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf(container.apiKeys.openAiBaseUrl()) }
    var anthropicBaseUrl by remember { mutableStateOf(container.apiKeys.anthropicBaseUrl()) }
    var anthropicBaseUrlError by remember { mutableStateOf<String?>(null) }
    var baseUrlError by remember { mutableStateOf<String?>(null) }
    var billingRevision by remember { mutableIntStateOf(0) }
    var model by remember { mutableStateOf(container.apiKeys.openAiModel()) }
    var anthropicModel by remember { mutableStateOf(container.apiKeys.anthropicModel()) }
    var savedBanner by remember { mutableStateOf<String?>(null) }
    var showQuickKeys by remember { mutableStateOf(false) }
    var showSignOutConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        baseUrl = container.apiKeys.openAiBaseUrl()
        model = container.apiKeys.openAiModel()
        anthropicBaseUrl = container.apiKeys.anthropicBaseUrl()
        anthropicModel = container.apiKeys.anthropicModel()
    }

    val fieldColors = liquidGlassTextFieldColors()
    val fieldShape = RoundedCornerShape(16.dp)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        key(settings.cloudConsent, billingRevision) {
            GatewayInvoices(container, settings.cloudConsent)
            GatewayUsage(container, settings.cloudConsent)
        }

        // بطاقة المظهر والإحساس المرجعية (3 معاينات + راديو نمط الزجاج + مفتاح تقليل الشفافية)
        val hubSnapshot by container.providerConnections.state.collectAsState()
        val geminiConfigured = remember(hubSnapshot.connections) {
            container.apiKeys.geminiKey().isNotBlank() ||
                hubSnapshot.connections.any { it.enabled && it.protocol == ProviderProtocol.GEMINI }
        }
        val openAiOrAnthropicCount = remember(hubSnapshot.connections) {
            hubSnapshot.connections.count {
                it.enabled &&
                    (it.protocol == ProviderProtocol.OPENAI_COMPAT || it.protocol == ProviderProtocol.ANTHROPIC) &&
                    !it.presetId.equals("ollama", ignoreCase = true)
            }
        }
        val ollamaConnected = remember(hubSnapshot.connections) {
            hubSnapshot.connections.any { it.enabled && it.presetId.equals("ollama", ignoreCase = true) }
        }

        AppearanceAndFeelGlassCard(
            themeMode = settings.themeMode.toAppThemeMode(),
            glassStyle = if (settings.simpleOpaqueGlass) GlassStyle.SIMPLE_OPAQUE else GlassStyle.LIQUID_GLASS,
            reduceTransparency = settings.reduceTransparency,
            onThemeModeChange = { next ->
                scope.launch { container.settings.setThemeMode(next.toThemeMode()) }
            },
            onGlassStyleChange = { style ->
                scope.launch {
                    container.settings.setSimpleOpaqueGlass(style == GlassStyle.SIMPLE_OPAQUE)
                }
            },
            onReduceTransparencyChange = { enabled ->
                scope.launch { container.settings.setReduceTransparency(enabled) }
            }
        )

        // بطاقة الوصول السريع لمركز مزوّدي الذكاء الاصطناعي والنسخ الاحتياطي
        ProviderQuickHubGlassCard(
            geminiSubtitle = if (geminiConfigured) {
                "مفعّل · تحليل الصور وتوليد الموجهات"
            } else {
                "غير مربوط · أضف مفتاح Gemini لتحليل الصور"
            },
            openAiAnthropicSubtitle = if (
                openAiOrAnthropicCount > 0 ||
                container.apiKeys.openAiKey().isNotBlank() ||
                container.apiKeys.anthropicKey().isNotBlank()
            ) {
                "مفاتيح محفوظة مشفّرة · إدارة GPT و Claude"
            } else {
                "إدارة مفاتيح GPT و Claude"
            },
            ollamaSubtitle = if (ollamaConnected) {
                "متصل · نماذج محلية عبر الشبكة"
            } else {
                "ربط النماذج المحلية عبر الشبكة"
            },
            onOpenProviderConfig = onOpenProviderConfig,
            onBackupClick = onBackup
        )

        // لغة الواجهة
        GlassLanguageSection()

        // لغة البرومبت الناتج
        LiquidBentoCard(
            title = "لغة البرومبت الناتج",
            subtitle = "تحدّد لغة القوالب والموجّهات المُنشأة",
            icon = Icons.Outlined.Code,
            accentTint = colors.accentSecondary
        ) {
            LiquidGlassSegmentedControl(
                segments = listOf(
                    LiquidGlassSegment(PromptLanguage.AR, "عربي"),
                    LiquidGlassSegment(PromptLanguage.EN, "English"),
                    LiquidGlassSegment(PromptLanguage.DUAL, "ثنائي")
                ),
                selected = settings.promptLanguage,
                onSelect = { lang -> scope.launch { container.settings.setPromptLanguage(lang) } }
            )
        }

        // موافقة السحابة والخصوصية
        LiquidBentoCard(
            title = "موافقة السحابة",
            subtitle = if (settings.cloudConsent) "الموافقة ممنوحة صراحةً" else "وضع محلي خاص (افتراضي)",
            icon = if (settings.cloudConsent) Icons.Outlined.Cloud else Icons.Outlined.CloudOff,
            accentTint = if (settings.cloudConsent) colors.success else colors.accentCyan,
            elevation = GlassElevation.Tinted,
            highlighted = settings.cloudConsent,
            trailing = {
                Switch(
                    checked = settings.cloudConsent,
                    colors = liquidGlassSwitchColors(),
                    modifier = Modifier.semantics {
                        contentDescription = "السماح بإرسال المحتوى إلى الخدمات السحابية"
                    },
                    onCheckedChange = { granted ->
                        scope.launch {
                            container.settings.setCloudConsent(granted)
                            // SEC-02 — سحب الموافقة يلغي مهام المشهد المعلّقة فوراً.
                            if (!granted) container.pendingScenes.cancelAllJobs()
                        }
                    }
                )
            }
        ) {
            LocalizedText(
                text = "السماح بإرسال المحتوى إلى محركات سحابية",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )
            LocalizedText(
                text = "مرفوضة افتراضياً — لا يغادر أي محتوى جهازك دون موافقتك الصريحة هنا.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            LiquidGlassSecondaryButton(
                label = "إدارة مزوّدي الذكاء الاصطناعي",
                icon = Icons.Outlined.Cloud,
                compact = true,
                tint = colors.accentCyan,
                onClick = onOpenProvidersTab
            )
            // v2.0 — خصوصية حية: تُبنى من الموافقة والاتصالات الفعلية الآن،
            // وتتغير فور سحب الموافقة أو تعطيل اتصال.
            LocalizedText(
                text = "ما يغادر جهازك فعلًا الآن",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            PrivacyReport.build(
                cloudConsent = settings.cloudConsent,
                connections = hubSnapshot.connections.map { conn ->
                    PrivacyReport.ConnectionSummary(
                        name = conn.name,
                        isLocal = ProviderHttp.isLocalEndpoint(conn.baseUrl),
                        enabled = conn.enabled
                    )
                },
                hasGateway = container.apiKeys.openAiBaseUrl().isNotBlank()
            ).forEach { line ->
                LocalizedText(
                    text = (if (line.leavesDevice) "قد يغادر: " else "يبقى محليًا: ") + line.titleAr,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (line.leavesDevice) colors.warning else colors.success
                )
                LocalizedText(
                    text = line.detailAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // مفاتيح API السريعة (تُحفظ مشفّرة)
        LiquidBentoCard(
            title = "مفاتيح API (تُحفظ مشفّرة على الجهاز)",
            subtitle = "إعدادات المفاتيح المباشرة — أو استخدم «مركز المزوّدين» لاتصالات متعدّدة",
            icon = Icons.Outlined.Key,
            accentTint = colors.accentGold,
            trailing = {
                LiquidGlassCapsule(
                    label = if (showQuickKeys) "إخفاء" else "تعديل",
                    selected = showQuickKeys,
                    compact = true,
                    onClick = { showQuickKeys = !showQuickKeys }
                )
            }
        ) {
            savedBanner?.let { msg ->
                LiquidGlassNoticeBanner(
                    message = msg,
                    tone = GlassNoticeTone.Success,
                    onDismiss = { savedBanner = null }
                )
            }
            if (!showQuickKeys) {
                LocalizedText(
                    text = "لا تُعرض المفاتيح المحفوظة — اضغط «تعديل» لإدخال مفتاح جديد أو تحديث العنوان الأساسي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { LocalizedText("مفتاح Gemini") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openAiKey,
                    onValueChange = { openAiKey = it },
                    label = { LocalizedText("مفتاح OpenAI أو مزود متوافق") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anthropicKey,
                    onValueChange = { anthropicKey = it },
                    label = { LocalizedText("مفتاح Anthropic Claude") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anthropicBaseUrl,
                    onValueChange = { anthropicBaseUrl = it; anthropicBaseUrlError = null },
                    label = { LocalizedText("عنوان Anthropic الأساسي") },
                    singleLine = true,
                    isError = anthropicBaseUrlError != null,
                    supportingText = {
                        LocalizedText(anthropicBaseUrlError ?: "HTTPS إلزامي. HTTP مسموح فقط للتطوير المحلي.")
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anthropicModel,
                    onValueChange = { anthropicModel = it },
                    label = { LocalizedText("اسم نموذج Anthropic") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it; baseUrlError = null },
                    label = { LocalizedText("عنوان المزود الأساسي") },
                    singleLine = true,
                    isError = baseUrlError != null,
                    supportingText = {
                        LocalizedText(baseUrlError ?: "HTTPS إلزامي. HTTP مسموح فقط للتطوير المحلي.")
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { LocalizedText("اسم النموذج") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                LiquidGlassActionButton(
                    label = "حفظ",
                    icon = Icons.Outlined.Save,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val policyError = EndpointPolicy.validateBaseUrl(baseUrl)
                        val anthropicPolicyError = EndpointPolicy.validateBaseUrl(anthropicBaseUrl)
                        if (policyError != null) {
                            baseUrlError = policyError
                            return@LiquidGlassActionButton
                        }
                        if (anthropicPolicyError != null) {
                            anthropicBaseUrlError = anthropicPolicyError
                            return@LiquidGlassActionButton
                        }
                        baseUrlError = null
                        anthropicBaseUrlError = null
                        if (geminiKey.isNotBlank()) container.apiKeys.setGeminiKey(geminiKey.trim())
                        if (openAiKey.isNotBlank()) container.apiKeys.setOpenAiKey(openAiKey.trim())
                        if (anthropicKey.isNotBlank()) container.apiKeys.setAnthropicKey(anthropicKey.trim())
                        container.apiKeys.setOpenAiBaseUrl(baseUrl.trim())
                        container.apiKeys.setOpenAiModel(model.trim())
                        container.apiKeys.setAnthropicBaseUrl(anthropicBaseUrl.trim())
                        container.apiKeys.setAnthropicModel(anthropicModel.trim())
                        geminiKey = ""
                        openAiKey = ""
                        anthropicKey = ""
                        billingRevision++
                        savedBanner = "تم الحفظ المشفر بنجاح."
                        toast.showSuccess("تم الحفظ المشفر")
                    }
                )
                LocalizedText(
                    text = "لا تُعرض المفاتيح المحفوظة — الحقول فارغة افتراضياً. اتركها فارغة للاحتفاظ بالقيم الحالية.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        // تشخيص الميزات (سجل صادق)
        val ready = FeatureRegistry.readyCount()
        val planned = FeatureRegistry.plannedCount().coerceAtLeast(1)
        val pendingFeatures = remember { FeatureRegistry.features.filter { !it.isReady } }
        LiquidBentoCard(
            title = "تشخيص الميزات (سجل صادق)",
            subtitle = "جاهز: $ready من $planned",
            icon = Icons.Outlined.Verified,
            accentTint = colors.success,
            trailing = {
                LiquidGlassStatusPill(
                    label = "${(ready * 100) / planned}%",
                    color = colors.success,
                    containerColor = colors.successContainer
                )
            }
        ) {
            LinearProgressIndicator(
                progress = { (ready.toFloat() / planned.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = colors.success,
                trackColor = colors.divider
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassStatusPill(
                    label = if (container.apiKeys.isEncrypted) "EncryptedSharedPreferences نشط" else "تخزين مؤقت بالذاكرة",
                    color = if (container.apiKeys.isEncrypted) colors.success else colors.warning,
                    containerColor = if (container.apiKeys.isEncrypted) colors.successContainer else colors.warningContainer
                )
            }
            pendingFeatures.forEach { feature ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocalizedText(
                        text = feature.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassCapsule(label = feature.phase, compact = true)
                }
                LocalizedText(
                    text = feature.statusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        // شبكة بينتو للبيانات والحساب
        LiquidBentoRow(spacing = 10.dp) {
            LiquidBentoCard(
                title = "النسخ الاحتياطي والاستعادة",
                subtitle = "تصدير واستعادة JSON محلي",
                icon = Icons.Outlined.Download,
                accentTint = colors.accentSecondary,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = onBackup,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            LiquidBentoCard(
                title = "حول التطبيق",
                subtitle = "سجل الميزات والإصدار",
                icon = Icons.Outlined.Info,
                accentTint = colors.accentPrimary,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = onAbout,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        LiquidGlassSecondaryButton(
            label = "تسجيل الخروج",
            icon = Icons.AutoMirrored.Outlined.Logout,
            tint = colors.danger,
            onClick = { showSignOutConfirmation = true },
            modifier = Modifier.fillMaxWidth()
        )

        PhaseNote("التشفير عبر EncryptedSharedPreferences من AndroidX Security. يمكن إدارة النموذج العصبي المحلي الاختياري من شاشة المحركات.")
    }

    if (showSignOutConfirmation) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmation = false },
            containerColor = colors.glassDialog,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { LocalizedText("تسجيل الخروج؟") },
            text = {
                LocalizedText("سيظل حسابك محفوظاً على هذا الجهاز، ويمكنك تسجيل الدخول مجدداً بكلمة المرور.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirmation = false
                    onSignOut()
                }) {
                    LocalizedText("تسجيل الخروج", color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmation = false }) {
                    LocalizedText("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun AppearanceAndFeelGlassCard(
    themeMode: AppThemeMode,
    glassStyle: GlassStyle,
    reduceTransparency: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onGlassStyleChange: (GlassStyle) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(28.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LocalizedText(
            text = "المظهر والإحساس",
            color = palette.secondaryText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
        )

        // 3 معاينات للسمة: تلقائي، فاتح، داكن
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemePreviewCard(
                label = "تلقائي",
                selected = themeMode == AppThemeMode.AUTO,
                previewColor = Color(0xFF3E346E),
                onClick = { onThemeModeChange(AppThemeMode.AUTO) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                label = "فاتح",
                selected = themeMode == AppThemeMode.LIGHT,
                previewColor = Color(0xFFE9E6F7),
                onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                label = "داكن",
                selected = themeMode == AppThemeMode.DARK,
                previewColor = Color(0xFF17132B),
                onClick = { onThemeModeChange(AppThemeMode.DARK) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = palette.glassBorderBottom)

        // اختيار مظهر التطبيق: الزجاج السائل / بسيط
        GlassStyleRadioRow(
            title = "الزجاج السائل",
            subtitle = "الافتراضي · أسطح شبه شفافة",
            selected = glassStyle == GlassStyle.LIQUID_GLASS,
            onClick = { onGlassStyleChange(GlassStyle.LIQUID_GLASS) }
        )
        GlassStyleRadioRow(
            title = "بسيط",
            subtitle = "أسطح معتمة لتوفير البطارية",
            selected = glassStyle == GlassStyle.SIMPLE_OPAQUE,
            onClick = { onGlassStyleChange(GlassStyle.SIMPLE_OPAQUE) }
        )

        HorizontalDivider(color = palette.glassBorderBottom)

        // مفتاح تقليل الشفافية
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconBadge(Icons.Rounded.Contrast, Color(0xFF3B82F6))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                LocalizedText(
                    text = "تقليل الشفافية",
                    color = palette.primaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LocalizedText(
                    text = "يصبح الزجاج والأشرطة العائمة معتمة لوضوح أعلى",
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
                )
            }
            Switch(
                checked = reduceTransparency,
                colors = liquidGlassSwitchColors(),
                modifier = Modifier.semantics { contentDescription = "تقليل الشفافية" },
                onCheckedChange = onReduceTransparencyChange
            )
        }
    }
}

@Composable
private fun ProviderQuickHubGlassCard(
    geminiSubtitle: String,
    openAiAnthropicSubtitle: String,
    ollamaSubtitle: String,
    onOpenProviderConfig: (String) -> Unit,
    onBackupClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(28.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LocalizedText(
            text = "مركز مزودي الذكاء الاصطناعي",
            color = palette.secondaryText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
        )

        SettingsNavigationRow(
            title = "Google Gemini API",
            subtitle = geminiSubtitle,
            icon = Icons.Rounded.AutoAwesome,
            badgeColor = Color(0xFF4F6EF7),
            onClick = { onOpenProviderConfig("Gemini") }
        )
        SettingsNavigationRow(
            title = "OpenAI & Anthropic",
            subtitle = openAiAnthropicSubtitle,
            icon = Icons.Rounded.Key,
            badgeColor = Color(0xFF14B8A6),
            onClick = { onOpenProviderConfig("OpenAI_Anthropic") }
        )
        SettingsNavigationRow(
            title = "Ollama (محلي)",
            subtitle = ollamaSubtitle,
            icon = Icons.Rounded.Dns,
            badgeColor = Color(0xFFF59E0B),
            onClick = { onOpenProviderConfig("Ollama") }
        )
        HorizontalDivider(color = palette.glassBorderBottom)
        SettingsNavigationRow(
            title = "النسخ الاحتياطي والاستعادة",
            subtitle = "تصدير قاعدة بيانات المشاريع (Room)",
            icon = Icons.Rounded.CloudSync,
            badgeColor = Color(0xFF22C55E),
            onClick = onBackupClick
        )
    }
}

@Composable
private fun ThemePreviewCard(
    label: String,
    selected: Boolean,
    previewColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidPalette.current
    Column(
        modifier = modifier
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(previewColor)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) palette.actionBlue else palette.glassBorderBottom,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(8.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomStart)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LocalizedText(
            text = label,
            color = if (selected) palette.primaryText else palette.secondaryText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun GlassStyleRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.actionBlue,
                unselectedColor = palette.secondaryText
            )
        )
        Spacer(Modifier.width(8.dp))
        Column {
            LocalizedText(
                text = title,
                color = palette.primaryText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold
            )
            LocalizedText(
                text = subtitle,
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
            )
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, badgeColor)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            LocalizedText(
                text = title,
                color = palette.primaryText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold
            )
            LocalizedText(
                text = subtitle,
                color = palette.secondaryText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.secondaryText
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun GlassLanguageSection() {
    val colors = LiquidGlassTheme.colors
    val context = LocalContext.current
    val store = remember { LanguageStore(context) }
    var current by remember { mutableStateOf(store.current()) }

    LiquidBentoCard(
        title = stringResource(R.string.ui_language),
        icon = Icons.Outlined.Translate,
        accentTint = colors.accentCyan
    ) {
        LiquidGlassSegmentedControl(
            segments = listOf(
                LiquidGlassSegment(LanguageStore.AR, stringResource(R.string.language_arabic)),
                LiquidGlassSegment(LanguageStore.EN, stringResource(R.string.language_english))
            ),
            selected = current,
            onSelect = { code ->
                if (current != code) {
                    store.set(code)
                    current = code
                    context.findSettingsActivity()?.recreate()
                }
            }
        )
        LocalizedText(
            text = stringResource(R.string.language_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProvidersGlassPane(
    container: AppContainer,
    cloudConsent: Boolean,
    onOpenSettingsTab: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val hubState by container.providerConnections.state.collectAsState()
    val metricsMap by container.providerMetrics.metrics.collectAsState()
    val dailyUsageMap by container.dailyUsage.usage.collectAsState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val toast = com.forgeprom.studio.ui.components.LocalLiquidToast.current

    var showAddDialog by remember { mutableStateOf(false) }
    var initialPresetForAdd by remember { mutableStateOf<ProviderPreset?>(null) }
    var startCustomAdd by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importInput by remember { mutableStateOf("") }
    var editingConnection by remember { mutableStateOf<ProviderConnection?>(null) }
    var deletingConnection by remember { mutableStateOf<ProviderConnection?>(null) }
    var testingId by remember { mutableStateOf<String?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerTone by remember { mutableStateOf(GlassNoticeTone.Info) }

    fun launchAddPreset(preset: ProviderPreset?, custom: Boolean = false) {
        initialPresetForAdd = preset
        startCustomAdd = custom
        showAddDialog = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // شريط إجراءات مركز المزوّدين
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassActionButton(
                label = "إضافة مزوّد",
                icon = Icons.Outlined.Add,
                onClick = { launchAddPreset(ProviderPresets.all.first(), custom = false) },
                modifier = Modifier.weight(1f)
            )
            LiquidGlassIconButton(
                icon = Icons.Outlined.Download,
                contentDescription = "تصدير (بدون مفاتيح)",
                onClick = { showExportDialog = true },
                size = 46.dp,
                tint = colors.iconPrimary
            )
            LiquidGlassIconButton(
                icon = Icons.Outlined.UploadFile,
                contentDescription = "استيراد إعدادات",
                onClick = {
                    importInput = ""
                    showImportDialog = true
                },
                size = 46.dp,
                tint = colors.iconPrimary
            )
        }

        // تنبيه لطيف إن كانت موافقة السحابة مغلقة
        if (!cloudConsent) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                elevation = GlassElevation.UltraThin,
                accentTint = colors.warning,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    LocalizedText(
                        text = "موافقة السحابة مغلقة حالياً. فعّلها من تبويب الإعدادات عند الرغبة باستخدام المزوّدين السحابيين.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassCapsule(
                        label = "تفعيل",
                        compact = true,
                        accentColor = colors.warning,
                        onClick = onOpenSettingsTab
                    )
                }
            }
        }

        // بطاقة عزل المفاتيح المشفّرة
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = GlassElevation.UltraThin,
            accentTint = colors.success,
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassIconOrb(
                    icon = Icons.Outlined.Lock,
                    size = 32.dp,
                    tint = colors.success,
                    circular = true
                )
                LocalizedText(
                    text = "المفاتيح تُحفظ مشفّرة على جهازك بشكل منفصل عن إعدادات الاتصال، ولا تُرسل إلا إلى المزوّد المحدّد، ولا تُضمّن في النسخ الاحتياطي العادي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        bannerMessage?.let { msg ->
            LiquidGlassNoticeBanner(
                message = msg,
                tone = bannerTone,
                onDismiss = { bannerMessage = null }
            )
        }

        // سياسة المساعد التلقائي
        LiquidBentoCard(
            title = "سياسة المساعد التلقائي",
            subtitle = "تحديد النماذج المسموح بالتبديل التلقائي إليها",
            icon = Icons.Outlined.VerifiedUser,
            accentTint = colors.accentPrimary
        ) {
            LocalizedText(
                text = "يستخدم الوضع التلقائي الاتصالات المفعّلة والمسموح بها كبديل تلقائي حسب ترتيب الأولوية أدناه.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderRoutingPolicy.entries.forEach { policy ->
                    LiquidGlassCapsule(
                        label = policy.labelAr,
                        selected = hubState.routingPolicy == policy,
                        onClick = { container.providerConnections.setRoutingPolicy(policy) }
                    )
                }
            }
            if (hubState.routingPolicy == ProviderRoutingPolicy.FREE_ONLY) {
                LocalizedText(
                    text = "في وضع «المجانية فقط» تُستبعد النماذج المدفوعة والنماذج مجهولة التكلفة تلقائياً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.success
                )
            }
        }

        // تخصيص التوجيه حسب نوع المهمة
        val enabledConns = remember(hubState.connections) { hubState.connections.filter { it.enabled } }
        if (enabledConns.isNotEmpty()) {
            LiquidBentoCard(
                title = "تخصيص التوجيه حسب نوع المهمة (اختياري)",
                icon = Icons.Outlined.Tune,
                accentTint = colors.accentSecondary
            ) {
                ProviderTaskType.entries.forEach { task ->
                    val assignedId = hubState.taskConnections[task.key].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        LocalizedText(
                            text = task.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item(key = "${task.key}-auto") {
                                LiquidGlassCapsule(
                                    label = "تلقائي",
                                    selected = assignedId.isBlank(),
                                    compact = true,
                                    onClick = { container.providerConnections.setTaskConnection(task, "") }
                                )
                            }
                            items(enabledConns, key = { "${task.key}-${it.id}" }) { conn ->
                                LiquidGlassCapsule(
                                    label = conn.name,
                                    selected = assignedId == conn.id,
                                    compact = true,
                                    onClick = { container.providerConnections.setTaskConnection(task, conn.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // قائمة الاتصالات أو حالة الفراغ مع اختصارات الإضافة السريعة
        if (hubState.connections.isEmpty()) {
            LiquidBentoCard(
                title = "لا توجد اتصالات محفوظة بعد",
                subtitle = "اختر مزوّداً معروفاً للبدء فوراً أو أضف نقطة نهاية مخصّصة",
                icon = Icons.Outlined.Cloud,
                accentTint = colors.accentCyan,
                elevation = GlassElevation.Tinted
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProviderPresets.all.take(6).forEach { preset ->
                        LiquidGlassCapsule(
                            label = preset.displayName,
                            icon = Icons.Outlined.Add,
                            accentColor = colors.accentCyan,
                            onClick = { launchAddPreset(preset, custom = false) }
                        )
                    }
                    LiquidGlassCapsule(
                        label = "مزوّد مخصّص",
                        icon = Icons.Outlined.Code,
                        accentColor = colors.accentPrimary,
                        onClick = { launchAddPreset(null, custom = true) }
                    )
                }
            }
        } else {
            LiquidGlassSectionHeader(
                title = "الاتصالات المحفوظة",
                icon = Icons.Outlined.Cloud,
                countLabel = hubState.connections.size.toString()
            )
            hubState.connections.forEachIndexed { idx, conn ->
                ProviderGlassConnectionCard(
                    connection = conn,
                    metrics = metricsMap[conn.id],
                    dailyUsage = dailyUsageMap[conn.id],
                    index = idx,
                    total = hubState.connections.size,
                    isTesting = testingId == conn.id,
                    onSetDailyLimit = { limit -> container.dailyUsage.setDailyTokenLimit(conn.id, limit) },
                    onToggleEnabled = { container.providerConnections.setEnabled(conn.id, it) },
                    onToggleAutoFailover = { container.providerConnections.setAllowAutoFailover(conn.id, it) },
                    onMoveUp = { container.providerConnections.movePriority(conn.id, moveUp = true) },
                    onMoveDown = { container.providerConnections.movePriority(conn.id, moveUp = false) },
                    onTestAuth = {
                        testingId = conn.id
                        bannerMessage = null
                        scope.launch {
                            val key = container.apiKeys.connectionKey(conn.id)
                            val res = container.providerConnector.testAuthAndFetchModels(conn, key)
                            container.providerConnections.updateHealth(
                                connectionId = conn.id,
                                health = res.health,
                                error = if (res.ok) "" else res.messageAr,
                                models = res.models.takeIf { it.isNotEmpty() }
                            )
                            bannerTone = if (res.ok) GlassNoticeTone.Success else GlassNoticeTone.Error
                            bannerMessage = "${conn.name}: ${res.messageAr}"
                            testingId = null
                        }
                    },
                    onTestGeneration = {
                        testingId = conn.id
                        bannerMessage = null
                        scope.launch {
                            val key = container.apiKeys.connectionKey(conn.id)
                            val res = container.providerConnector.testSmallGeneration(conn, key, conn.defaultModel)
                            container.providerConnections.updateHealth(
                                connectionId = conn.id,
                                health = res.health,
                                error = if (res.ok) "" else res.messageAr
                            )
                            bannerTone = if (res.ok) GlassNoticeTone.Success else GlassNoticeTone.Error
                            bannerMessage = "${conn.name}: ${res.messageAr}"
                            testingId = null
                        }
                    },
                    onEdit = { editingConnection = conn },
                    onDelete = { deletingConnection = conn }
                )
            }
        }
    }

    if (showAddDialog) {
        LiquidProviderEditorDialog(
            container = container,
            initial = null,
            initialPreset = initialPresetForAdd,
            startCustom = startCustomAdd,
            onDismiss = { showAddDialog = false },
            onSaved = { saved ->
                showAddDialog = false
                bannerTone = GlassNoticeTone.Success
                bannerMessage = "تم حفظ الاتصال «${saved.name}»."
            }
        )
    }

    editingConnection?.let { conn ->
        LiquidProviderEditorDialog(
            container = container,
            initial = conn,
            initialPreset = null,
            startCustom = conn.presetId == ProviderPresets.CUSTOM_ID,
            onDismiss = { editingConnection = null },
            onSaved = { saved ->
                editingConnection = null
                bannerTone = GlassNoticeTone.Success
                bannerMessage = "تم تحديث الاتصال «${saved.name}»."
            }
        )
    }

    if (showExportDialog) {
        val exported = remember(hubState) {
            container.providerConnections.exportConnectionsJsonWithoutKeys()
        }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = colors.glassDialog,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { LocalizedText("تصدير إعدادات المزوّدين (بدون مفاتيح)") },
            text = {
                OutlinedTextField(
                    value = exported,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                    colors = liquidGlassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(exported))
                    toast.showSuccess("تم نسخ JSON بدون مفاتيح")
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    LocalizedText("نسخ", modifier = Modifier.padding(start = 4.dp))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { LocalizedText("إغلاق") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = colors.glassDialog,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { LocalizedText("استيراد إعدادات المزوّدين") },
            text = {
                OutlinedTextField(
                    value = importInput,
                    onValueChange = { importInput = it },
                    label = { LocalizedText("الصق JSON المصدّر هنا") },
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                    colors = liquidGlassTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = container.providerConnections.importConnectionsJson(importInput)
                    res.fold(
                        onSuccess = { count ->
                            bannerTone = GlassNoticeTone.Success
                            bannerMessage = "تم استيراد $count اتصال بنجاح (أضف المفاتيح لكل اتصال عند الحاجة)."
                        },
                        onFailure = { err ->
                            bannerTone = GlassNoticeTone.Error
                            bannerMessage = err.message ?: "تعذّر الاستيراد."
                        }
                    )
                    showImportDialog = false
                }) { LocalizedText("استيراد") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { LocalizedText("إلغاء") }
            }
        )
    }

    deletingConnection?.let { conn ->
        LiquidDialog(
            title = "حذف الاتصال",
            text = "سيُحذف الاتصال «${conn.name}» ومفتاحه المشفّر من هذا الجهاز. لن تتأثر محادثاتك المحفوظة.",
            confirmLabel = "حذف",
            onConfirm = {
                container.providerConnections.delete(conn.id)
                deletingConnection = null
                bannerTone = GlassNoticeTone.Info
                bannerMessage = "تم حذف الاتصال «${conn.name}»."
            },
            onDismiss = { deletingConnection = null },
            destructive = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderGlassConnectionCard(
    connection: ProviderConnection,
    metrics: ProviderMetrics?,
    dailyUsage: DailyProviderUsage?,
    index: Int,
    total: Int,
    isTesting: Boolean,
    onSetDailyLimit: (Long) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoFailover: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onTestAuth: () -> Unit,
    onTestGeneration: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val (healthColor, healthBg) = healthTone(connection.health, colors)
    val (tierColor, tierBg) = costTierTone(connection.costTier, colors)

    val usedToday = dailyUsage?.estimatedTokensToday ?: 0L
    val reqsToday = dailyUsage?.requestsToday ?: 0
    val dailyLimit = dailyUsage?.dailyTokenLimit ?: 0L
    val overBudget = dailyUsage?.isOverBudget == true

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = if (connection.enabled) GlassElevation.Elevated else GlassElevation.UltraThin,
        highlighted = connection.enabled && connection.health == ConnectionHealth.HEALTHY,
        accentTint = if (connection.enabled) healthColor else null,
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // رأس البطاقة: الترتيب + الاسم + حالة الصحة
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.accentPrimary.copy(alpha = if (colors.isDark) 0.28f else 0.14f))
                        .border(1.dp, colors.borderAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LocalizedText(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isDark) Color.White else colors.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    LocalizedText(
                        text = connection.name,
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LocalizedText(
                        text = "${connection.protocol.labelAr} · ${connection.defaultModel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LiquidGlassStatusPill(
                    label = connection.health.labelAr,
                    color = healthColor,
                    containerColor = healthBg
                )
            }

            // كبسولات التكلفة والمفتاح وآخر فحص والموثوقية
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassStatusPill(
                    label = connection.costTier.labelAr,
                    color = tierColor,
                    containerColor = tierBg,
                    showDot = false
                )
                if (connection.maskedKeyHint.isNotBlank()) {
                    LiquidGlassCapsule(label = "المفتاح: ${connection.maskedKeyHint}", compact = true)
                } else if (!connection.requiresKey) {
                    LiquidGlassCapsule(label = "بدون مفتاح", compact = true)
                }
                if (connection.lastCheckedAt > 0L) {
                    LiquidGlassCapsule(
                        label = "آخر فحص: ${timeFormat.format(Date(connection.lastCheckedAt))}",
                        compact = true
                    )
                }
                if (metrics != null && metrics.totalCalls > 0) {
                    LiquidGlassCapsule(
                        label = "الموثوقية: ${metrics.successRatePercent}% (${metrics.totalCalls})",
                        compact = true,
                        accentColor = colors.accentCyan
                    )
                    if (metrics.avgLatencyMs > 0L) {
                        LiquidGlassCapsule(label = "${metrics.avgLatencyMs}ms", compact = true)
                    }
                }
            }

            // مؤشر الميزانية اليومية للتوكنات (داخل بطاقة مموّهة مسبقاً فلا نضاعف كلفة GPU)
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = GlassElevation.UltraThin,
                blurEnabled = false,
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    val limitLabel = formatTokenBudget(dailyLimit)
                    LocalizedText(
                        text = "اليوم: $reqsToday طلب · ~$usedToday توكن · الحد: $limitLabel" +
                            if (overBudget) " (تجاوز الحد)" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overBudget) colors.danger else colors.textSecondary
                    )
                    if (dailyLimit > 0L) {
                        val ratio = (usedToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = if (overBudget) colors.danger else colors.accentCyan,
                            trackColor = colors.divider
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0L to "بلا حد", 50_000L to "50K/يوم", 200_000L to "200K/يوم").forEach { (lim, lbl) ->
                            LiquidGlassCapsule(
                                label = lbl,
                                selected = dailyLimit == lim,
                                compact = true,
                                onClick = { onSetDailyLimit(lim) }
                            )
                        }
                    }
                }
            }

            if (connection.lastError.isNotBlank()) {
                LocalizedText(
                    text = connection.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger
                )
            }

            // مفاتيح التفعيل والتبديل التلقائي
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LocalizedText(
                    text = "تفعيل الاتصال",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Switch(
                    checked = connection.enabled,
                    colors = liquidGlassSwitchColors(),
                    onCheckedChange = onToggleEnabled
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LocalizedText(
                    text = "السماح باستخدامه بديلاً تلقائياً",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Switch(
                    checked = connection.allowAutoFailover,
                    colors = liquidGlassSwitchColors(),
                    onCheckedChange = onToggleAutoFailover
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(colors.divider)
            )

            // أزرار الفحص والترتيب والتعديل والحذف
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                LiquidGlassSecondaryButton(
                    label = if (isTesting) "جارٍ الفحص…" else "فحص المصادقة",
                    icon = Icons.Outlined.VerifiedUser,
                    enabled = !isTesting,
                    compact = true,
                    tint = colors.accentCyan,
                    onClick = onTestAuth
                )
                LiquidGlassSecondaryButton(
                    label = "اختبار توليد",
                    icon = Icons.Outlined.PlayArrow,
                    enabled = !isTesting && connection.enabled,
                    compact = true,
                    onClick = onTestGeneration
                )
                LiquidGlassIconButton(
                    icon = Icons.Outlined.ArrowUpward,
                    contentDescription = "رفع الأولوية",
                    enabled = index > 0,
                    size = 36.dp,
                    tint = colors.textSecondary,
                    onClick = onMoveUp
                )
                LiquidGlassIconButton(
                    icon = Icons.Outlined.ArrowDownward,
                    contentDescription = "خفض الأولوية",
                    enabled = index < total - 1,
                    size = 36.dp,
                    tint = colors.textSecondary,
                    onClick = onMoveDown
                )
                LiquidGlassIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "تعديل",
                    size = 36.dp,
                    tint = colors.textSecondary,
                    onClick = onEdit
                )
                LiquidGlassIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "حذف",
                    size = 36.dp,
                    tint = colors.danger,
                    onClick = onDelete
                )
            }
            LocalizedText(
                text = "ملاحظة: «فحص المصادقة» لا يستهلك رصيداً، بينما «اختبار توليد» يرسل طلباً قصيراً قد يستهلك حصة من المزوّد.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquidProviderEditorDialog(
    container: AppContainer,
    initial: ProviderConnection?,
    initialPreset: ProviderPreset?,
    startCustom: Boolean,
    onDismiss: () -> Unit,
    onSaved: (ProviderConnection) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val fieldColors = liquidGlassTextFieldColors()
    val fieldShape = RoundedCornerShape(14.dp)
    val scope = rememberCoroutineScope()

    val defaultPreset = initial?.presetId?.let { ProviderPresets.byId(it) }
        ?: initialPreset
        ?: ProviderPresets.all.first()

    var isCustomTab by remember {
        mutableStateOf(if (initial != null) initial.presetId == ProviderPresets.CUSTOM_ID else startCustom)
    }
    var selectedPreset by remember { mutableStateOf(defaultPreset) }
    var name by remember {
        mutableStateOf(initial?.name ?: if (startCustom) "" else defaultPreset.displayName)
    }
    var baseUrl by remember {
        mutableStateOf(initial?.baseUrl ?: if (startCustom) "" else defaultPreset.baseUrl)
    }
    var protocol by remember { mutableStateOf(initial?.protocol ?: defaultPreset.protocol) }
    var defaultModel by remember {
        mutableStateOf(initial?.defaultModel ?: if (startCustom) "" else defaultPreset.defaultModel)
    }
    var costTier by remember {
        mutableStateOf(initial?.costTier ?: if (startCustom) CostTier.UNKNOWN else defaultPreset.defaultCostTier)
    }
    var requiresKey by remember {
        mutableStateOf(initial?.requiresKey ?: if (startCustom) true else defaultPreset.requiresKey)
    }
    var allowAuto by remember {
        mutableStateOf(initial?.allowAutoFailover ?: (costTier == CostTier.FREE))
    }
    var apiKeyInput by remember { mutableStateOf("") }
    var discoveredModels by remember { mutableStateOf(initial?.availableModels.orEmpty()) }
    var checking by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    fun applyPreset(preset: ProviderPreset) {
        selectedPreset = preset
        name = preset.displayName
        baseUrl = preset.baseUrl
        protocol = preset.protocol
        defaultModel = preset.defaultModel
        costTier = preset.defaultCostTier
        requiresKey = preset.requiresKey
        allowAuto = preset.defaultCostTier == CostTier.FREE
        discoveredModels = emptyList()
        feedback = null
    }

    CompositionLocalProvider(LocalLiquidHazeState provides null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = colors.glassDialog,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { LocalizedText(if (initial == null) "إضافة مزوّد" else "تعديل الاتصال") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initial == null) {
                    LiquidGlassSegmentedControl(
                        segments = listOf(
                            LiquidGlassSegment(false, "مزوّد معروف"),
                            LiquidGlassSegment(true, "مزوّد مخصّص")
                        ),
                        selected = isCustomTab,
                        onSelect = { custom ->
                            isCustomTab = custom
                            if (custom) {
                                name = ""
                                baseUrl = ""
                                defaultModel = ""
                                costTier = CostTier.UNKNOWN
                                requiresKey = true
                                feedback = null
                            } else {
                                applyPreset(selectedPreset)
                            }
                        }
                    )
                }

                if (!isCustomTab && initial == null) {
                    LocalizedText("اختر المزوّد:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProviderPresets.all.forEach { preset ->
                            LiquidGlassCapsule(
                                label = preset.displayName,
                                selected = selectedPreset.id == preset.id,
                                compact = true,
                                onClick = { applyPreset(preset) }
                            )
                        }
                    }
                    LocalizedText(
                        text = selectedPreset.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { LocalizedText("الاسم التعريفي للاتصال") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isCustomTab || initial != null) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { LocalizedText("عنوان API الأساسي (HTTPS أو محلي)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LocalizedText("البروتوكول:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProviderProtocol.entries.forEach { proto ->
                            LiquidGlassCapsule(
                                label = proto.labelAr,
                                selected = protocol == proto,
                                compact = true,
                                onClick = { protocol = proto }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = {
                        LocalizedText(
                            when {
                                initial != null -> "مفتاح API (اتركه فارغاً للإبقاء على الحالي)"
                                !requiresKey -> "مفتاح API (اختياري للخوادم المحلية)"
                                else -> "مفتاح API"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = defaultModel,
                    onValueChange = { defaultModel = it },
                    label = { LocalizedText("معرّف النموذج الافتراضي") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (discoveredModels.isNotEmpty()) {
                    LocalizedText("نماذج متاحة (اضغط للاختيار):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        discoveredModels.take(12).forEach { modelId ->
                            LiquidGlassCapsule(
                                label = modelId,
                                selected = defaultModel == modelId,
                                compact = true,
                                onClick = { defaultModel = modelId }
                            )
                        }
                    }
                }

                LocalizedText("تصنيف التكلفة:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CostTier.entries.forEach { tier ->
                        LiquidGlassCapsule(
                            label = tier.labelAr,
                            selected = costTier == tier,
                            compact = true,
                            onClick = { costTier = tier }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LocalizedText("السماح كبديل تلقائي", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = allowAuto,
                        colors = liquidGlassSwitchColors(),
                        onCheckedChange = { allowAuto = it }
                    )
                }

                LiquidGlassSecondaryButton(
                    label = if (checking) "جارٍ فحص الاتصال…" else "فحص الاتصال (مجاني)",
                    icon = Icons.Outlined.VerifiedUser,
                    enabled = !checking,
                    compact = true,
                    tint = colors.accentCyan,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val urlErr = EndpointPolicy.validateBaseUrl(baseUrl)
                        if (urlErr != null) {
                            feedback = urlErr
                            return@LiquidGlassSecondaryButton
                        }
                        val effectiveKey = apiKeyInput.trim().ifBlank {
                            initial?.let { container.apiKeys.connectionKey(it.id) }.orEmpty()
                        }
                        val probe = ProviderConnection(
                            id = initial?.id ?: "probe",
                            name = name.ifBlank { "فحص" },
                            presetId = if (isCustomTab) ProviderPresets.CUSTOM_ID else selectedPreset.id,
                            protocol = protocol,
                            baseUrl = baseUrl.trim(),
                            defaultModel = defaultModel.trim(),
                            requiresKey = requiresKey,
                            costTier = costTier
                        )
                        checking = true
                        feedback = null
                        scope.launch {
                            val res = container.providerConnector.testAuthAndFetchModels(probe, effectiveKey)
                            discoveredModels = res.models
                            if (defaultModel.isBlank() && res.models.isNotEmpty()) {
                                defaultModel = res.models.first()
                            }
                            feedback = res.messageAr
                            checking = false
                        }
                    }
                )

                feedback?.let { msg ->
                    LocalizedText(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val urlErr = EndpointPolicy.validateBaseUrl(baseUrl)
                if (urlErr != null) {
                    feedback = urlErr
                    return@TextButton
                }
                if (name.isBlank()) {
                    feedback = "أدخل اسماً تعريفياً للاتصال."
                    return@TextButton
                }
                if (defaultModel.isBlank()) {
                    feedback = "أدخل معرّف النموذج الافتراضي."
                    return@TextButton
                }
                val newKeyParam: String? = when {
                    apiKeyInput.isNotBlank() -> apiKeyInput.trim()
                    initial == null && !requiresKey -> ""
                    else -> null
                }
                val conn = (initial ?: ProviderConnection(
                    name = name.trim(),
                    presetId = if (isCustomTab) ProviderPresets.CUSTOM_ID else selectedPreset.id,
                    protocol = protocol,
                    baseUrl = baseUrl.trim(),
                    defaultModel = defaultModel.trim()
                )).copy(
                    name = name.trim(),
                    presetId = if (isCustomTab) ProviderPresets.CUSTOM_ID else selectedPreset.id,
                    protocol = protocol,
                    baseUrl = baseUrl.trim(),
                    defaultModel = defaultModel.trim(),
                    costTier = costTier,
                    requiresKey = requiresKey,
                    allowAutoFailover = allowAuto,
                    availableModels = discoveredModels.ifEmpty { initial?.availableModels.orEmpty() }
                )
                val saved = container.providerConnections.upsert(conn, newKeyParam)
                onSaved(saved)
            }) { LocalizedText("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { LocalizedText("إلغاء") }
        }
        )
    }
}

private tailrec fun Context.findSettingsActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findSettingsActivity()
    else -> null
}
