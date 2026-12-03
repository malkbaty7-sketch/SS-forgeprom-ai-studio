package com.forgeprom.studio.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.ai.ContinuitySnapshot
import com.forgeprom.studio.core.ai.ProviderConnection
import com.forgeprom.studio.core.ai.ProviderConnectionStore
import com.forgeprom.studio.core.ai.ProviderTaskType
import com.forgeprom.studio.core.data.ProjectMessageEntity
import com.forgeprom.studio.core.security.ApiKeyStore
import com.forgeprom.studio.core.story.StoryBible
import com.forgeprom.studio.core.story.StoryCharacter
import com.forgeprom.studio.core.story.StoryLocation
import com.forgeprom.studio.core.story.StoryTimelineEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TaskRoutingAndMarkdownExportTest {

    @Test
    fun taskRoutingPersistsAndIgnoresDisabledConnections() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_secure_keys")
        context.deleteSharedPreferences("forgeprom_provider_hub")
        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)

        store.upsert(
            ProviderConnection(
                id = "coder-1",
                name = "DeepSeek Coder",
                baseUrl = "https://openrouter.ai/api/v1",
                defaultModel = "deepseek/deepseek-chat-v3-0324:free",
                enabled = true
            )
        )
        store.setTaskConnection(ProviderTaskType.CODE, "coder-1")
        assertEquals("coder-1", store.connectionForTask(ProviderTaskType.CODE)?.id)

        // Disabling the connection prevents it from being returned for the task
        store.setEnabled("coder-1", false)
        assertNull(store.connectionForTask(ProviderTaskType.CODE))
    }

    @Test
    fun exportsConversationAndStoryBibleAsCleanMarkdown() {
        val continuity = ContinuitySnapshot(
            conversationId = 1L,
            goal = "إطلاق مركز المزوّدين",
            constraints = listOf("عدم حفظ المفاتيح في النسخ الاحتياطي"),
            decisions = listOf("اعتماد وضع المجاني فقط افتراضياً")
        )
        val messages = listOf(
            ProjectMessageEntity(id = 1, conversationId = 1, role = "user", content = "ابدأ بالتنفيذ"),
            ProjectMessageEntity(id = 2, conversationId = 1, role = "assistant", content = "تم البدء بنجاح")
        )
        val convMd = MarkdownExporter.exportConversationMarkdown("Forgeprom", "خطة المزوّدين", continuity, messages)
        assertTrue(convMd.contains("# خطة المزوّدين"))
        assertTrue(convMd.contains("إطلاق مركز المزوّدين"))
        assertTrue(convMd.contains("اعتماد وضع المجاني فقط افتراضياً"))
        assertTrue(convMd.contains("### المستخدم"))
        assertTrue(convMd.contains("### المساعد"))

        val bible = StoryBible(
            scopeKey = "b1",
            characters = listOf(StoryCharacter(name = "سالم", role = "محقق", traits = "دقيق")),
            locations = listOf(StoryLocation(name = "المكتبة", description = "قديمة")),
            timeline = listOf(StoryTimelineEvent(order = 1, summary = "اكتشاف المخطوطة")),
            rules = "الواقعية فقط"
        )
        val bibleMd = MarkdownExporter.exportStoryBibleMarkdown("لغز المخطوطة", bible)
        assertTrue(bibleMd.contains("# مرجع القصة (Story Bible): لغز المخطوطة"))
        assertTrue(bibleMd.contains("**سالم**"))
        assertTrue(bibleMd.contains("1. اكتشاف المخطوطة"))
    }
}
