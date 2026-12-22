package com.forgeprom.studio.domain

import com.forgeprom.studio.core.backup.BackupDocument
import com.forgeprom.studio.core.backup.BackupImportPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v1.8 — لوحة SH01..SH20 وبطاقات شخصيات وحزمة حلقة وقاموس موسع. */
class CinematicStoryboardTest {

    private val queen = CharacterCard(
        id = 7, nameAr = "الملكة", descriptionEn = "a dignified ancient queen in her thirties",
        wardrobeEn = "a long-sleeved royal gown", modestDress = true, version = 2
    )

    private fun board(shots: Int = 20): EpisodeBoard = EpisodeBoard(
        title = "أرض الجنتين",
        aspect = AspectRatio.VERTICAL_9_16,
        targetSeconds = 200,
        characters = listOf(queen),
        shots = (1..shots).map { i ->
            StoryboardShot(
                ideaAr = "لقطة رقم $i عند سد مأرب",
                subjectEn = "the great Marib Dam",
                characterCardId = queen.id,
                duration = ClipDuration.S10,
                voiceoverAr = "سطر تعليق $i",
                transitionAr = if (i < shots) "قطع مباشر" else ""
            )
        }
    )

    @Test
    fun twentyShotsOfTenSecondsCompleteTwoHundred() {
        val board = board()
        assertEquals(200, board.totalSeconds)
        assertEquals(0, board.remainingSeconds)
        assertTrue(board.isComplete)
        assertEquals("SH01", board.shotCode(0))
        assertEquals("SH20", board.shotCode(19))
        assertFalse(board(19).isComplete)
        assertEquals(10, board(19).remainingSeconds)
    }

    @Test
    fun boardRejectsMoreThanTwentyShots() {
        try {
            board(21)
            fail("21 shots must be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun characterClauseIsLiteralInEveryShotPrompt() {
        val board = board(3)
        board.shots.forEach { shot ->
            val pack = CinematicPromptBuilder.build(
                shot.toRequest(board.aspect, board.characterFor(shot))
            )
            assertTrue(pack.imagePrompt.contains("a dignified ancient queen in her thirties"))
            assertTrue(pack.imagePrompt.contains("a long-sleeved royal gown"))
            assertTrue(pack.motionPrompt.contains("identical face"))
            assertTrue(pack.imagePrompt.contains("modest dignified clothing"))
        }
    }

    @Test
    fun episodePackJsonRoundTrips() {
        val original = board()
        val restored = EpisodePackCodec.fromJson(EpisodePackCodec.toJson(original))
        assertEquals(original.title, restored.title)
        assertEquals(original.aspect, restored.aspect)
        assertEquals(original.targetSeconds, restored.targetSeconds)
        assertEquals(original.shots, restored.shots)
        assertEquals(original.characters, restored.characters)
        assertTrue(restored.isComplete)
    }

    @Test
    fun episodePackRejectsForeignAndFutureFiles() {
        listOf(
            "{}",
            """{"format":"forgeprom.episode","version":99,"title":"x"}""",
            "not json"
        ).forEach { text ->
            try {
                EpisodePackCodec.fromJson(text)
                fail("must reject: $text")
            } catch (_: Exception) {
                // expected
            }
        }
    }

    @Test
    fun episodeMarkdownHasEveryShotAndHonestNote() {
        val markdown = EpisodePackCodec.toMarkdown(board())
        assertTrue(markdown.contains("SH01"))
        assertTrue(markdown.contains("SH20"))
        assertTrue(markdown.contains("200 من 200 ثانية"))
        assertTrue(markdown.contains("بطاقات الشخصيات الثابتة"))
        assertTrue(markdown.contains("لا تضمنها"))
        assertEquals(20, markdown.split("برومبت الصورة (EN)").size - 1)
    }

    @Test
    fun glossaryExpandedBeyondThreeHundredTerms() {
        assertTrue("glossary size ${CinematicGlossary.size}", CinematicGlossary.size >= 300)
        val suggestion = CinematicGlossary.suggest("الملكة عند سد مأرب مع فرسان وقافلة لبان")
        assertTrue(suggestion.contains("the great Marib Dam"))
        assertTrue(suggestion.contains("frankincense"))
        // الأطول يفوز عند التداخل: سد مأرب لا سد وحده
        assertFalse(suggestion.contains("a great ancient dam"))
    }

    @Test
    fun sceneConversionKeepsIdeaAndSuggestsEnglish() {
        val prefill = SceneToCinematic.fromScene(
            "مجلس الملأ",
            "الملكة في مجلسها تنظر إلى حدائق سد مأرب بينما يقف الوزراء\n\nحوار طويل..."
        )
        assertTrue(prefill.ideaAr.contains("الملكة"))
        assertTrue(prefill.subjectEn.contains("Marib"))
    }

    @Test
    fun backupV4CarriesCinematicAndReadsV3() {
        val document = BackupDocument(
            exportedAt = "2026-12-23",
            cinematicCharacters = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicCharacter(
                    id = 7, nameAr = "الملكة", descriptionEn = "a queen", version = 2
                )
            ),
            cinematicEpisodes = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicEpisode(
                    id = 3, title = "أرض الجنتين", targetSeconds = 200, createdAt = 5
                )
            ),
            cinematicShots = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicShot(
                    id = 1, episodeId = 3, position = 0, ideaAr = "افتتاحية",
                    characterCardId = 7
                )
            )
        )
        val restored = BackupDocument.fromJson(document.toJson())
        assertEquals(1, restored.cinematicCharacters.size)
        assertEquals(1, restored.cinematicEpisodes.size)
        assertEquals(1, restored.cinematicShots.size)
        assertEquals(7L, restored.cinematicShots.single().characterCardId)

        val v3 = BackupDocument.fromJson(
            """{"format":"forgeprom.backup","version":3,"exportedAt":"x","projects":[]}"""
        )
        assertTrue(v3.cinematicCharacters.isEmpty())
        assertTrue(v3.cinematicEpisodes.isEmpty())
    }

    @Test
    fun importPlanSkipsExistingCinematicAndRemapsShots() {
        val document = BackupDocument(
            exportedAt = "x",
            cinematicCharacters = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicCharacter(
                    id = 7, nameAr = "الملكة", descriptionEn = "a queen"
                ),
                com.forgeprom.studio.core.backup.BackupCinematicCharacter(
                    id = 8, nameAr = "الوزير", descriptionEn = "a minister"
                )
            ),
            cinematicEpisodes = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicEpisode(
                    id = 3, title = "حلقة", createdAt = 5
                )
            ),
            cinematicShots = listOf(
                com.forgeprom.studio.core.backup.BackupCinematicShot(
                    id = 1, episodeId = 3, position = 0, ideaAr = "أ", characterCardId = 7
                ),
                com.forgeprom.studio.core.backup.BackupCinematicShot(
                    id = 2, episodeId = 3, position = 1, ideaAr = "ب", characterCardId = 8
                )
            )
        )
        val plan = BackupImportPlan.from(
            document = document,
            existingCharacter = { card -> if (card.nameAr == "الملكة") 70L else null },
            existingEpisode = { null },
            existingProject = { null }
        )
        assertEquals(1, plan.charactersToInsert.size)
        assertEquals(1, plan.charactersSkipped)
        assertEquals(1, plan.episodesToInsert.size)
        assertEquals(2, plan.shotsToInsert.size)
        assertEquals(70L, plan.shotsToInsert[0].characterCardId)
        assertEquals(8L, plan.shotsToInsert[1].characterCardId)
    }
}
