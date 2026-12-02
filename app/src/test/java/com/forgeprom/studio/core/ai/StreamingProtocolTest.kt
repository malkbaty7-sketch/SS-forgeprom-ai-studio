package com.forgeprom.studio.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingProtocolTest {
    @Test
    fun parsesOpenAiDeltaAndDone() {
        assertEquals("مرحبا", StreamingProtocol.openAiText(
            "{\"choices\":[{\"delta\":{\"content\":\"مرحبا\"}}]}"
        ))
        assertTrue(StreamingProtocol.openAiDone("[DONE]"))
        assertEquals("", StreamingProtocol.openAiText("{\"choices\":[{\"delta\":{}}]}"))
    }

    @Test
    fun parsesGeminiAndAnthropicDeltas() {
        assertEquals("نص", StreamingProtocol.geminiText(
            "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"نص\"}]}}]}"
        ))
        assertEquals("hello", StreamingProtocol.anthropicText(
            "{\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"hello\"}}"
        ))
        assertFalse(StreamingProtocol.anthropicText("{\"type\":\"message_stop\"}").isNotEmpty())
    }

    @Test
    fun ignoresMalformedPayloads() {
        assertEquals("", StreamingProtocol.openAiText("not json"))
        assertEquals("", StreamingProtocol.geminiText("{"))
    }
}
