package com.forgeprom.studio.core.story

import androidx.room.withTransaction
import com.forgeprom.studio.core.data.ForgepromDatabase
import com.forgeprom.studio.core.data.StoryBookDao
import com.forgeprom.studio.core.data.StoryBookEntity
import com.forgeprom.studio.core.data.StoryBookBookmarkEntity
import com.forgeprom.studio.core.data.StoryBookPartEntity
import com.forgeprom.studio.domain.BookSearch
import com.forgeprom.studio.core.util.StoryBookParts
import java.util.UUID

/** Repository for durable, independent book projects. */
class StoryBookRepository(
    private val db: ForgepromDatabase,
    private val dao: StoryBookDao = db.storyBookDao()
) {
    fun books() = dao.books()
    fun forContext(projectId: Long, promptId: Long) = dao.forContext(projectId, promptId)
    fun parts(bookId: String) = dao.parts(bookId)
    suspend fun loadParts(bookId: String): List<String> = dao.partsOnce(bookId).map { it.content }

    suspend fun createFromText(
        title: String,
        text: String,
        sourceName: String = "",
        sourceType: String = "text",
        projectId: Long = 0,
        promptId: Long = 0,
        id: String = UUID.randomUUID().toString()
    ): StoryBookEntity = createFromParts(
        title = title,
        parts = StoryBookParts.split(text),
        sourceName = sourceName,
        sourceType = sourceType,
        projectId = projectId,
        promptId = promptId,
        id = id
    )

    /** Stores already-bounded extracted parts (PDF/EPUB) without re-splitting them. */
    suspend fun createFromParts(
        title: String,
        parts: List<String>,
        sourceName: String = "",
        sourceType: String = "text",
        projectId: Long = 0,
        promptId: Long = 0,
        id: String = UUID.randomUUID().toString()
    ): StoryBookEntity {
        val cleanParts = parts.filter { it.isNotBlank() }
        require(cleanParts.isNotEmpty()) { "لا يوجد نص قابل للحفظ" }
        require(cleanParts.size <= MAX_PARTS) { "عدد أجزاء الكتاب يتجاوز الحد" }
        require(cleanParts.sumOf { it.length.toLong() } <= MAX_BOOK_CHARS) { "نص الكتاب يتجاوز الحد" }
        val now = System.currentTimeMillis()
        val book = StoryBookEntity(
            id = id,
            projectId = projectId,
            promptId = promptId,
            title = title.trim().ifBlank { sourceName.ifBlank { "كتاب بلا عنوان" } }.take(200),
            sourceName = sourceName.take(200),
            sourceType = sourceType.take(32),
            partCount = cleanParts.size,
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            dao.replaceParts(book, cleanParts.mapIndexed { index, content ->
                StoryBookPartEntity(book.id, index + 1, content)
            })
        }
        return book
    }

    suspend fun loadText(bookId: String): String =
        dao.partsOnce(bookId).joinToString("\n") { it.content }

    // v2.0 — بحث محلي بسياق وإشارات؛ لا يغادر النص الجهاز.
    suspend fun search(bookId: String, query: String): List<BookSearch.Hit> =
        BookSearch.search(loadParts(bookId), query)

    fun bookmarks(bookId: String) = dao.bookmarks(bookId)

    suspend fun addBookmark(
        bookId: String,
        partIndex: Int,
        charOffset: Int,
        note: String,
        excerpt: String
    ): Long = dao.insertBookmark(
        StoryBookBookmarkEntity(
            bookId = bookId,
            partIndex = partIndex.coerceAtLeast(1),
            charOffset = charOffset.coerceAtLeast(0),
            note = note.trim().take(1000),
            excerpt = excerpt.trim().take(500)
        )
    )

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun delete(bookId: String) = dao.deleteBook(bookId)
    suspend fun rename(bookId: String, title: String) = dao.rename(bookId, title.trim().take(200))

    private companion object {
        const val MAX_PARTS = 1000
        const val MAX_BOOK_CHARS = 10_000_000L
    }
}
