package com.forgeprom.studio.core.backup

import androidx.room.withTransaction
import com.forgeprom.studio.core.data.AnalysisEntity
import com.forgeprom.studio.core.data.CinematicCharacterEntity
import com.forgeprom.studio.core.data.CinematicEpisodeEntity
import com.forgeprom.studio.core.data.CinematicShotEntity
import com.forgeprom.studio.core.data.EditorFileEntity
import com.forgeprom.studio.core.data.ForgepromDatabase
import com.forgeprom.studio.core.data.ImageAnalysisEntity
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.data.ProjectConversationEntity
import com.forgeprom.studio.core.data.ProjectMessageEntity
import com.forgeprom.studio.core.data.StoryBookEntity
import com.forgeprom.studio.core.data.StoryBookPartEntity
import com.forgeprom.studio.domain.ArabicSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime

/** نتيجة الاستعادة: ما أُضيف فعلاً وما تُجوهل لأنه موجود مسبقاً. */
data class RestoreReport(
    val projectsRestored: Int = 0,
    val promptsRestored: Int = 0,
    val attachmentsRestored: Int = 0,
    val projectsSkipped: Int = 0,
    val booksRestored: Int = 0,
    val booksSkipped: Int = 0,
    val cinematicRestored: Int = 0,
    val cinematicSkipped: Int = 0,
    val planSummaryAr: String = ""
) {
    val totalRestored: Int get() =
        projectsRestored + promptsRestored + attachmentsRestored + booksRestored + cinematicRestored
}

/**
 * معاينة استعادة قبل التطبيق: ما في الملف وما سيُضاف وما سيُتخطى،
 * محسوبة من خطة الاستيراد نفسها دون كتابة أي صف.
 */
data class BackupPreview(
    val exportedAt: String,
    val encrypted: Boolean,
    val projects: Int,
    val prompts: Int,
    val conversations: Int,
    val books: Int,
    val cinematicCharacters: Int,
    val cinematicEpisodes: Int,
    val cinematicShots: Int,
    val projectsToInsert: Int,
    val projectsSkipped: Int,
    val booksSkipped: Int,
    val cinematicSkipped: Int,
    /** v2.2 — ملخص خطة الدمج الكلي قبل التطبيق. */
    val planSummaryAr: String = ""
)

/**
 * نسخ احتياطي محلي كامل (تصدير/استعادة) بصيغة JSON.
 *
 * الاستعادة **دمج فقط**: لا تحذف شيئاً. تُتجاهل المشاريع الموجودة مسبقاً
 * (نفس الاسم وتاريخ الإنشاء) مع ملحقاتها، وتُعاد تسمية المعرّفات الداخلية
 * كي لا تتصادم مع بيانات المشاريع الحالية.
 */
class BackupRepository(private val db: ForgepromDatabase) {

    suspend fun exportJson(exportedAt: String = OffsetDateTime.now().toString()): String =
        withContext(Dispatchers.IO) {
            // Snapshot all collections in one transaction so a concurrent
            // project/book edit cannot produce a half-consistent file.
            db.withTransaction {
                val bookCount = db.storyBookDao().bookCount()
                val bookParts = db.storyBookDao().partCount()
                val bookBytes = db.storyBookDao().contentBytes()
                if (bookCount > BackupRules.MAX_BOOKS || bookParts > BackupRules.MAX_BOOK_PARTS ||
                    bookBytes > BackupRules.MAX_FILE_BYTES
                ) {
                    throw JsonSizeLimitException("Story books are too large for one backup")
                }
                val document = BackupDocument(
                    exportedAt = exportedAt,
                    projects = db.projectDao().allOnce().map { it.toBackup() },
                    prompts = db.promptDao().allOnce().map { it.toBackup() },
                    analyses = db.analysisDao().allOnce().map { it.toBackup() },
                    editorFiles = db.editorFileDao().allOnce().map { it.toBackup() },
                    imageAnalyses = db.imageAnalysisDao().allOnce().map { it.toBackup() },
                    conversations = db.projectConversationDao().allOnce().map { it.toBackup() },
                    messages = db.projectMessageDao().allOnce().map { it.toBackup() },
                    storyBooks = db.storyBookDao().allBooksOnce().map { it.toBackup() },
                    storyBookParts = db.storyBookDao().allPartsOnce().map { it.toBackup() },
                    storyBookBookmarks = db.storyBookDao().allBookmarksOnce().map { it.toBackup() },
                    cinematicCharacters = db.cinematicCharacterDao().allOnce().map { it.toBackup() },
                    cinematicEpisodes = db.cinematicEpisodeDao().allOnce().map { it.toBackup() },
                    cinematicShots = db.cinematicShotDao().allOnce().map { it.toBackup() }
                )
                document.toJson()
            }
        }

    /** تصدير مشفر بكلمة سر المستخدم؛ لا تُخزَّن كلمة السر في أي مكان. */
    suspend fun exportEncrypted(password: CharArray): String = withContext(Dispatchers.IO) {
        val exportedAt = OffsetDateTime.now().toString()
        EncryptedBackupCodec.encrypt(exportJson(exportedAt), password, exportedAt)
    }

    /** معاينة بلا تطبيق: أعداد الملف وخطة الدمج المتوقعة. */
    suspend fun previewRestore(document: BackupDocument, encrypted: Boolean): BackupPreview =
        withContext(Dispatchers.IO) {
            val existingByKey = db.projectDao().allOnce()
                .associateBy { projectKey(it.name, it.createdAt) }
            val existingBookIds = db.storyBookDao().allBooksOnce().mapTo(HashSet()) { it.id }
            val existingCharacters = db.cinematicCharacterDao().allOnce()
                .associateBy { it.nameAr + "|" + it.descriptionEn }
            val existingEpisodes = db.cinematicEpisodeDao().allOnce()
                .associateBy { ArabicSearch.normalize(it.title).trim() + "|" + it.createdAt }
            val plan = BackupImportPlan.from(
                document = document,
                existingBook = { it in existingBookIds },
                existingCharacter = { card ->
                    existingCharacters[card.nameAr + "|" + card.descriptionEn]?.id
                },
                existingEpisode = { episode ->
                    existingEpisodes[
                        ArabicSearch.normalize(episode.title).trim() + "|" + episode.createdAt
                    ]?.id
                },
                existingProject = { project ->
                    existingByKey[projectKey(project.name, project.createdAt)]?.id
                }
            )
            BackupPreview(
                exportedAt = document.exportedAt,
                encrypted = encrypted,
                projects = document.projects.size,
                prompts = document.prompts.size,
                conversations = document.conversations.size,
                books = document.storyBooks.size,
                cinematicCharacters = document.cinematicCharacters.size,
                cinematicEpisodes = document.cinematicEpisodes.size,
                cinematicShots = document.cinematicShots.size,
                projectsToInsert = plan.projectsToInsert.size,
                projectsSkipped = plan.projectsSkipped,
                booksSkipped = plan.booksSkipped,
                cinematicSkipped = plan.charactersSkipped + plan.episodesSkipped,
                planSummaryAr = plan.summaryAr()
            )
        }

    suspend fun restoreJson(text: String): RestoreReport =
        restoreDocument(BackupDocument.fromJson(text))

    suspend fun restoreDocument(document: BackupDocument): RestoreReport =
        withContext(Dispatchers.IO) {
        var projectsSkipped = 0
        var booksSkipped = 0

        db.withTransaction {
            val existingByKey = db.projectDao().allOnce()
                .associateBy { projectKey(it.name, it.createdAt) }
            val existingBookIds = db.storyBookDao().allBooksOnce().mapTo(HashSet()) { it.id }
            val existingCharacters = db.cinematicCharacterDao().allOnce()
                .associateBy { it.nameAr + "|" + it.descriptionEn }
            val existingEpisodes = db.cinematicEpisodeDao().allOnce()
                .associateBy { ArabicSearch.normalize(it.title).trim() + "|" + it.createdAt }
            val plan = BackupImportPlan.from(
                document = document,
                existingBook = { it in existingBookIds },
                existingCharacter = { card ->
                    existingCharacters[card.nameAr + "|" + card.descriptionEn]?.id
                },
                existingEpisode = { episode ->
                    existingEpisodes[
                        ArabicSearch.normalize(episode.title).trim() + "|" + episode.createdAt
                    ]?.id
                },
                existingProject = { project -> existingByKey[projectKey(project.name, project.createdAt)]?.id }
            )
            projectsSkipped = plan.projectsSkipped
            booksSkipped = plan.booksSkipped

            val projectIdMap = HashMap<Long, Long>()
            plan.projectsToInsert.forEach { planned ->
                projectIdMap[planned.id] = db.projectDao().insert(planned.copy(id = 0))
            }
            val promptIdMap = HashMap<Long, Long>()
            plan.promptsToInsert.forEach { planned ->
                val projectId = projectIdMap[planned.projectId] ?: return@forEach
                promptIdMap[planned.id] = db.promptDao().insert(
                    planned.copy(id = 0, projectId = projectId)
                )
            }
            plan.analysesToInsert.forEach { planned ->
                val projectId = projectIdMap[planned.projectId] ?: return@forEach
                db.analysisDao().insert(planned.copy(id = 0, projectId = projectId))
            }
            plan.editorFilesToInsert.forEach { planned ->
                val projectId = projectIdMap[planned.projectId] ?: return@forEach
                db.editorFileDao().insert(planned.copy(id = 0, projectId = projectId))
            }
            plan.imageAnalysesToInsert.forEach { planned ->
                val projectId = projectIdMap[planned.projectId] ?: return@forEach
                db.imageAnalysisDao().insert(planned.copy(id = 0, projectId = projectId))
            }
            val conversationIdMap = HashMap<Long, Long>()
            plan.conversationsToInsert.forEach { planned ->
                val projectId = projectIdMap[planned.projectId] ?: return@forEach
                conversationIdMap[planned.id] = db.projectConversationDao().insert(
                    planned.copy(id = 0, projectId = projectId)
                )
            }
            plan.messagesToInsert.forEach { planned ->
                val conversationId = conversationIdMap[planned.conversationId] ?: return@forEach
                db.projectMessageDao().insert(planned.copy(id = 0, conversationId = conversationId))
            }
            plan.booksToInsert.forEach { planned ->
                val projectId = if (planned.projectId == 0L) 0L else projectIdMap[planned.projectId]
                if (projectId == null) return@forEach
                val promptId = if (planned.promptId == 0L) 0L else promptIdMap[planned.promptId] ?: 0L
                db.storyBookDao().insertBook(planned.copy(projectId = projectId, promptId = promptId))
            }
            plan.partsToInsert.chunked(100).forEach { db.storyBookDao().insertParts(it) }
            plan.bookmarksToInsert.chunked(100).forEach { db.storyBookDao().insertBookmarks(it) }
            val characterIdMap = HashMap<Long, Long>()
            // البطاقات المتخطاة أعيد ربطها في الخطة بمعرّف القائمة؛ الجديدة تُنشأ هنا.
            plan.charactersToInsert.forEach { planned ->
                characterIdMap[planned.id] =
                    db.cinematicCharacterDao().insert(planned.copy(id = 0))
            }
            val episodeIdMap = HashMap<Long, Long>()
            plan.episodesToInsert.forEach { planned ->
                episodeIdMap[planned.id] =
                    db.cinematicEpisodeDao().insert(planned.copy(id = 0))
            }
            var shotsRestored = 0
            plan.shotsToInsert.forEach { planned ->
                val episodeId = episodeIdMap[planned.episodeId] ?: return@forEach
                db.cinematicShotDao().insert(
                    planned.copy(
                        id = 0,
                        episodeId = episodeId,
                        characterCardId = characterIdMap[planned.characterCardId]
                            ?: planned.characterCardId
                    )
                )
                shotsRestored++
            }

            RestoreReport(
                projectsRestored = projectIdMap.size,
                promptsRestored = promptIdMap.size,
                attachmentsRestored = plan.attachmentsToInsert,
                projectsSkipped = projectsSkipped,
                booksRestored = plan.booksToInsert.count { planned ->
                    val pid = if (planned.projectId == 0L) 0L else projectIdMap[planned.projectId]
                    pid != null
                },
                booksSkipped = booksSkipped,
                cinematicRestored = characterIdMap.size + episodeIdMap.size + shotsRestored,
                cinematicSkipped = plan.charactersSkipped + plan.episodesSkipped,
                planSummaryAr = plan.summaryAr()
            )
        }
    }

    private fun projectKey(name: String, createdAt: Long): String =
        ArabicSearch.normalize(name).trim() + "|" + createdAt
}

private fun ProjectEntity.toBackup(): BackupProject = BackupProject(
    id = id, name = name, description = description, kind = kind, tags = tags,
    isPinned = isPinned, isArchived = isArchived, createdAt = createdAt, updatedAt = updatedAt
)

private fun PromptEntity.toBackup(): BackupPrompt = BackupPrompt(
    id = id, projectId = projectId, title = title, content = content, language = language,
    qualityScore = qualityScore, goal = goal, tech = tech, isImageInspired = isImageInspired,
    createdAt = createdAt, updatedAt = updatedAt
)

private fun AnalysisEntity.toBackup(): BackupAnalysis = BackupAnalysis(
    id = id, projectId = projectId, summary = summary, intent = intent, goalsJson = goalsJson,
    featuresJson = featuresJson, requirementsJson = requirementsJson, constraintsJson = constraintsJson,
    assumptionsJson = assumptionsJson, questionsJson = questionsJson, createdAt = createdAt
)

private fun EditorFileEntity.toBackup(): BackupEditorFile = BackupEditorFile(
    id = id, projectId = projectId, fileName = fileName, language = language,
    content = content, createdAt = createdAt, updatedAt = updatedAt
)

private fun ImageAnalysisEntity.toBackup(): BackupImageAnalysis = BackupImageAnalysis(
    id = id, projectId = projectId, screenType = screenType, componentsJson = componentsJson,
    colorsJson = colorsJson, layout = layout, statesJson = statesJson,
    assumptionsJson = assumptionsJson, confidence = confidence, createdAt = createdAt,
    elementsJson = elementsJson, ocrJson = ocrJson, paletteJson = paletteJson,
    geometryJson = geometryJson, direction = direction, sourceLabel = sourceLabel
)

private fun ProjectConversationEntity.toBackup(): BackupConversation = BackupConversation(
    id = id, projectId = projectId, title = title, createdAt = createdAt, updatedAt = updatedAt
)

private fun ProjectMessageEntity.toBackup(): BackupMessage = BackupMessage(
    id = id, conversationId = conversationId, role = role, content = content, createdAt = createdAt
)

private fun StoryBookEntity.toBackup(): BackupStoryBook = BackupStoryBook(
    id = id, projectId = projectId, promptId = promptId, title = title,
    sourceName = sourceName, sourceType = sourceType, partCount = partCount,
    createdAt = createdAt, updatedAt = updatedAt
)

private fun StoryBookPartEntity.toBackup(): BackupStoryBookPart = BackupStoryBookPart(
    bookId = bookId, partIndex = partIndex, content = content
)

private fun com.forgeprom.studio.core.data.StoryBookBookmarkEntity.toBackup():
    BackupStoryBookBookmark = BackupStoryBookBookmark(
    bookId = bookId, partIndex = partIndex, charOffset = charOffset,
    note = note, excerpt = excerpt, createdAt = createdAt
)

private fun CinematicCharacterEntity.toBackup(): BackupCinematicCharacter =
    BackupCinematicCharacter(
        id = id, nameAr = nameAr, descriptionEn = descriptionEn, wardrobeEn = wardrobeEn,
        modestDress = modestDress, visualReference = visualReference, version = version,
        createdAt = createdAt, updatedAt = updatedAt
    )

private fun CinematicEpisodeEntity.toBackup(): BackupCinematicEpisode =
    BackupCinematicEpisode(
        id = id, title = title, aspect = aspect, targetSeconds = targetSeconds,
        createdAt = createdAt, updatedAt = updatedAt
    )

private fun CinematicShotEntity.toBackup(): BackupCinematicShot = BackupCinematicShot(
    id = id, episodeId = episodeId, position = position, ideaAr = ideaAr,
    subjectEn = subjectEn, characterCardId = characterCardId, duration = duration,
    shot = shot, camera = camera, light = light, era = era, mood = mood,
    liveMotion = liveMotion, modestDress = modestDress, noOnScreenText = noOnScreenText,
    voiceoverAr = voiceoverAr, transitionAr = transitionAr,
    createdAt = createdAt, updatedAt = updatedAt
)
