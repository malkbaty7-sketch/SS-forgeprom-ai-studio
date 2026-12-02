package com.forgeprom.studio.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Independent, durable book project. It is not tied to the transient scene
 * dialog or a gateway index, so notes/extractions survive across prompts.
 */
@Entity(
    tableName = "story_books",
    indices = [
        Index(value = ["projectId", "promptId"]),
        Index(value = ["updatedAt"])
    ]
)
data class StoryBookEntity(
    @PrimaryKey val id: String,
    val projectId: Long = 0,
    val promptId: Long = 0,
    val title: String,
    val sourceName: String = "",
    val sourceType: String = "text",
    val partCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "story_book_parts",
    primaryKeys = ["bookId", "partIndex"],
    foreignKeys = [ForeignKey(
        entity = StoryBookEntity::class,
        parentColumns = ["id"],
        childColumns = ["bookId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("bookId")]
)
data class StoryBookPartEntity(
    val bookId: String,
    val partIndex: Int,
    val content: String
)
