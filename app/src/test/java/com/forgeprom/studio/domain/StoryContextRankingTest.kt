package com.forgeprom.studio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryContextRankingTest {
    @Test
    fun normalizationAndRankingKeepSourceOrder() {
        val notes = "تنتظر أَمَل في المحطة\nيسافر سامر إلى القرية\nتصل أمل إلى محطة القطار متأخرة"
        val result = StoryContext.rank("امل والمحطة", notes)
        assertEquals(2, result.size)
        assertEquals(0, result[0].sourceIndex)
        assertEquals(2, result[1].sourceIndex)
    }

    @Test
    fun unrelatedNotesAreNotUsedAsFallback() {
        assertEquals("", StoryContext.retrieve("المطار", "يبحر سامر في الليل"))
    }

    @Test
    fun stopWordsDoNotProduceFalseMatches() {
        assertEquals("", StoryContext.retrieve("من في على", "من في على"))
    }

    @Test
    fun outputRemainsBounded() {
        val notes = (1..10).joinToString("\n") { "المحطة أمل " + "طويل ".repeat(100) + it }
        assertTrue(StoryContext.retrieve("أمل المحطة", notes).length <= StoryContext.MAX_CONTEXT_CHARS)
    }
}
