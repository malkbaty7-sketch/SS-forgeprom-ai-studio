package com.forgeprom.studio.core.cinematic

import androidx.room.withTransaction
import com.forgeprom.studio.core.data.CinematicCharacterEntity
import com.forgeprom.studio.core.data.CinematicEpisodeEntity
import com.forgeprom.studio.core.data.CinematicShotEntity
import com.forgeprom.studio.core.data.ForgepromDatabase
import com.forgeprom.studio.domain.AspectRatio
import com.forgeprom.studio.domain.CameraMove
import com.forgeprom.studio.domain.CharacterCard
import com.forgeprom.studio.domain.ClipDuration
import com.forgeprom.studio.domain.EpisodeBoard
import com.forgeprom.studio.domain.EraSetting
import com.forgeprom.studio.domain.SceneLight
import com.forgeprom.studio.domain.SceneMood
import com.forgeprom.studio.domain.ShotType
import com.forgeprom.studio.domain.StoryboardShot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * v1.8 — حفظ بطاقات الشخصيات ولوحات الحلقات محليًا في Room.
 * كل حفظ لوحة معاملة واحدة: لا حلقة بلا لقطاتها ولا لقطات يتيمة.
 */
class CinematicBoardRepository(private val db: ForgepromDatabase) {

    fun characters(): Flow<List<CharacterCard>> =
        db.cinematicCharacterDao().all().map { list -> list.map { it.toCard() } }

    fun episodes(): Flow<List<CinematicEpisodeEntity>> = db.cinematicEpisodeDao().all()

    /** إنشاء بطاقة أو تحديثها؛ التعديل يرفع إصدار البطاقة واحدًا. */
    suspend fun saveCharacter(card: CharacterCard): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (card.id == 0L) {
            db.cinematicCharacterDao().insert(
                card.toEntity(createdAt = now, updatedAt = now)
            )
        } else {
            val existing = db.cinematicCharacterDao().byId(card.id)
            if (existing == null) {
                db.cinematicCharacterDao().insert(
                    card.copy(id = 0).toEntity(createdAt = now, updatedAt = now)
                )
            } else {
                db.cinematicCharacterDao().update(
                    card.copy(version = existing.version + 1)
                        .toEntity(createdAt = existing.createdAt, updatedAt = now)
                )
                card.id
            }
        }
    }

    suspend fun deleteCharacter(id: Long) = withContext(Dispatchers.IO) {
        db.cinematicCharacterDao().delete(id)
    }

    /** حفظ لوحة كاملة كحلقة جديدة؛ يعيد معرّف الحلقة. */
    suspend fun saveBoard(board: EpisodeBoard): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val episodeId = db.cinematicEpisodeDao().insert(
                CinematicEpisodeEntity(
                    title = board.title,
                    aspect = board.aspect.name,
                    targetSeconds = board.targetSeconds,
                    createdAt = if (board.createdAt > 0) board.createdAt else now,
                    updatedAt = now
                )
            )
            board.shots.forEachIndexed { index, shot ->
                db.cinematicShotDao().insert(shot.toEntity(episodeId, index, now))
            }
            episodeId
        }
    }

    /** تحميل لوحة محفوظة مع بطاقات الشخصيات التي تشير إليها لقطاتها. */
    suspend fun loadBoard(episodeId: Long): EpisodeBoard? = withContext(Dispatchers.IO) {
        val episode = db.cinematicEpisodeDao().byId(episodeId) ?: return@withContext null
        val shots = db.cinematicShotDao().forEpisodeOnce(episodeId)
        val characterIds = shots.map { it.characterCardId }.filter { it != 0L }.distinct()
        val characters = characterIds.mapNotNull { db.cinematicCharacterDao().byId(it)?.toCard() }
        EpisodeBoard(
            title = episode.title,
            aspect = enumOr(episode.aspect, AspectRatio.VERTICAL_9_16),
            targetSeconds = episode.targetSeconds,
            shots = shots.map { it.toShot() },
            characters = characters,
            createdAt = episode.createdAt,
            updatedAt = episode.updatedAt
        )
    }

    suspend fun deleteEpisode(episodeId: Long) = withContext(Dispatchers.IO) {
        // حذف الحلقة يحذف لقطاتها بتتابع FK؛ البطاقات تبقى للاستعمال مجددًا.
        db.cinematicEpisodeDao().delete(episodeId)
    }

    /**
     * استيراد حزمة حلقة: بطاقات مطابقة (اسم+وصف) يعاد استعمالها،
     * والجديدة تُنشأ، ثم تُحفظ اللوحة بمعرّفات معاد ربطها.
     */
    suspend fun importBoard(board: EpisodeBoard): Long = withContext(Dispatchers.IO) {
        val existing = db.cinematicCharacterDao().allOnce()
        val idMap = HashMap<Long, Long>()
        board.characters.forEach { card ->
            val match = existing.firstOrNull {
                it.nameAr == card.nameAr && it.descriptionEn == card.descriptionEn
            }
            val savedId = match?.id ?: saveCharacter(card.copy(id = 0))
            if (card.id != 0L) idMap[card.id] = savedId
        }
        val remapped = board.copy(
            shots = board.shots.map { shot ->
                shot.copy(characterCardId = idMap[shot.characterCardId] ?: 0L)
            },
            characters = board.characters.map { card ->
                card.copy(id = idMap[card.id] ?: card.id)
            }
        )
        saveBoard(remapped)
    }
}

private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: fallback

internal fun CinematicCharacterEntity.toCard(): CharacterCard = CharacterCard(
    id = id, nameAr = nameAr, descriptionEn = descriptionEn, wardrobeEn = wardrobeEn,
    modestDress = modestDress, visualReference = visualReference, version = version,
    createdAt = createdAt, updatedAt = updatedAt
)

internal fun CharacterCard.toEntity(createdAt: Long, updatedAt: Long): CinematicCharacterEntity =
    CinematicCharacterEntity(
        id = id, nameAr = nameAr, descriptionEn = descriptionEn, wardrobeEn = wardrobeEn,
        modestDress = modestDress, visualReference = visualReference, version = version,
        createdAt = createdAt, updatedAt = updatedAt
    )

internal fun StoryboardShot.toEntity(episodeId: Long, position: Int, now: Long): CinematicShotEntity =
    CinematicShotEntity(
        episodeId = episodeId, position = position, ideaAr = ideaAr, subjectEn = subjectEn,
        characterCardId = characterCardId, duration = duration.name, shot = shot.name,
        camera = camera.name, light = light.name, era = era.name, mood = mood.name,
        liveMotion = liveMotion, modestDress = modestDress, noOnScreenText = noOnScreenText,
        voiceoverAr = voiceoverAr, transitionAr = transitionAr,
        createdAt = now, updatedAt = now
    )

internal fun CinematicShotEntity.toShot(): StoryboardShot = StoryboardShot(
    ideaAr = ideaAr, subjectEn = subjectEn, characterCardId = characterCardId,
    duration = enumOr(duration, ClipDuration.S10),
    shot = enumOr(shot, ShotType.WIDE),
    camera = enumOr(camera, CameraMove.PUSH_IN),
    light = enumOr(light, SceneLight.GOLDEN_HOUR),
    era = enumOr(era, EraSetting.ANCIENT_YEMEN),
    mood = enumOr(mood, SceneMood.EPIC),
    liveMotion = liveMotion, modestDress = modestDress, noOnScreenText = noOnScreenText,
    voiceoverAr = voiceoverAr, transitionAr = transitionAr
)
