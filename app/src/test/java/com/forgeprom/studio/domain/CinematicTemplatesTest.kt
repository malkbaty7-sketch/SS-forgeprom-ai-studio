package com.forgeprom.studio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicTemplatesTest {

    @Test
    fun `template ids are unique and every field is usable`() {
        val ids = CinematicTemplates.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(CinematicTemplates.all.size >= 8)
        CinematicTemplates.all.forEach { template ->
            assertTrue(template.title.isNotBlank())
            assertTrue(template.request.ideaAr.isNotBlank())
            assertTrue(template.request.subjectEn.isNotBlank())
        }
    }

    @Test
    fun `every template builds a complete pack`() {
        CinematicTemplates.all.forEach { template ->
            val pack = CinematicPromptBuilder.build(template.request)
            assertTrue(pack.imagePrompt.isNotBlank())
            assertTrue(pack.motionPrompt.isNotBlank())
            assertTrue(pack.negativePrompt.isNotBlank())
            assertTrue(pack.arabicReview.isNotBlank())
            assertTrue(pack.markdown.contains(template.request.aspect.ratio))
        }
    }

    @Test
    fun `lookup returns the template or null`() {
        assertEquals("سد مأرب من الجو", CinematicTemplates.byId("marib-dam-aerial")?.title)
        assertNull(CinematicTemplates.byId("missing"))
    }

    @Test
    fun `queen template is explicitly modest`() {
        val queen = requireNotNull(CinematicTemplates.byId("queen-palace"))
        assertTrue(queen.request.modestDress)
        assertTrue(queen.request.subjectEn.contains("modest"))
        assertTrue(queen.request.characterEn.contains("modest"))
        val pack = CinematicPromptBuilder.build(queen.request)
        assertTrue(pack.imagePrompt.contains("long sleeves, high neckline"))
    }
}
