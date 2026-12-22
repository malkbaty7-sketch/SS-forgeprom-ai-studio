package com.forgeprom.studio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.8 — مشروع تجريبي موجّه: محتوى حقيقي من المحرك المحلي. */
class DemoProjectTest {
    @Test
    fun demoPromptIsGeneratedLocallyWithFullQuality() {
        val content = DemoProject.promptContent()
        assertTrue(content.contains("المتطلبات الوظيفية"))
        assertTrue(content.contains("معايير القبول"))
        assertTrue(DemoProject.promptQuality() >= 93)
        assertEquals(4, DemoProject.stepsAr.size)
    }

    @Test
    fun demoBoardHasThreeShotsAndCharacter() {
        val board = DemoProject.episodeBoard(characterId = 5)
        assertEquals(3, board.shots.size)
        assertEquals(30, board.totalSeconds)
        assertEquals(200, board.targetSeconds)
        assertTrue(board.shots.take(2).all { it.characterCardId == 5L })
        val card = DemoProject.characterCard()
        assertTrue(card.modestDress)
        assertTrue(card.promptClause.contains("royal gown"))
    }
}
