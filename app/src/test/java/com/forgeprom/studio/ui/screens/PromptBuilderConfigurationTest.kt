package com.forgeprom.studio.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderConfigurationTest {
    @Test
    fun `output types provide actionable defaults`() {
        assertEquals("Kotlin Compose", PromptOutputType.ANDROID_APP.defaultTech)
        assertEquals("Next.js", PromptOutputType.WEBSITE.defaultTech)
        assertEquals("اقترح لي", PromptOutputType.SMART_PROMPT.defaultTech)
        PromptOutputType.entries.forEach { type ->
            assertTrue(type.labelAr.isNotBlank())
            assertTrue(type.defaultGoal.isNotBlank())
        }
    }

    @Test
    fun `advanced options carry explicit prompt instructions`() {
        assertEquals(6, PromptAdvancedOption.entries.size)
        PromptAdvancedOption.entries.forEach { option ->
            assertTrue(option.labelAr.isNotBlank())
            assertTrue(option.instruction.length > 20)
        }
    }

    @Test
    fun `provider shortcuts resolve to the correct protocol kind`() {
        assertEquals(ProviderConfigKind.GEMINI, ProviderConfigKind.fromKey("Gemini"))
        assertEquals(ProviderConfigKind.OPENAI, ProviderConfigKind.fromKey("OpenAI_Anthropic"))
        assertEquals(ProviderConfigKind.OLLAMA, ProviderConfigKind.fromKey("Ollama"))
    }
}
