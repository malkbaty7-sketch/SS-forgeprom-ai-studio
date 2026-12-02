package com.forgeprom.studio.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSizeTest {

    @Test
    fun `utf8 length counts Arabic and supplementary characters`() {
        assertEquals(1L, SimpleJson.utf8Length("A"))
        assertEquals(2L, SimpleJson.utf8Length("ا"))
        assertEquals(4L, SimpleJson.utf8Length("🎬"))
        assertEquals(7L, SimpleJson.utf8Length("A" + "ا" + "🎬"))
    }

    @Test
    fun `bounded writer rejects crossing byte boundary`() {
        val json = SimpleJson.stringifyLimited(mapOf("text" to "ا".repeat(10)), 31)
        assertEquals(31L, SimpleJson.utf8Length(json))
        assertTrue(
            runCatching { SimpleJson.stringifyLimited(mapOf("text" to "ا".repeat(10)), 30) }
                .exceptionOrNull() is JsonSizeLimitException
        )
    }

    @Test
    fun `bounded writer counts surrogate pair across appends`() {
        val exact = SimpleJson.stringifyLimited(mapOf("text" to "🎬"), 15)
        assertEquals(15L, SimpleJson.utf8Length(exact))
        assertTrue(
            runCatching { SimpleJson.stringifyLimited(mapOf("text" to "🎬"), 14) }.isFailure
        )
    }

    @Test
    fun `book content guard rejects oversized books before serializing`() {
        val document = BackupDocument(
            exportedAt = "now",
            storyBooks = listOf(BackupStoryBook(id = "book-1", title = "كتاب", partCount = 1)),
            storyBookParts = listOf(
                BackupStoryBookPart("book-1", 1, "x".repeat(BackupRules.MAX_BOOK_PART_CHARS))
            )
        )
        val json = document.toJson()
        assertTrue(SimpleJson.utf8Length(json) <= BackupRules.MAX_FILE_BYTES)
        val oversized = document.copy(
            storyBookParts = List(BackupRules.MAX_FILE_BYTES / BackupRules.MAX_BOOK_PART_CHARS + 1) { index ->
                BackupStoryBookPart("book-1", index + 1, "x".repeat(BackupRules.MAX_BOOK_PART_CHARS))
            }
        )
        assertTrue(runCatching { oversized.toJson() }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `backup json rejects whole document overflow`() {
        val huge = BackupDocument(
            exportedAt = "now",
            projects = List(BackupRules.MAX_PROJECTS) { index ->
                BackupProject(
                    id = index.toLong() + 1,
                    name = "مشروع $index",
                    description = "وصف".repeat(1000),
                    createdAt = index.toLong() + 1
                )
            }
        )
        val result = runCatching { huge.toJson() }
        assertTrue(result.exceptionOrNull() is JsonSizeLimitException)
    }
}
