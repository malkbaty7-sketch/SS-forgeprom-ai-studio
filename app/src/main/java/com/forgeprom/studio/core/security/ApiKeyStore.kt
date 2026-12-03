package com.forgeprom.studio.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * R11 — تخزين مفاتيح API مشفراً (EncryptedSharedPreferences).
 * المفاتيح لا تُعرض مجدداً في الواجهة ولا تُكتب في أي سجل.
 * عند تعذر التهيئة (أجهزة قديمة/مفاتيح تالفة) نسقط إلى تخزين مؤقت
 * في الذاكرة مع الإعلان عن ذلك — لا كذب على المستخدم.
 */
class ApiKeyStore(context: Context) {

    companion object {
        const val DEFAULT_OPENAI_URL = "https://api.openai.com/v1"
        const val DEFAULT_OPENAI_MODEL = "gpt-4o-mini"
        const val DEFAULT_ANTHROPIC_URL = "https://api.anthropic.com"
        const val DEFAULT_ANTHROPIC_MODEL = "claude-3-5-haiku-latest"
        private const val PREFS = "forgeprom_secure_keys"
    }

    private val prefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context, PREFS, masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse { InMemoryPrefs() }

    // ---- Gemini ----
    fun geminiKey(): String = prefs.getString("gemini_key", "") ?: ""
    fun setGeminiKey(key: String) { prefs.edit().putString("gemini_key", key).apply() }

    // ---- OpenAI-compatible ----
    fun openAiKey(): String = prefs.getString("openai_key", "") ?: ""
    fun setOpenAiKey(key: String) { prefs.edit().putString("openai_key", key).apply() }

    fun openAiBaseUrl(): String = prefs.getString("openai_base_url", DEFAULT_OPENAI_URL) ?: DEFAULT_OPENAI_URL
    fun setOpenAiBaseUrl(url: String) { prefs.edit().putString("openai_base_url", url).apply() }

    fun openAiModel(): String = prefs.getString("openai_model", DEFAULT_OPENAI_MODEL) ?: DEFAULT_OPENAI_MODEL
    fun setOpenAiModel(model: String) { prefs.edit().putString("openai_model", model).apply() }

    // ---- Anthropic Messages ----
    fun anthropicKey(): String = prefs.getString("anthropic_key", "") ?: ""
    fun setAnthropicKey(key: String) { prefs.edit().putString("anthropic_key", key).apply() }

    fun anthropicBaseUrl(): String =
        prefs.getString("anthropic_base_url", DEFAULT_ANTHROPIC_URL) ?: DEFAULT_ANTHROPIC_URL
    fun setAnthropicBaseUrl(url: String) { prefs.edit().putString("anthropic_base_url", url).apply() }

    fun anthropicModel(): String =
        prefs.getString("anthropic_model", DEFAULT_ANTHROPIC_MODEL) ?: DEFAULT_ANTHROPIC_MODEL
    fun setAnthropicModel(model: String) { prefs.edit().putString("anthropic_model", model).apply() }

    // ---- Per-connection keys (Provider Hub) ----
    fun connectionKey(connectionId: String): String =
        prefs.getString("conn_key_$connectionId", "") ?: ""

    fun setConnectionKey(connectionId: String, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            prefs.edit().remove("conn_key_$connectionId").apply()
        } else {
            prefs.edit().putString("conn_key_$connectionId", trimmed).apply()
        }
    }

    fun removeConnectionKey(connectionId: String) {
        prefs.edit().remove("conn_key_$connectionId").apply()
    }

    fun hasConnectionKey(connectionId: String): Boolean =
        connectionKey(connectionId).isNotBlank()

    fun maskedKeyHint(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.length <= 4) "••••" else "...${trimmed.takeLast(4)}"
    }

    /** هل التخزين مشفر فعلاً؟ (للعرض الصادق في التشخيص) */
    val isEncrypted: Boolean get() = prefs !is InMemoryPrefs

    /** بديل مؤقت في الذاكرة فقط عند فشل التشفير — يفقد المفاتيح عند إغلاق التطبيق */
    private class InMemoryPrefs : SharedPreferences {
        private val map = mutableMapOf<String, Any?>()
        private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()
        private val editor = object : SharedPreferences.Editor {
            override fun putString(key: String, value: String?): SharedPreferences.Editor { map[key] = value; return this }
            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor { map[key] = values; return this }
            override fun putInt(key: String, value: Int): SharedPreferences.Editor { map[key] = value; return this }
            override fun putLong(key: String, value: Long): SharedPreferences.Editor { map[key] = value; return this }
            override fun putFloat(key: String, value: Float): SharedPreferences.Editor { map[key] = value; return this }
            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor { map[key] = value; return this }
            override fun remove(key: String): SharedPreferences.Editor { map.remove(key); return this }
            override fun clear(): SharedPreferences.Editor { map.clear(); return this }
            override fun apply() {}
            override fun commit(): Boolean = true
        }
        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String, defValue: MutableSet<String>?): MutableSet<String>? =
            map[key] as? MutableSet<String> ?: defValue
        override fun getInt(key: String, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = editor
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) { listeners.add(l) }
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) { listeners.remove(l) }
    }
}
