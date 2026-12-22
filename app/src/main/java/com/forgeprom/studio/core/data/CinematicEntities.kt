package com.forgeprom.studio.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** v1.8 — بطاقة شخصية سينمائية محفوظة تعاد حرفيًا في كل لقطة. */
@Entity(
    tableName = "cinematic_characters",
    indices = [Index(value = ["updatedAt"])]
)
data class CinematicCharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameAr: String,
    val descriptionEn: String = "",
    val wardrobeEn: String = "",
    val modestDress: Boolean = true,
    val visualReference: String = "",
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** v1.8 — حلقة سينمائية: لوحة لقطات بزمن مستهدف (افتراضيًا 200 ثانية). */
@Entity(
    tableName = "cinematic_episodes",
    indices = [Index(value = ["updatedAt"])]
)
data class CinematicEpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val aspect: String = "VERTICAL_9_16",
    val targetSeconds: Int = 200,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** v1.8 — لقطة مرتبة داخل حلقة؛ رمزها SH01..SH20 من موضعها. */
@Entity(
    tableName = "cinematic_shots",
    foreignKeys = [ForeignKey(
        entity = CinematicEpisodeEntity::class,
        parentColumns = ["id"],
        childColumns = ["episodeId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["episodeId", "position"]),
        Index(value = ["characterCardId"])
    ]
)
data class CinematicShotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val episodeId: Long,
    val position: Int,
    val ideaAr: String,
    val subjectEn: String = "",
    /** 0 = بلا بطاقة شخصية؛ لا FK حتى لا يمنع حذف بطاقة من بقاء اللقطة. */
    val characterCardId: Long = 0,
    val duration: String = "S10",
    val shot: String = "WIDE",
    val camera: String = "PUSH_IN",
    val light: String = "GOLDEN_HOUR",
    val era: String = "ANCIENT_YEMEN",
    val mood: String = "EPIC",
    val liveMotion: Boolean = true,
    val modestDress: Boolean = true,
    val noOnScreenText: Boolean = true,
    val voiceoverAr: String = "",
    val transitionAr: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
