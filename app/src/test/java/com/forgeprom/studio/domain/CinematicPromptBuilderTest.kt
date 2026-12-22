package com.forgeprom.studio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicPromptBuilderTest {

    private fun fullRequest() = CinematicRequest(
        ideaAr = "الملكة في قصرها تنظر إلى حدائق سد مأرب",
        subjectEn = "a dignified queen in her palace overlooking green gardens",
        characterNameAr = "الملكة",
        characterEn = "a queen with long dark braided hair and a golden crown",
        aspect = AspectRatio.VERTICAL_9_16,
        duration = ClipDuration.S10,
        shot = ShotType.MEDIUM,
        camera = CameraMove.ORBIT,
        light = SceneLight.PALACE_INTERIOR,
        era = EraSetting.ROYAL_PALACE,
        mood = SceneMood.INTIMATE,
        voiceoverAr = "وكانت الملكة ترى مملكتها من نافذتها"
    )

    @Test
    fun `full vertical pack contains every structured clause`() {
        val pack = CinematicPromptBuilder.build(fullRequest())
        assertTrue(pack.imagePrompt.contains("medium shot"))
        assertTrue(pack.imagePrompt.contains("lavish ancient Yemeni royal palace"))
        assertTrue(pack.imagePrompt.contains("alabaster windows"))
        assertTrue(pack.imagePrompt.contains("vertical 9:16"))
        assertTrue(pack.imagePrompt.contains("modest dignified clothing"))
        assertTrue(pack.imagePrompt.contains("no text"))
        assertTrue(pack.motionPrompt.contains("10-second"))
        assertTrue(pack.motionPrompt.contains("slow orbital arc"))
        assertTrue(pack.motionPrompt.contains("living scene"))
        assertTrue(pack.negativePrompt.contains("watermark"))
        assertTrue(pack.negativePrompt.contains("modern clothing"))
        assertTrue(pack.negativePrompt.contains("text"))
        assertTrue(pack.negativePrompt.contains("revealing clothing"))
    }

    @Test
    fun `switching aspect changes both prompts and leaves no trace`() {
        val pack = CinematicPromptBuilder.build(
            fullRequest().copy(aspect = AspectRatio.HORIZONTAL_16_9)
        )
        assertTrue(pack.imagePrompt.contains("16:9"))
        assertTrue(pack.motionPrompt.contains("16:9"))
        assertFalse(pack.imagePrompt.contains("9:16"))
        assertFalse(pack.motionPrompt.contains("9:16"))
    }

    @Test
    fun `fixed character appears verbatim with consistency clause`() {
        val pack = CinematicPromptBuilder.build(fullRequest())
        val character = "a queen with long dark braided hair and a golden crown"
        assertTrue(pack.imagePrompt.contains(character))
        assertTrue(pack.motionPrompt.contains(character))
        assertTrue(pack.imagePrompt.contains("the same character in every shot"))
        assertTrue(pack.motionPrompt.contains("identical face"))
    }

    @Test
    fun `without character no consistency clause appears`() {
        val pack = CinematicPromptBuilder.build(
            fullRequest().copy(characterNameAr = "", characterEn = "")
        )
        assertFalse(pack.imagePrompt.contains("the same character"))
        assertFalse(pack.motionPrompt.contains("the same character"))
    }

    @Test
    fun `turning switches off removes their clauses`() {
        val pack = CinematicPromptBuilder.build(
            fullRequest().copy(liveMotion = false, modestDress = false, noOnScreenText = false)
        )
        assertFalse(pack.motionPrompt.contains("living scene"))
        assertFalse(pack.imagePrompt.contains("modest dignified clothing"))
        assertFalse(pack.negativePrompt.contains("revealing clothing"))
        assertFalse(pack.imagePrompt.contains("no text"))
        assertFalse(pack.negativePrompt.contains("subtitles"))
    }

    @Test
    fun `custom era adds no clause and no broken punctuation`() {
        val pack = CinematicPromptBuilder.build(fullRequest().copy(era = EraSetting.CUSTOM))
        assertFalse(pack.imagePrompt.contains(", ,"))
        assertFalse(pack.imagePrompt.contains("  "))
        assertFalse(pack.motionPrompt.contains(", ,"))
    }

    @Test
    fun `empty english subject falls back honestly with a review warning`() {
        val pack = CinematicPromptBuilder.build(fullRequest().copy(subjectEn = ""))
        assertTrue(pack.imagePrompt.contains("scene context (Arabic)"))
        assertTrue(pack.arabicReview.contains("الوصف الإنجليزي فارغ"))
        assertTrue(pack.arabicReview.contains("لا يترجم الجمل الحرة"))
    }

    @Test
    fun `input limits are enforced`() {
        assertThrows(IllegalArgumentException::class.java) {
            CinematicRequest(ideaAr = "  ", subjectEn = "")
        }
        assertThrows(IllegalArgumentException::class.java) {
            CinematicRequest(
                ideaAr = "أ".repeat(CinematicRequest.IDEA_LIMIT + 1),
                subjectEn = ""
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            CinematicRequest(
                ideaAr = "مشهد",
                subjectEn = "a".repeat(CinematicRequest.SUBJECT_LIMIT + 1)
            )
        }
    }

    @Test
    fun `markdown pack has all sections and voiceover only when present`() {
        val withVoice = CinematicPromptBuilder.build(fullRequest())
        assertTrue(withVoice.markdown.contains("## برومبت الصورة (EN)"))
        assertTrue(withVoice.markdown.contains("## برومبت حركة الفيديو (EN)"))
        assertTrue(withVoice.markdown.contains("## البرومبت السلبي (EN)"))
        assertTrue(withVoice.markdown.contains("## المراجعة العربية"))
        assertTrue(withVoice.markdown.contains("## سطر التعليق الصوتي"))
        assertTrue(withVoice.markdown.contains("وكانت الملكة ترى مملكتها"))

        val withoutVoice = CinematicPromptBuilder.build(fullRequest().copy(voiceoverAr = ""))
        assertFalse(withoutVoice.markdown.contains("## سطر التعليق الصوتي"))
    }

    @Test
    fun `glossary suggests terms in appearance order without duplicates`() {
        val suggestion = CinematicPromptBuilder.suggestSubjectEn("الملكة في قصرها قرب سد مأرب")
        assertTrue(suggestion.contains("queen"))
        assertTrue(suggestion.contains("palace"))
        assertTrue(suggestion.contains("Marib Dam"))
        assertTrue(suggestion.indexOf("queen") < suggestion.indexOf("palace"))
        assertTrue(suggestion.indexOf("palace") < suggestion.indexOf("Marib Dam"))
        // الأطول يفوز عند التداخل: لا سد ولا ملك منفصلان بجانب المركّب.
        assertFalse(suggestion.contains("a great ancient dam"))
        assertFalse(suggestion.contains("majestic ancient king"))
    }

    @Test
    fun `glossary tolerates diacritics and letter variants`() {
        val suggestion = CinematicPromptBuilder.suggestSubjectEn("المَلِكَةُ فِي قَصْرِهَا")
        assertTrue(suggestion.contains("queen"))
        assertTrue(suggestion.contains("palace"))
    }

    @Test
    fun `glossary returns empty for unknown text`() {
        assertEquals("", CinematicPromptBuilder.suggestSubjectEn("شيء غريب تماما بلا معنى"))
        assertEquals("", CinematicPromptBuilder.suggestSubjectEn(""))
        assertTrue(CinematicGlossary.size >= 80)
    }

    @Test
    fun `building twice is deterministic`() {
        val request = fullRequest()
        assertEquals(
            CinematicPromptBuilder.build(request),
            CinematicPromptBuilder.build(request)
        )
    }
}
