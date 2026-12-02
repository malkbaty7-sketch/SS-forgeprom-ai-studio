package com.forgeprom.studio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.data.PromptVersionEntity
import com.forgeprom.studio.core.editor.EditorDraft
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Editor draft/lifecycle/persistence state, lifted out of the composable. */
class EditorViewModel(private val container: AppContainer) : ViewModel() {
    private val promptDao = container.db.promptDao()
    private val versionDao = container.db.promptVersionDao()

    data class State(
        val prompt: PromptEntity? = null,
        val load: UiState<PromptEntity> = UiState.Loading,
        val title: String = "",
        val content: String = "",
        val autosavedAt: Long? = null,
        val pendingDraft: EditorDraft? = null,
        val saved: Boolean = false,
        val saveError: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private val _versions = MutableStateFlow<List<PromptVersionEntity>>(emptyList())
    val versions: StateFlow<List<PromptVersionEntity>> = _versions.asStateFlow()

    private var promptId: Long = 0
    private var original: PromptEntity? = null
    private var autosaveJob: Job? = null
    private var versionsJob: Job? = null

    fun load(id: Long) {
        if (promptId == id && _state.value.load is UiState.Content) return
        promptId = id
        viewModelScope.launch {
            _state.value = State(load = UiState.Loading)
            try {
                val prompt = promptDao.byId(id)
                if (prompt == null) {
                    _state.value = State(load = UiState.Empty)
                    return@launch
                }
                original = prompt
                versionsJob?.cancel()
                versionsJob = viewModelScope.launch {
                    versionDao.recent(id).collect { _versions.value = it }
                }
                val stored = container.drafts.load(id)
                val pending = if (stored != null && stored.content == prompt.content && stored.title.trim() == prompt.title) {
                    container.drafts.clear(id)
                    null
                } else stored
                _state.value = State(
                    prompt = prompt,
                    load = UiState.Content(prompt),
                    title = prompt.title,
                    content = prompt.content,
                    pendingDraft = pending
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = State(load = UiState.Error(e.message ?: "تعذّر تحميل الموجّه", e))
            }
        }
    }

    fun updateTitle(title: String) {
        _state.value = _state.value.copy(title = title, saved = false)
        autosave()
    }

    fun updateContent(content: String) {
        _state.value = _state.value.copy(content = content, saved = false)
        autosave()
    }

    fun restoreDraft() {
        val draft = _state.value.pendingDraft ?: return
        _state.value = _state.value.copy(
            title = draft.title,
            content = draft.content,
            pendingDraft = null,
            saved = false
        )
    }

    fun discardDraft() {
        container.drafts.clear(promptId)
        _state.value = _state.value.copy(pendingDraft = null)
    }

    fun hasUnsavedChanges(): Boolean {
        val original = original ?: return false
        return _state.value.content != original.content || _state.value.title.trim() != original.title
    }

    fun persistOnLeave() {
        val original = original ?: return
        if (_state.value.content != original.content || _state.value.title.trim() != original.title) {
            container.drafts.save(promptId, _state.value.title.trim(), _state.value.content)
        }
    }

    fun save(onDone: () -> Unit) {
        val original = original ?: return
        viewModelScope.launch {
            try {
                val updated = original.copy(
                    title = _state.value.title.trim().ifBlank { "موجّه Forgeprom" },
                    content = _state.value.content,
                    updatedAt = System.currentTimeMillis()
                )
                container.db.withTransaction {
                    promptDao.update(updated)
                    if (updated.content != original.content || updated.title != original.title) {
                        versionDao.insert(
                            PromptVersionEntity(
                                promptId = original.id,
                                title = updated.title,
                                content = updated.content,
                                createdAt = updated.updatedAt
                            )
                        )
                        versionDao.trim(original.id, 20)
                    }
                }
                container.drafts.clear(original.id)
                container.logActivity("editor", "تعديل موجه: " + updated.title)
                this@EditorViewModel.original = updated
                _state.value = _state.value.copy(
                    prompt = updated,
                    saved = true,
                    saveError = false
                )
                onDone()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(saveError = true)
            }
        }
    }

    private fun autosave() {
        val original = original ?: return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            if (_state.value.content == original.content && _state.value.title.trim() == original.title) return@launch
            container.drafts.save(promptId, _state.value.title.trim(), _state.value.content)
            _state.value = _state.value.copy(autosavedAt = System.currentTimeMillis())
        }
    }

    private companion object { const val AUTOSAVE_DELAY_MS = 1_500L }
}
