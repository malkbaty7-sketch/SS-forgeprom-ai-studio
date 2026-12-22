package com.forgeprom.studio.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CinematicCharacterDao {
    @Query("SELECT * FROM cinematic_characters ORDER BY updatedAt DESC, id DESC")
    fun all(): Flow<List<CinematicCharacterEntity>>

    @Query("SELECT * FROM cinematic_characters ORDER BY updatedAt DESC, id DESC")
    suspend fun allOnce(): List<CinematicCharacterEntity>

    @Query("SELECT * FROM cinematic_characters WHERE id = :id")
    suspend fun byId(id: Long): CinematicCharacterEntity?

    @Insert
    suspend fun insert(character: CinematicCharacterEntity): Long

    @Update
    suspend fun update(character: CinematicCharacterEntity)

    @Query("DELETE FROM cinematic_characters WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CinematicEpisodeDao {
    @Query("SELECT * FROM cinematic_episodes ORDER BY updatedAt DESC, id DESC")
    fun all(): Flow<List<CinematicEpisodeEntity>>

    @Query("SELECT * FROM cinematic_episodes ORDER BY updatedAt DESC, id DESC")
    suspend fun allOnce(): List<CinematicEpisodeEntity>

    @Query("SELECT * FROM cinematic_episodes WHERE id = :id")
    suspend fun byId(id: Long): CinematicEpisodeEntity?

    @Insert
    suspend fun insert(episode: CinematicEpisodeEntity): Long

    @Update
    suspend fun update(episode: CinematicEpisodeEntity)

    @Query("DELETE FROM cinematic_episodes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CinematicShotDao {
    @Query("SELECT * FROM cinematic_shots WHERE episodeId = :episodeId ORDER BY position ASC, id ASC")
    fun forEpisode(episodeId: Long): Flow<List<CinematicShotEntity>>

    @Query("SELECT * FROM cinematic_shots WHERE episodeId = :episodeId ORDER BY position ASC, id ASC")
    suspend fun forEpisodeOnce(episodeId: Long): List<CinematicShotEntity>

    @Query("SELECT * FROM cinematic_shots ORDER BY episodeId, position ASC, id ASC")
    suspend fun allOnce(): List<CinematicShotEntity>

    @Insert
    suspend fun insert(shot: CinematicShotEntity): Long

    @Query("DELETE FROM cinematic_shots WHERE episodeId = :episodeId")
    suspend fun deleteForEpisode(episodeId: Long)
}
