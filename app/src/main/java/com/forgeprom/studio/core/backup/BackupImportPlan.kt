package com.forgeprom.studio.core.backup

import com.forgeprom.studio.core.data.AnalysisEntity
import com.forgeprom.studio.core.data.CinematicCharacterEntity
import com.forgeprom.studio.core.data.CinematicEpisodeEntity
import com.forgeprom.studio.core.data.CinematicShotEntity
import com.forgeprom.studio.core.data.EditorFileEntity
import com.forgeprom.studio.core.data.ImageAnalysisEntity
import com.forgeprom.studio.core.data.ProjectConversationEntity
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.ProjectMessageEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.data.StoryBookEntity
import com.forgeprom.studio.core.data.StoryBookBookmarkEntity
import com.forgeprom.studio.core.data.StoryBookPartEntity

/**
 * Pure restore planning. Room execution stays in [BackupRepository], while
 * skip/remap decisions are testable without Android or SQLite.
 */
data class BackupImportPlan(
    val projectsToInsert: List<ProjectEntity>,
    val promptsToInsert: List<PromptEntity>,
    val analysesToInsert: List<AnalysisEntity>,
    val editorFilesToInsert: List<EditorFileEntity>,
    val imageAnalysesToInsert: List<ImageAnalysisEntity>,
    val conversationsToInsert: List<ProjectConversationEntity>,
    val messagesToInsert: List<ProjectMessageEntity>,
    val booksToInsert: List<StoryBookEntity>,
    val partsToInsert: List<StoryBookPartEntity>,
    val bookmarksToInsert: List<StoryBookBookmarkEntity> = emptyList(),
    val charactersToInsert: List<CinematicCharacterEntity> = emptyList(),
    val episodesToInsert: List<CinematicEpisodeEntity> = emptyList(),
    val shotsToInsert: List<CinematicShotEntity> = emptyList(),
    val charactersSkipped: Int = 0,
    val episodesSkipped: Int = 0,
    val skippedProjectIds: Set<Long>,
    val projectsSkipped: Int,
    val booksSkipped: Int
) {
    val attachmentsToInsert: Int get() =
        analysesToInsert.size + editorFilesToInsert.size + imageAnalysesToInsert.size +
            conversationsToInsert.size + messagesToInsert.size

    /** v2.2 — إجماليات معاينة الاستعادة قبل أي تطبيق. */
    val totalToInsert: Int get() =
        projectsToInsert.size + promptsToInsert.size + attachmentsToInsert +
            booksToInsert.size + partsToInsert.size + bookmarksToInsert.size +
            charactersToInsert.size + episodesToInsert.size + shotsToInsert.size

    val totalSkipped: Int get() =
        projectsSkipped + booksSkipped + charactersSkipped + episodesSkipped

    val isNoOp: Boolean get() = totalToInsert == 0

    fun summaryAr(): String {
        val tail = if (isNoOp) " — لا جديد في هذه النسخة." else "."
        return "سيُضاف $totalToInsert عنصرًا ويُتخطى $totalSkipped موجودًا" + tail
    }


    companion object {
        fun from(
            document: BackupDocument,
            existingBook: (String) -> Boolean = { false },
            existingCharacter: (BackupCinematicCharacter) -> Long? = { null },
            existingEpisode: (BackupCinematicEpisode) -> Long? = { null },
            existingProject: (BackupProject) -> Long?
        ): BackupImportPlan {
            val projectIdMap = linkedMapOf<Long, Long>()
            val skippedProjectIds = linkedSetOf<Long>()
            val projects = mutableListOf<ProjectEntity>()
            var projectsSkipped = 0

            for (project in document.projects) {
                val match = existingProject(project)
                if (match != null) {
                    skippedProjectIds += project.id
                    projectsSkipped++
                    continue
                }
                val newId = project.id
                projectIdMap[project.id] = newId
                projects += ProjectEntity(
                    id = newId,
                    name = project.name,
                    description = project.description,
                    kind = project.kind,
                    tags = project.tags,
                    isPinned = project.isPinned,
                    isArchived = project.isArchived,
                    createdAt = project.createdAt,
                    updatedAt = project.updatedAt
                )
            }

            val promptIdMap = linkedMapOf<Long, Long>()
            val prompts = mutableListOf<PromptEntity>()
            for (prompt in document.prompts) {
                if (prompt.projectId in skippedProjectIds) continue
                val projectId = projectIdMap[prompt.projectId] ?: continue
                val newId = prompt.id
                promptIdMap[prompt.id] = newId
                prompts += PromptEntity(
                    id = newId,
                    projectId = projectId,
                    title = prompt.title,
                    content = prompt.content,
                    language = prompt.language,
                    qualityScore = prompt.qualityScore,
                    goal = prompt.goal,
                    tech = prompt.tech,
                    isImageInspired = prompt.isImageInspired,
                    createdAt = prompt.createdAt,
                    updatedAt = prompt.updatedAt
                )
            }

            val analyses = mutableListOf<AnalysisEntity>()
            val files = mutableListOf<EditorFileEntity>()
            val images = mutableListOf<ImageAnalysisEntity>()
            val conversations = mutableListOf<ProjectConversationEntity>()
            val messages = mutableListOf<ProjectMessageEntity>()
            val conversationIdMap = linkedMapOf<Long, Long>()

            for (analysis in document.analyses) {
                if (analysis.projectId in skippedProjectIds) continue
                val projectId = projectIdMap[analysis.projectId] ?: continue
                analyses += AnalysisEntity(
                    projectId = projectId,
                    summary = analysis.summary,
                    intent = analysis.intent,
                    goalsJson = analysis.goalsJson,
                    featuresJson = analysis.featuresJson,
                    requirementsJson = analysis.requirementsJson,
                    constraintsJson = analysis.constraintsJson,
                    assumptionsJson = analysis.assumptionsJson,
                    questionsJson = analysis.questionsJson,
                    createdAt = analysis.createdAt
                )
            }
            for (file in document.editorFiles) {
                if (file.projectId in skippedProjectIds) continue
                val projectId = projectIdMap[file.projectId] ?: continue
                files += EditorFileEntity(
                    projectId = projectId,
                    fileName = file.fileName,
                    language = file.language,
                    content = file.content,
                    createdAt = file.createdAt,
                    updatedAt = file.updatedAt
                )
            }
            for (image in document.imageAnalyses) {
                if (image.projectId in skippedProjectIds) continue
                val projectId = projectIdMap[image.projectId] ?: continue
                images += ImageAnalysisEntity(
                    projectId = projectId,
                    screenType = image.screenType,
                    componentsJson = image.componentsJson,
                    colorsJson = image.colorsJson,
                    layout = image.layout,
                    statesJson = image.statesJson,
                    assumptionsJson = image.assumptionsJson,
                    confidence = image.confidence,
                    createdAt = image.createdAt,
                    elementsJson = image.elementsJson,
                    ocrJson = image.ocrJson,
                    paletteJson = image.paletteJson,
                    geometryJson = image.geometryJson,
                    direction = image.direction,
                    sourceLabel = image.sourceLabel
                )
            }
            for (conversation in document.conversations) {
                if (conversation.projectId in skippedProjectIds) continue
                val projectId = projectIdMap[conversation.projectId] ?: continue
                val newId = conversation.id
                conversationIdMap[conversation.id] = newId
                conversations += ProjectConversationEntity(
                    id = newId,
                    projectId = projectId,
                    title = conversation.title,
                    createdAt = conversation.createdAt,
                    updatedAt = conversation.updatedAt
                )
            }
            for (message in document.messages) {
                val conversationId = conversationIdMap[message.conversationId] ?: continue
                if (message.role !in setOf("user", "assistant")) continue
                messages += ProjectMessageEntity(
                    conversationId = conversationId,
                    role = message.role,
                    content = message.content,
                    createdAt = message.createdAt
                )
            }

            val books = mutableListOf<StoryBookEntity>()
            val parts = mutableListOf<StoryBookPartEntity>()
            var booksSkipped = 0
            val partsByBook = document.storyBookParts.groupBy { it.bookId }
            for (book in document.storyBooks) {
                if (book.projectId in skippedProjectIds) continue
                val projectId = if (book.projectId == 0L) 0L else projectIdMap[book.projectId] ?: continue
                if (existingBook(book.id)) {
                    booksSkipped++
                    continue
                }
                val promptId = if (book.promptId == 0L) 0L else promptIdMap[book.promptId] ?: 0L
                books += StoryBookEntity(
                    id = book.id,
                    projectId = projectId,
                    promptId = promptId,
                    title = book.title,
                    sourceName = book.sourceName,
                    sourceType = book.sourceType,
                    partCount = partsByBook[book.id]?.size ?: 0,
                    createdAt = book.createdAt,
                    updatedAt = book.updatedAt
                )
                partsByBook[book.id].orEmpty().forEach { part ->
                    parts += StoryBookPartEntity(book.id, part.partIndex, part.content)
                }
            }

            // v2.0 — إشارات الكتب المستوردة حديثًا فقط؛ كتاب موجود متخطى
            // تبقى إشاراته المحلية كما هي بلا تكرار.
            val insertedBookIds = books.mapTo(HashSet()) { it.id }
            val bookmarks = document.storyBookBookmarks
                .filter { it.bookId in insertedBookIds }
                .map {
                    StoryBookBookmarkEntity(
                        bookId = it.bookId, partIndex = it.partIndex,
                        charOffset = it.charOffset, note = it.note,
                        excerpt = it.excerpt, createdAt = it.createdAt
                    )
                }

            // v1.8 — بطاقات وحلقات سينمائية: مطابقة موجودة تُتخطى مع إعادة
            // ربط لقطاتها بالبطاقة/الحلقة القائمة بدل التكرار.
            val characterIdMap = linkedMapOf<Long, Long>()
            val characters = mutableListOf<CinematicCharacterEntity>()
            var charactersSkipped = 0
            for (card in document.cinematicCharacters) {
                val match = existingCharacter(card)
                if (match != null) {
                    characterIdMap[card.id] = match
                    charactersSkipped++
                    continue
                }
                characterIdMap[card.id] = card.id
                characters += CinematicCharacterEntity(
                    id = card.id, nameAr = card.nameAr, descriptionEn = card.descriptionEn,
                    wardrobeEn = card.wardrobeEn, modestDress = card.modestDress,
                    visualReference = card.visualReference, version = card.version,
                    createdAt = card.createdAt, updatedAt = card.updatedAt
                )
            }
            val episodeIdMap = linkedMapOf<Long, Long>()
            val episodes = mutableListOf<CinematicEpisodeEntity>()
            var episodesSkipped = 0
            for (episode in document.cinematicEpisodes) {
                val match = existingEpisode(episode)
                if (match != null) {
                    episodeIdMap[episode.id] = match
                    episodesSkipped++
                    continue
                }
                episodeIdMap[episode.id] = episode.id
                episodes += CinematicEpisodeEntity(
                    id = episode.id, title = episode.title, aspect = episode.aspect,
                    targetSeconds = episode.targetSeconds,
                    createdAt = episode.createdAt, updatedAt = episode.updatedAt
                )
            }
            val skippedEpisodeIds = document.cinematicEpisodes
                .filter { existingEpisode(it) != null }.map { it.id }.toSet()
            val shots = mutableListOf<CinematicShotEntity>()
            for (shot in document.cinematicShots.sortedBy { it.position }) {
                if (shot.episodeId in skippedEpisodeIds) continue
                val episodeId = episodeIdMap[shot.episodeId] ?: continue
                shots += CinematicShotEntity(
                    episodeId = episodeId, position = shot.position, ideaAr = shot.ideaAr,
                    subjectEn = shot.subjectEn,
                    characterCardId = characterIdMap[shot.characterCardId] ?: 0L,
                    duration = shot.duration, shot = shot.shot, camera = shot.camera,
                    light = shot.light, era = shot.era, mood = shot.mood,
                    liveMotion = shot.liveMotion, modestDress = shot.modestDress,
                    noOnScreenText = shot.noOnScreenText, voiceoverAr = shot.voiceoverAr,
                    transitionAr = shot.transitionAr,
                    createdAt = shot.createdAt, updatedAt = shot.updatedAt
                )
            }

            return BackupImportPlan(
                projectsToInsert = projects,
                promptsToInsert = prompts,
                analysesToInsert = analyses,
                editorFilesToInsert = files,
                imageAnalysesToInsert = images,
                conversationsToInsert = conversations,
                messagesToInsert = messages,
                booksToInsert = books,
                partsToInsert = parts,
                bookmarksToInsert = bookmarks,
                charactersToInsert = characters,
                episodesToInsert = episodes,
                shotsToInsert = shots,
                charactersSkipped = charactersSkipped,
                episodesSkipped = episodesSkipped,
                skippedProjectIds = skippedProjectIds,
                projectsSkipped = projectsSkipped,
                booksSkipped = booksSkipped
            )
        }
    }
}
