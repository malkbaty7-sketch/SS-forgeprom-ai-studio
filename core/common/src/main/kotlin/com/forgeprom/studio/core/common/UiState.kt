package com.forgeprom.studio.core.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * Unified async UI state shared by app features.
 *
 * [Content] may carry a refresh flag so a screen can keep showing its data while
 * reloading. [Empty] is explicit so an empty database is not mistaken for loading.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
    data class Content<T>(val value: T, val refreshing: Boolean = false) : UiState<T>
}

fun <T> UiState<T>.valueOrNull(): T? = (this as? UiState.Content<T>)?.value

fun <T> Flow<T>.asUiState(isEmpty: (T) -> Boolean = { false }): Flow<UiState<T>> =
    map<T, UiState<T>> { value ->
        if (isEmpty(value)) UiState.Empty else UiState.Content(value)
    }.onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it.message ?: "Unexpected error", it)) }
