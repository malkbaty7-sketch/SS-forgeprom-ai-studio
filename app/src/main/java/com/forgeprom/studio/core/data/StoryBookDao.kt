package com.forgeprom.studio.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StoryBookDao {
    @Query("SELECT * FROM story_books ORDER BY updatedAt DESC, title ASC")
    fun books(): Flow<List<StoryBookEntity>>

    @Query("SELECT * FROM story_books ORDER BY updatedAt DESC, title ASC")
    suspend fun allBooksOnce(): List<StoryBookEntity>

    @Query("SELECT * FROM story_book_parts ORDER BY bookId ASC, partIndex ASC")
    suspend fun allPartsOnce(): List<StoryBookPartEntity>

    @Query("SELECT COUNT(*) FROM story_books")
    suspend fun bookCount(): Int

    @Query("SELECT COUNT(*) FROM story_book_parts")
    suspend fun partCount(): Int

    @Query("SELECT COALESCE(SUM(LENGTH(CAST(content AS BLOB))), 0) FROM story_book_parts")
    suspend fun contentBytes(): Long

    @Query(
        "SELECT * FROM story_books WHERE " +
            "(:promptId != 0 AND promptId = :promptId) OR " +
            "(:projectId != 0 AND projectId = :projectId) " +
            "ORDER BY updatedAt DESC"
    )
    fun forContext(projectId: Long, promptId: Long): Flow<List<StoryBookEntity>>

    @Query("SELECT * FROM story_books WHERE id = :id")
    suspend fun byId(id: String): StoryBookEntity?

    @Query("SELECT * FROM story_book_parts WHERE bookId = :bookId ORDER BY partIndex ASC")
    fun parts(bookId: String): Flow<List<StoryBookPartEntity>>

    @Query("SELECT * FROM story_book_parts WHERE bookId = :bookId ORDER BY partIndex ASC")
    suspend fun partsOnce(bookId: String): List<StoryBookPartEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBook(book: StoryBookEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertParts(parts: List<StoryBookPartEntity>)

    @Query("DELETE FROM story_books WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query(
        "DELETE FROM story_book_parts WHERE bookId IN (SELECT id FROM story_books " +
            "WHERE projectId = :projectId OR promptId IN " +
            "(SELECT id FROM prompts WHERE projectId = :projectId))"
    )
    suspend fun deletePartsForProject(projectId: Long)

    @Query(
        "DELETE FROM story_books WHERE projectId = :projectId OR promptId IN " +
            "(SELECT id FROM prompts WHERE projectId = :projectId)"
    )
    suspend fun deleteForProject(projectId: Long)

    @Transaction
    suspend fun replaceParts(book: StoryBookEntity, parts: List<StoryBookPartEntity>) {
        insertBook(book)
        insertParts(parts)
    }

    @Query("UPDATE story_books SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, title: String, now: Long = System.currentTimeMillis())

    // v2.0 — إشارات وملاحظات محلية على أجزاء الكتاب.
    @Query("SELECT * FROM story_book_bookmarks WHERE bookId = :bookId ORDER BY partIndex ASC, charOffset ASC, id ASC")
    fun bookmarks(bookId: String): Flow<List<StoryBookBookmarkEntity>>

    @Query("SELECT * FROM story_book_bookmarks ORDER BY bookId ASC, partIndex ASC, charOffset ASC, id ASC")
    suspend fun allBookmarksOnce(): List<StoryBookBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBookmark(bookmark: StoryBookBookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBookmarks(bookmarks: List<StoryBookBookmarkEntity>)

    @Query("DELETE FROM story_book_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)
}
