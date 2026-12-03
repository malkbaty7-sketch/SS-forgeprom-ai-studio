package com.forgeprom.studio.core.story

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class StoryBibleStoreTest {

    @Test
    fun persistsStoryBibleAndBuildsConsistencyPrompt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_story_bible")
        val store = StoryBibleStore(context)

        val bible = StoryBible(
            scopeKey = "book-1",
            characters = listOf(StoryCharacter(name = "طارق", role = "بطل", traits = "هادئ وذكي")),
            locations = listOf(StoryLocation(name = "الميناء القديم", description = "ضبابي ليلاً")),
            timeline = listOf(StoryTimelineEvent(order = 1, summary = "وصول الرسالة الغامضة")),
            rules = "لا توجد قوى خارقة"
        )
        store.save(bible)

        val loaded = store.load("book-1")
        assertEquals(1, loaded.characters.size)
        assertEquals("طارق", loaded.characters.first().name)

        val prompt = loaded.buildConsistencyPrompt()
        assertTrue(prompt.contains("طارق"))
        assertTrue(prompt.contains("الميناء القديم"))
        assertTrue(prompt.contains("وصول الرسالة الغامضة"))
        assertTrue(prompt.contains("لا توجد قوى خارقة"))
    }
}
