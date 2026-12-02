package com.forgeprom.studio.ui.state

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.data.StoryBookEntity
import com.forgeprom.studio.core.util.EpubBook
import com.forgeprom.studio.core.util.PdfExcerpt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Local, durable story-book library. Files are extracted on-device only. */
class StoryBooksViewModel(private val container: AppContainer) : ViewModel() {
    data class State(
        val books: List<StoryBookEntity> = emptyList(),
        val loading: Boolean = true,
        val busy: Boolean = false,
        val error: String? = null,
        val message: String? = null,
        val openBook: StoryBookEntity? = null,
        val openText: String = ""
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            container.storyBooks.books()
                .catch { _state.value = _state.value.copy(loading = false, error = "تعذّر تحميل مكتبة الكتب.") }
                .collect { books -> _state.value = _state.value.copy(books = books, loading = false, error = null) }
        }
    }

    fun importBook(
        context: Context,
        uri: Uri,
        pdf: Boolean,
        title: String,
        projectId: Long = 0,
        promptId: Long = 0
    ) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, message = null, error = null)
        viewModelScope.launch {
            try {
                val sourceName = displayName(context, uri).ifBlank { if (pdf) "book.pdf" else "book.epub" }
                val parts = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        if (pdf) PdfExcerpt.readBook(context, input) else EpubBook.read(input)
                    } ?: error("تعذّر فتح الملف")
                }
                val book = container.storyBooks.createFromParts(
                    title = title.ifBlank { sourceName.substringBeforeLast('.') },
                    parts = parts,
                    sourceName = sourceName,
                    sourceType = if (pdf) "pdf" else "epub",
                    projectId = projectId,
                    promptId = promptId
                )
                _state.value = _state.value.copy(
                    busy = false,
                    message = "حُفظ الكتاب محلياً: ${book.title} (${book.partCount} جزءاً)."
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    busy = false,
                    error = if (pdf)
                        "تعذّر حفظ PDF. يلزم ملف نصي غير مشفّر حتى 8 ميبيبايت و300 صفحة، وأن يتّسع نصّه."
                    else
                        "تعذّر حفظ EPUB. يلزم كتاب نصي غير محمي بترتيب قراءة صالح وضمن الحدود."
                )
            }
        }
    }

    fun openBook(book: StoryBookEntity) {
        _state.value = _state.value.copy(openBook = book, openText = "")
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { container.storyBooks.loadText(book.id) }
                _state.value = _state.value.copy(openText = text)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(openBook = null, error = "تعذّر فتح أجزاء الكتاب.")
            }
        }
    }

    fun closeBook() { _state.value = _state.value.copy(openBook = null, openText = "") }

    fun delete(bookId: String) {
        viewModelScope.launch {
            try {
                container.storyBooks.delete(bookId)
                if (_state.value.openBook?.id == bookId) closeBook()
                _state.value = _state.value.copy(message = "حُذف الكتاب المحلي.")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "تعذّر حذف الكتاب.")
            }
        }
    }

    fun rename(bookId: String, title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            try {
                container.storyBooks.rename(bookId, clean)
                _state.value = _state.value.copy(message = "أُعيدت تسمية الكتاب.")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "تعذّر تعديل اسم الكتاب.")
            }
        }
    }

    fun clearMessages() { _state.value = _state.value.copy(error = null, message = null) }

    private fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) return@runCatching cursor.getString(index).orEmpty()
                }
            }
        uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    }.getOrDefault("")
}
