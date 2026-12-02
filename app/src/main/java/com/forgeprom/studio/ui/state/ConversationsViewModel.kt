package com.forgeprom.studio.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.data.ProjectConversationEntity
import com.forgeprom.studio.core.data.ProjectMessageEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConversationsViewModel(private val container: AppContainer) : ViewModel() {
    private val conversationDao = container.db.projectConversationDao()
    private val messageDao = container.db.projectMessageDao()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _retry = MutableStateFlow(0)
    private val conversationStates =
        mutableMapOf<Long, StateFlow<UiState<List<ProjectConversationEntity>>>>()
    private val messageStates = mutableMapOf<Long, StateFlow<UiState<List<ProjectMessageEntity>>>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun conversations(projectId: Long): StateFlow<UiState<List<ProjectConversationEntity>>> =
        conversationStates.getOrPut(projectId) {
            _retry.flatMapLatest {
                conversationDao.forProject(projectId)
                    .map<List<ProjectConversationEntity>, UiState<List<ProjectConversationEntity>>> {
                        if (it.isEmpty()) UiState.Empty else UiState.Content(it)
                    }
                    .catch { emit(UiState.Error(it.message ?: "تعذّر تحميل المحادثات")) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
        }

    fun retry() { _retry.value++ }

    fun messages(conversationId: Long): StateFlow<UiState<List<ProjectMessageEntity>>> =
        messageStates.getOrPut(conversationId) {
            messageDao.forConversation(conversationId)
                .map<List<ProjectMessageEntity>, UiState<List<ProjectMessageEntity>>> {
                    UiState.Content(it)
                }
                .catch { emit(UiState.Error(it.message ?: "تعذّر تحميل الرسائل")) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
        }

    fun createConversation(projectId: Long, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onCreated(conversationDao.insert(ProjectConversationEntity(projectId = projectId)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "تعذّر إنشاء المحادثة. أعد المحاولة."
            }
        }
    }

    fun deleteConversation(conversation: ProjectConversationEntity) {
        viewModelScope.launch {
            try {
                conversationDao.delete(conversation.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "تعذّر حذف المحادثة. أعد المحاولة."
            }
        }
    }

    fun clearError() { _error.value = null }
}
