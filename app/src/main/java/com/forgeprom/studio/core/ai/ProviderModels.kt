package com.forgeprom.studio.core.ai

import java.util.UUID

/** Supported wire protocols for cloud/local AI providers. */
enum class ProviderProtocol(val labelAr: String) {
    OPENAI_COMPAT("متوافق مع OpenAI"),
    GEMINI("Google Gemini"),
    ANTHROPIC("Anthropic Claude")
}

/**
 * Honest cost classification.
 * UNKNOWN is never treated as FREE in FREE_ONLY routing mode.
 */
enum class CostTier(val labelAr: String) {
    FREE("مجاني"),
    PAID("مدفوع"),
    UNKNOWN("غير معروف التكلفة")
}

/** Last known health state of a provider connection. */
enum class ConnectionHealth(val labelAr: String) {
    UNTESTED("غير مفحوص"),
    HEALTHY("سليم"),
    AUTH_ERROR("مفتاح مرفوض"),
    MODEL_UNAVAILABLE("نموذج غير متاح"),
    QUOTA_EXCEEDED("نفاد الحصة"),
    NETWORK_ERROR("خطأ شبكة"),
    PROTOCOL_ERROR("بروتوكول غير متوافق")
}

/** Routing policy for Auto-Assistant mode. */
enum class ProviderRoutingPolicy(val labelAr: String) {
    FREE_ONLY("النماذج المجانية المسموح بها فقط"),
    SELECTED_INCLUDING_PAID("نماذج محددة (تشمل المدفوعة بموافقة صريحة)")
}

/** Selection mode inside chat. */
enum class ChatSelectionMode(val labelAr: String) {
    MANUAL("اختيار يدوي"),
    AUTO("مساعد تلقائي")
}

/**
 * Built-in trusted provider preset with verified base URL and protocol.
 */
data class ProviderPreset(
    val id: String,
    val displayName: String,
    val subtitleAr: String,
    val protocol: ProviderProtocol,
    val baseUrl: String,
    val defaultModel: String,
    val defaultCostTier: CostTier,
    val requiresKey: Boolean = true
)

object ProviderPresets {
    const val CUSTOM_ID = "custom"

    val all: List<ProviderPreset> = listOf(
        ProviderPreset(
            id = "openrouter",
            displayName = "OpenRouter",
            subtitleAr = "مجموعة نماذج :free (DeepSeek وQwen وغيرها) حسب حدود المزوّد",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "deepseek/deepseek-chat-v3-0324:free",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "gemini",
            displayName = "Google AI Studio (Gemini)",
            subtitleAr = "باقة مجانية لـ Gemini وGemma حسب حدود Google",
            protocol = ProviderProtocol.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            defaultModel = "gemini-2.5-flash",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "groq",
            displayName = "Groq",
            subtitleAr = "استدلال سريع لـ Llama وQwen بباقة مجانية محدودة",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "cerebras",
            displayName = "Cerebras",
            subtitleAr = "حصة يومية مجانية سريعة لنماذج Llama وQwen",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://api.cerebras.ai/v1",
            defaultModel = "llama-3.3-70b",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "nvidia_nim",
            displayName = "NVIDIA NIM",
            subtitleAr = "تجربة مجانية لـ DeepSeek وLlama وNemotron",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://integrate.api.nvidia.com/v1",
            defaultModel = "deepseek-ai/deepseek-r1",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "mistral",
            displayName = "Mistral",
            subtitleAr = "باقة Experiment المجانية للنماذج الرئيسية",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://api.mistral.ai/v1",
            defaultModel = "mistral-small-latest",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "github_models",
            displayName = "GitHub Models",
            subtitleAr = "حصة مجانية بمفتاح GitHub للنماذج المفتوحة والتجارية",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://models.inference.ai.azure.com",
            defaultModel = "gpt-4o-mini",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "huggingface",
            displayName = "HuggingFace Router",
            subtitleAr = "نماذج Qwen وDeepSeek المفتوحة عبر واجهة متوافقة مع OpenAI",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://router.huggingface.co/v1",
            defaultModel = "Qwen/Qwen2.5-72B-Instruct",
            defaultCostTier = CostTier.FREE
        ),
        ProviderPreset(
            id = "openai",
            displayName = "OpenAI",
            subtitleAr = "نماذج GPT الرسمية (خدمة مدفوعة)",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4o-mini",
            defaultCostTier = CostTier.PAID
        ),
        ProviderPreset(
            id = "anthropic",
            displayName = "Anthropic Claude",
            subtitleAr = "نماذج Claude الرسمية (خدمة مدفوعة)",
            protocol = ProviderProtocol.ANTHROPIC,
            baseUrl = "https://api.anthropic.com",
            defaultModel = "claude-3-5-haiku-latest",
            defaultCostTier = CostTier.PAID
        ),
        ProviderPreset(
            id = "ollama_local",
            displayName = "Ollama / خادم محلي",
            subtitleAr = "خادم محلي متوافق مع OpenAI بدون مفتاح إلزامي",
            protocol = ProviderProtocol.OPENAI_COMPAT,
            baseUrl = "http://127.0.0.1:11434/v1",
            defaultModel = "qwen2.5:7b",
            defaultCostTier = CostTier.FREE,
            requiresKey = false
        )
    )

    fun byId(id: String): ProviderPreset? = all.firstOrNull { it.id == id }
}

/**
 * Saved provider connection metadata.
 * API keys are NEVER stored here — they live exclusively in encrypted ApiKeyStore.
 */
data class ProviderConnection(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val presetId: String = ProviderPresets.CUSTOM_ID,
    val protocol: ProviderProtocol = ProviderProtocol.OPENAI_COMPAT,
    val baseUrl: String,
    val defaultModel: String,
    val enabled: Boolean = true,
    val allowAutoFailover: Boolean = false,
    val priority: Int = 100,
    val costTier: CostTier = CostTier.UNKNOWN,
    val requiresKey: Boolean = true,
    val health: ConnectionHealth = ConnectionHealth.UNTESTED,
    val lastCheckedAt: Long = 0L,
    val lastError: String = "",
    val maskedKeyHint: String = "",
    val availableModels: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /** Whether this connection is eligible under the given routing policy. */
    fun isEligibleForPolicy(policy: ProviderRoutingPolicy): Boolean = when (policy) {
        ProviderRoutingPolicy.FREE_ONLY -> costTier == CostTier.FREE
        ProviderRoutingPolicy.SELECTED_INCLUDING_PAID -> true
    }
}
