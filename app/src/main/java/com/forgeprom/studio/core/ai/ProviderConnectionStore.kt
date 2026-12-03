package com.forgeprom.studio.core.ai

import android.content.Context
import android.content.SharedPreferences
import com.forgeprom.studio.core.security.ApiKeyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Task categories for optional per-task connection routing. */
enum class ProviderTaskType(val key: String, val labelAr: String) {
    CODE("code", "البرمجة"),
    ARABIC("arabic", "الكتابة العربية"),
    ANALYSIS("analysis", "التحليل"),
    LONG_CONTEXT("long_context", "السياق الطويل")
}

/** Persistent snapshot of Provider Hub settings and connections. */
data class ProviderHubState(
    val connections: List<ProviderConnection> = emptyList(),
    val chatSelectionMode: ChatSelectionMode = ChatSelectionMode.MANUAL,
    val routingPolicy: ProviderRoutingPolicy = ProviderRoutingPolicy.FREE_ONLY,
    val selectedConnectionId: String = "",
    val selectedModelId: String = "",
    val taskConnections: Map<String, String> = emptyMap()
)

/**
 * Persistent store for provider connections and routing preferences.
 * Connection metadata lives here; API keys remain strictly isolated in encrypted ApiKeyStore.
 * Supports unlimited connections (including multiple per provider) and automatic migration
 * from legacy single-provider settings.
 */
class ProviderConnectionStore internal constructor(
    private val prefs: SharedPreferences,
    private val apiKeyStore: ApiKeyStore
) {
    constructor(context: Context, apiKeyStore: ApiKeyStore) : this(
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        apiKeyStore = apiKeyStore
    )

    companion object {
        private const val PREFS_NAME = "forgeprom_provider_hub"
        private const val KEY_CONNECTIONS = "connections_json"
        private const val KEY_CHAT_MODE = "chat_selection_mode"
        private const val KEY_ROUTING_POLICY = "routing_policy"
        private const val KEY_SELECTED_CONN = "selected_connection_id"
        private const val KEY_SELECTED_MODEL = "selected_model_id"
        private const val KEY_TASK_CONNECTIONS = "task_connections_json"
        private const val KEY_LEGACY_MIGRATED = "legacy_migrated_v1"

        const val LEGACY_OPENAI_ID = "legacy-openai"
        const val LEGACY_GEMINI_ID = "legacy-gemini"
        const val LEGACY_ANTHROPIC_ID = "legacy-anthropic"
    }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<ProviderHubState> = _state.asStateFlow()

    private fun loadInitialState(): ProviderHubState {
        migrateLegacyIfNeeded()
        return readState()
    }

    private fun migrateLegacyIfNeeded() {
        if (prefs.getBoolean(KEY_LEGACY_MIGRATED, false)) return
        val existing = parseConnections(prefs.getString(KEY_CONNECTIONS, null))
        val migrated = existing.toMutableList()
        var nextPriority = (migrated.maxOfOrNull { it.priority } ?: 0) + 10

        val legacyGemini = apiKeyStore.geminiKey().trim()
        if (legacyGemini.isNotEmpty() && migrated.none { it.id == LEGACY_GEMINI_ID }) {
            apiKeyStore.setConnectionKey(LEGACY_GEMINI_ID, legacyGemini)
            migrated.add(
                ProviderConnection(
                    id = LEGACY_GEMINI_ID,
                    name = "Google Gemini (مرّحل)",
                    presetId = "gemini",
                    protocol = ProviderProtocol.GEMINI,
                    baseUrl = "https://generativelanguage.googleapis.com",
                    defaultModel = "gemini-2.5-flash",
                    enabled = true,
                    allowAutoFailover = true,
                    priority = nextPriority,
                    costTier = CostTier.FREE,
                    requiresKey = true,
                    maskedKeyHint = apiKeyStore.maskedKeyHint(legacyGemini)
                )
            )
            nextPriority += 10
        }

        val legacyOpenAi = apiKeyStore.openAiKey().trim()
        if (legacyOpenAi.isNotEmpty() && migrated.none { it.id == LEGACY_OPENAI_ID }) {
            apiKeyStore.setConnectionKey(LEGACY_OPENAI_ID, legacyOpenAi)
            val baseUrl = apiKeyStore.openAiBaseUrl().trim().ifBlank { ApiKeyStore.DEFAULT_OPENAI_URL }
            val model = apiKeyStore.openAiModel().trim().ifBlank { ApiKeyStore.DEFAULT_OPENAI_MODEL }
            migrated.add(
                ProviderConnection(
                    id = LEGACY_OPENAI_ID,
                    name = "OpenAI-Compatible (مرّحل)",
                    presetId = if (baseUrl.contains("openrouter.ai")) "openrouter" else "openai",
                    protocol = ProviderProtocol.OPENAI_COMPAT,
                    baseUrl = baseUrl,
                    defaultModel = model,
                    enabled = true,
                    allowAutoFailover = false,
                    priority = nextPriority,
                    costTier = if (model.endsWith(":free")) CostTier.FREE else CostTier.UNKNOWN,
                    requiresKey = true,
                    maskedKeyHint = apiKeyStore.maskedKeyHint(legacyOpenAi)
                )
            )
            nextPriority += 10
        }

        val legacyAnthropic = apiKeyStore.anthropicKey().trim()
        if (legacyAnthropic.isNotEmpty() && migrated.none { it.id == LEGACY_ANTHROPIC_ID }) {
            apiKeyStore.setConnectionKey(LEGACY_ANTHROPIC_ID, legacyAnthropic)
            val baseUrl = apiKeyStore.anthropicBaseUrl().trim().ifBlank { ApiKeyStore.DEFAULT_ANTHROPIC_URL }
            val model = apiKeyStore.anthropicModel().trim().ifBlank { ApiKeyStore.DEFAULT_ANTHROPIC_MODEL }
            migrated.add(
                ProviderConnection(
                    id = LEGACY_ANTHROPIC_ID,
                    name = "Anthropic Claude (مرّحل)",
                    presetId = "anthropic",
                    protocol = ProviderProtocol.ANTHROPIC,
                    baseUrl = baseUrl,
                    defaultModel = model,
                    enabled = true,
                    allowAutoFailover = false,
                    priority = nextPriority,
                    costTier = CostTier.PAID,
                    requiresKey = true,
                    maskedKeyHint = apiKeyStore.maskedKeyHint(legacyAnthropic)
                )
            )
        }

        prefs.edit()
            .putString(KEY_CONNECTIONS, serializeConnections(migrated))
            .putBoolean(KEY_LEGACY_MIGRATED, true)
            .apply()
    }

    private fun readState(): ProviderHubState {
        val connections = parseConnections(prefs.getString(KEY_CONNECTIONS, null))
            .sortedWith(compareBy<ProviderConnection> { it.priority }.thenBy { it.createdAt })
        val mode = prefs.getString(KEY_CHAT_MODE, null)
            ?.let { runCatching { ChatSelectionMode.valueOf(it) }.getOrNull() }
            ?: ChatSelectionMode.MANUAL
        val policy = prefs.getString(KEY_ROUTING_POLICY, null)
            ?.let { runCatching { ProviderRoutingPolicy.valueOf(it) }.getOrNull() }
            ?: ProviderRoutingPolicy.FREE_ONLY
        val selectedId = prefs.getString(KEY_SELECTED_CONN, "") ?: ""
        val selectedModel = prefs.getString(KEY_SELECTED_MODEL, "") ?: ""
        val taskMap = parseTaskMap(prefs.getString(KEY_TASK_CONNECTIONS, null))
        return ProviderHubState(
            connections = connections,
            chatSelectionMode = mode,
            routingPolicy = policy,
            selectedConnectionId = selectedId,
            selectedModelId = selectedModel,
            taskConnections = taskMap
        )
    }

    private fun persistConnections(list: List<ProviderConnection>) {
        val sorted = list.sortedWith(compareBy<ProviderConnection> { it.priority }.thenBy { it.createdAt })
        prefs.edit().putString(KEY_CONNECTIONS, serializeConnections(sorted)).apply()
        _state.value = _state.value.copy(connections = sorted)
    }

    fun listConnections(): List<ProviderConnection> = _state.value.connections

    fun getConnection(id: String): ProviderConnection? =
        _state.value.connections.firstOrNull { it.id == id }

    /**
     * Save or update a connection. If [newApiKey] is non-null, updates the encrypted key store
     * and masked key hint; if null, preserves any existing stored key.
     */
    fun upsert(connection: ProviderConnection, newApiKey: String? = null): ProviderConnection {
        val current = _state.value.connections.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == connection.id }
        val finalPriority = if (existingIdx >= 0) {
            connection.priority
        } else {
            val maxPriority = current.maxOfOrNull { it.priority } ?: 0
            if (connection.priority == 100 && current.isNotEmpty()) maxPriority + 10 else connection.priority
        }

        val hint = if (newApiKey != null) {
            apiKeyStore.setConnectionKey(connection.id, newApiKey)
            apiKeyStore.maskedKeyHint(newApiKey)
        } else {
            val stored = apiKeyStore.connectionKey(connection.id)
            if (stored.isNotBlank()) apiKeyStore.maskedKeyHint(stored) else connection.maskedKeyHint
        }

        val saved = connection.copy(priority = finalPriority, maskedKeyHint = hint)
        if (existingIdx >= 0) current[existingIdx] = saved else current.add(saved)
        persistConnections(current)
        return saved
    }

    fun delete(connectionId: String) {
        apiKeyStore.removeConnectionKey(connectionId)
        val remaining = _state.value.connections.filterNot { it.id == connectionId }
        persistConnections(remaining)
        if (_state.value.selectedConnectionId == connectionId) {
            setSelectedConnection("", "")
        }
    }

    fun setEnabled(connectionId: String, enabled: Boolean) {
        val updated = _state.value.connections.map {
            if (it.id == connectionId) it.copy(enabled = enabled) else it
        }
        persistConnections(updated)
    }

    fun setAllowAutoFailover(connectionId: String, allow: Boolean) {
        val updated = _state.value.connections.map {
            if (it.id == connectionId) it.copy(allowAutoFailover = allow) else it
        }
        persistConnections(updated)
    }

    fun updateHealth(
        connectionId: String,
        health: ConnectionHealth,
        error: String = "",
        checkedAt: Long = System.currentTimeMillis(),
        models: List<String>? = null
    ) {
        val updated = _state.value.connections.map { conn ->
            if (conn.id == connectionId) {
                conn.copy(
                    health = health,
                    lastCheckedAt = checkedAt,
                    lastError = error,
                    availableModels = models ?: conn.availableModels
                )
            } else conn
        }
        persistConnections(updated)
    }

    fun movePriority(connectionId: String, moveUp: Boolean) {
        val list = _state.value.connections.toMutableList()
        val index = list.indexOfFirst { it.id == connectionId }
        if (index < 0) return
        val target = if (moveUp) index - 1 else index + 1
        if (target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        val reindexed = list.mapIndexed { idx, conn -> conn.copy(priority = (idx + 1) * 10) }
        persistConnections(reindexed)
    }

    fun reorderPriorities(orderedIds: List<String>) {
        val byId = _state.value.connections.associateBy { it.id }
        val ordered = mutableListOf<ProviderConnection>()
        orderedIds.forEach { id -> byId[id]?.let { ordered.add(it) } }
        _state.value.connections.forEach { conn ->
            if (ordered.none { it.id == conn.id }) ordered.add(conn)
        }
        val reindexed = ordered.mapIndexed { idx, conn -> conn.copy(priority = (idx + 1) * 10) }
        persistConnections(reindexed)
    }

    fun setChatSelectionMode(mode: ChatSelectionMode) {
        prefs.edit().putString(KEY_CHAT_MODE, mode.name).apply()
        _state.value = _state.value.copy(chatSelectionMode = mode)
    }

    fun setRoutingPolicy(policy: ProviderRoutingPolicy) {
        prefs.edit().putString(KEY_ROUTING_POLICY, policy.name).apply()
        _state.value = _state.value.copy(routingPolicy = policy)
    }

    fun setSelectedConnection(connectionId: String, modelId: String = "") {
        prefs.edit()
            .putString(KEY_SELECTED_CONN, connectionId)
            .putString(KEY_SELECTED_MODEL, modelId)
            .apply()
        _state.value = _state.value.copy(
            selectedConnectionId = connectionId,
            selectedModelId = modelId
        )
    }

    /** Assigns a preferred connection for a specific task type (blank clears override). */
    fun setTaskConnection(task: ProviderTaskType, connectionId: String) {
        val updated = _state.value.taskConnections.toMutableMap()
        if (connectionId.isBlank()) updated.remove(task.key) else updated[task.key] = connectionId
        val obj = JSONObject()
        updated.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_TASK_CONNECTIONS, obj.toString()).apply()
        _state.value = _state.value.copy(taskConnections = updated)
    }

    /** Resolves the enabled connection for a task, falling back to null if unset or disabled. */
    fun connectionForTask(task: ProviderTaskType): ProviderConnection? {
        val id = _state.value.taskConnections[task.key] ?: return null
        return getConnection(id)?.takeIf { it.enabled }
    }

    private fun parseTaskMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "")
                    if (v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    /**
     * Exports connection metadata and routing policy as JSON WITHOUT any API keys
     * or masked key hints, safe for sharing or transferring between devices.
     */
    fun exportConnectionsJsonWithoutKeys(): String {
        val sanitized = _state.value.connections.map {
            it.copy(
                maskedKeyHint = "",
                health = ConnectionHealth.UNTESTED,
                lastCheckedAt = 0L,
                lastError = ""
            )
        }
        val root = JSONObject()
            .put("version", 1)
            .put("routingPolicy", _state.value.routingPolicy.name)
            .put("connections", JSONArray(serializeConnections(sanitized)))
        return root.toString(2)
    }

    /**
     * Imports connections from a key-free JSON export, skipping invalid URLs
     * and preserving any existing keys for matching connection IDs.
     * Returns the number of imported/updated connections.
     */
    fun importConnectionsJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        val policyName = root.optString("routingPolicy", "")
        if (policyName.isNotBlank()) {
            runCatching { ProviderRoutingPolicy.valueOf(policyName) }
                .getOrNull()?.let { setRoutingPolicy(it) }
        }
        val arr = root.optJSONArray("connections")
            ?: throw IllegalArgumentException("ملف الاستيراد لا يحتوي قائمة اتصالات صالحة.")
        val parsed = parseConnections(arr.toString())
        var count = 0
        parsed.forEach { conn ->
            if (conn.name.isNotBlank() && com.forgeprom.studio.domain.EndpointPolicy.isAllowed(conn.baseUrl)) {
                upsert(conn.copy(maskedKeyHint = ""), newApiKey = null)
                count++
            }
        }
        count
    }

    private fun serializeConnections(list: List<ProviderConnection>): String {
        val arr = JSONArray()
        list.forEach { c ->
            val obj = JSONObject()
                .put("id", c.id)
                .put("name", c.name)
                .put("presetId", c.presetId)
                .put("protocol", c.protocol.name)
                .put("baseUrl", c.baseUrl)
                .put("defaultModel", c.defaultModel)
                .put("enabled", c.enabled)
                .put("allowAutoFailover", c.allowAutoFailover)
                .put("priority", c.priority)
                .put("costTier", c.costTier.name)
                .put("requiresKey", c.requiresKey)
                .put("health", c.health.name)
                .put("lastCheckedAt", c.lastCheckedAt)
                .put("lastError", c.lastError)
                .put("maskedKeyHint", c.maskedKeyHint)
                .put("createdAt", c.createdAt)
            val modelsArr = JSONArray()
            c.availableModels.forEach { modelsArr.put(it) }
            obj.put("availableModels", modelsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseConnections(raw: String?): List<ProviderConnection> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val models = mutableListOf<String>()
                    val mArr = o.optJSONArray("availableModels")
                    if (mArr != null) {
                        for (j in 0 until mArr.length()) {
                            val m = mArr.optString(j)
                            if (m.isNotBlank()) models.add(m)
                        }
                    }
                    add(
                        ProviderConnection(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            presetId = o.optString("presetId", ProviderPresets.CUSTOM_ID),
                            protocol = runCatching { ProviderProtocol.valueOf(o.optString("protocol")) }
                                .getOrDefault(ProviderProtocol.OPENAI_COMPAT),
                            baseUrl = o.optString("baseUrl"),
                            defaultModel = o.optString("defaultModel"),
                            enabled = o.optBoolean("enabled", true),
                            allowAutoFailover = o.optBoolean("allowAutoFailover", false),
                            priority = o.optInt("priority", 100),
                            costTier = runCatching { CostTier.valueOf(o.optString("costTier")) }
                                .getOrDefault(CostTier.UNKNOWN),
                            requiresKey = o.optBoolean("requiresKey", true),
                            health = runCatching { ConnectionHealth.valueOf(o.optString("health")) }
                                .getOrDefault(ConnectionHealth.UNTESTED),
                            lastCheckedAt = o.optLong("lastCheckedAt", 0L),
                            lastError = o.optString("lastError", ""),
                            maskedKeyHint = o.optString("maskedKeyHint", ""),
                            availableModels = models,
                            createdAt = o.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
