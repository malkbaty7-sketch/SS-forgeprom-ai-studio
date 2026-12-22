package com.forgeprom.studio.core

import android.content.Context
import com.forgeprom.studio.cloud.AuthProvider
import com.forgeprom.studio.cloud.DisabledQuotaGateway
import com.forgeprom.studio.cloud.EntitlementProvider
import com.forgeprom.studio.cloud.LocalOnlyAuthProvider
import com.forgeprom.studio.cloud.LocalOnlyEntitlementProvider
import com.forgeprom.studio.cloud.NoRemoteSyncTransport
import com.forgeprom.studio.cloud.QuotaGateway
import com.forgeprom.studio.cloud.SyncTransport
import com.forgeprom.studio.core.ai.AiEngineManager
import com.forgeprom.studio.core.ai.AnthropicEngine
import com.forgeprom.studio.core.ai.AutoAssistantOrchestrator
import com.forgeprom.studio.core.ai.ContinuityStore
import com.forgeprom.studio.core.ai.DailyUsageTracker
import com.forgeprom.studio.core.ai.GeminiEngine
import com.forgeprom.studio.core.ai.LocalNeuralEngine
import com.forgeprom.studio.core.ai.LocalRulesEngine
import com.forgeprom.studio.core.ai.OpenAiCompatEngine
import com.forgeprom.studio.core.ai.ProviderConnectionStore
import com.forgeprom.studio.core.ai.ProviderConnector
import com.forgeprom.studio.core.ai.ProviderMetricsStore
import com.forgeprom.studio.core.backup.BackupRepository
import com.forgeprom.studio.core.cinematic.CinematicBoardRepository
import com.forgeprom.studio.core.data.ForgepromDatabase
import com.forgeprom.studio.core.editor.DraftStore
import com.forgeprom.studio.core.jobs.PendingSceneStore
import com.forgeprom.studio.core.security.ApiKeyStore
import com.forgeprom.studio.core.security.LocalAuthStore
import com.forgeprom.studio.core.story.StoryBibleStore
import com.forgeprom.studio.core.story.StoryBookRepository
import com.forgeprom.studio.core.settings.CustomTemplateStore
import com.forgeprom.studio.core.settings.SettingsStore
import com.forgeprom.studio.domain.AnalysisDraft
import com.forgeprom.studio.domain.CritiqueData
import com.forgeprom.studio.domain.QualityReportData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** جلسة التوليد الحالية بين الشاشات (analysis → result) */
class SessionHolder {
    var draft: AnalysisDraft? = null
    var promptText: String = ""
    var report: QualityReportData? = null
    var critique: CritiqueData? = null
    var imageAnalysis: com.forgeprom.studio.core.ai.ImageAnalysisResult? = null
    var sourceInstruction: String = ""
    var goal: String = ""
    var tech: String = ""
    var isImageInspired: Boolean = false
    /** v1.8 — تعبئة سينمائية من مشهد مكتوب في المحرر. */
    var cinematicPrefill: com.forgeprom.studio.domain.CinematicPrefill? = null

    fun clear() {
        draft = null; promptText = ""; report = null; critique = null
        imageAnalysis = null; sourceInstruction = ""; goal = ""; tech = ""
        isImageInspired = false
        cinematicPrefill = null
    }
}

/**
 * R4 — الحاوية المركزية: حقن يدوي لكل الطبقات.
 * v1.8: ما لا يحتاجه الإقلاع (محركات، نموذج عصبي، نسخ احتياطي، كتب،
 * لوحات سينمائية، مساعد تلقائي) يُهيَّأ كسولًا عند أول استعمال فعلي،
 * فلا يدفع بدء التشغيل كلفة ميزات لم تُفتح. الأساس المحلي (قاعدة
 * البيانات والإعدادات والمفاتيح واتصالات المزوّدين) يبقى فوريًا.
 */
class AppContainer(context: Context) {
    val db: ForgepromDatabase = ForgepromDatabase.build(context)

    val settings: SettingsStore = SettingsStore(context)
    val apiKeys: ApiKeyStore = ApiKeyStore(context)
    val providerConnections: ProviderConnectionStore = ProviderConnectionStore(context, apiKeys)
    val providerConnector: ProviderConnector by lazy {
        ProviderConnector(cloudConsent = { settings.settings.first().cloudConsent })
    }
    val providerMetrics: ProviderMetricsStore = ProviderMetricsStore(context)
    val dailyUsage: DailyUsageTracker = DailyUsageTracker(context)
    val continuityStore: ContinuityStore = ContinuityStore(context)
    val customTemplates: CustomTemplateStore = CustomTemplateStore(context)
    val storyBibles: StoryBibleStore = StoryBibleStore(context)
    val autoAssistant: AutoAssistantOrchestrator by lazy {
        AutoAssistantOrchestrator(
            connectionStore = providerConnections,
            apiKeyStore = apiKeys,
            transport = providerConnector,
            metricsStore = providerMetrics,
            usageTracker = dailyUsage
        )
    }
    val auth: LocalAuthStore = LocalAuthStore(context)
    val drafts: DraftStore = DraftStore(context)
    val backups: BackupRepository by lazy { BackupRepository(db) }
    val cinematicBoards: CinematicBoardRepository by lazy { CinematicBoardRepository(db) }
    val pendingScenes: PendingSceneStore = PendingSceneStore(context)
    val storyBooks: StoryBookRepository by lazy { StoryBookRepository(db) }
    val neuralEngine: LocalNeuralEngine by lazy { LocalNeuralEngine(context) }
    val engines: AiEngineManager by lazy {
        AiEngineManager(
            settingsStore = settings,
            apiKeyStore = apiKeys,
            localEngine = LocalRulesEngine(),
            neuralEngine = neuralEngine,
            geminiEngine = GeminiEngine(apiKeys),
            openAiEngine = OpenAiCompatEngine(
                apiKeys, pendingScenes,
                cloudConsent = { settings.settings.first().cloudConsent }
            ),
            anthropicEngine = AnthropicEngine(apiKeys)
        )
    }
    // Cloud capabilities are explicit local-first defaults. A provider can be
    // supplied later without changing screens or local data ownership.
    val authProvider: AuthProvider = LocalOnlyAuthProvider()
    val entitlementProvider: EntitlementProvider = LocalOnlyEntitlementProvider()
    val quotaGateway: QuotaGateway = DisabledQuotaGateway()
    val syncTransport: SyncTransport = NoRemoteSyncTransport()
    val session: SessionHolder = SessionHolder()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** تسجيل نشاط دون تعطيل أي مسار عند الفشل */
    fun logActivity(type: String, detail: String) {
        appScope.launch {
            runCatching {
                db.activityDao().insert(
                    com.forgeprom.studio.core.data.ActivityEntity(type = type, detail = detail)
                )
            }
        }
    }
}
