package com.forgeprom.studio.domain

import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.settings.CustomPromptTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v2.2 — جولة تعميق ثانية: محلي وبحث ومحرر وقوالب وكتب وسينمائي وتصدير وتباين وأمان. */
class DeepeningRound2Test {

    @Test fun negatedFeatureIsNotDetected() {
        val draft = IdeaAnalyzer.analyze(
            "أريد متجرًا لعرض المنتجات بدون دفع وبدون حسابات، مع بحث وفلترة",
            "غير متأكد", "اقترح لي"
        )
        assertTrue(draft.features.any { it.contains("متجر") })
        assertFalse("الدفع منفي صراحة: ${draft.features}",
            draft.features.any { it.contains("دفع") })
        assertFalse(draft.features.any { it.contains("مصادقة") })
        assertTrue(draft.features.any { it.contains("بحث") })
    }

    @Test fun positiveOccurrenceAfterNegationStillCounts() {
        val draft = IdeaAnalyzer.analyze(
            "متجر بدون دفع في النسخة الأولى ثم دفع إلكتروني لاحقًا",
            "غير متأكد", "اقترح لي"
        )
        assertTrue(draft.features.any { it.contains("دفع") })
    }

    @Test fun searchScoreAndSnippetCenterOnMatch() {
        assertTrue(ArabicSearch.score("سد مأرب العظيم", "مأرب") > 0)
        assertEquals(0, ArabicSearch.score("نص آخر", "مأرب"))
        assertTrue(
            ArabicSearch.score("الملك والسد", "الملك السد") >
                ArabicSearch.score("الملك فقط هنا", "الملك السد")
        )
        val long = "مقدمة طويلة ".repeat(30) + "سد مأرب " + "خاتمة ".repeat(30)
        val snippet = ArabicSearch.snippetAround(long, "مأرب", maxChars = 80)
        assertTrue(snippet.contains("مأرب"))
        assertTrue(snippet.startsWith("…"))
    }

    @Test fun unifiedSearchRanksTitleAboveContent() {
        val prompts = listOf(
            PromptEntity(id = 1, projectId = 1, title = "عام",
                content = "حديث عن المزودين في الداخل", goal = "", tech = ""),
            PromptEntity(id = 2, projectId = 1, title = "المزودين",
                content = "محتوى", goal = "", tech = "")
        )
        val hits = ProjectUnifiedSearch.search("مزودين", prompts, emptyList(), emptyList(), emptyList())
        assertEquals(2, hits.size)
        assertEquals(2L, hits.first().targetId)
        assertTrue(hits.first().score > hits.last().score)
    }

    @Test fun bookSearchAllTermsBeatRepetition() {
        val parts = listOf(
            "سد ".repeat(40),
            "سد مأرب مرة واحدة"
        )
        val hits = BookSearch.search(parts, "سد مأرب")
        assertEquals(1, hits.first().partIndex)
    }

    @Test fun diffSummaryCountsAndSimilarity() {
        val summary = TextDiff.summarize("أ\nب\nج", "أ\nب\nد\nهـ")
        assertEquals(2, summary.added)
        assertEquals(1, summary.removed)
        assertEquals(2, summary.unchanged)
        assertTrue(summary.similarity in 0.5..0.7)
        assertEquals(1.0, TextDiff.summarize("نفس", "نفس").similarity, 0.001)
        assertTrue(summary.summaryAr().contains("تشابه"))
    }

    @Test fun templatePackRoundTripSkipsBadAndDuplicates() {
        val templates = listOf(
            CustomPromptTemplate(title = "متجر", category = "تجارة",
                body = "ابنِ متجر {{الاسم}} في {{المدينة}}"),
            CustomPromptTemplate(title = "متجر", category = "تجارة",
                body = "ابنِ متجر {{الاسم}} في {{المدينة}}")
        )
        val pack = TemplatePackCodec.encode(templates, "2026-12-23")
        val result = TemplatePackCodec.decode(pack)
        assertEquals(1, result.templates.size)
        assertEquals(1, result.duplicates)
        assertEquals(listOf("الاسم", "المدينة"),
            TemplatePackCodec.placeholders(result.templates[0].body))
        assertEquals(listOf("المدينة"),
            TemplatePackCodec.missingVariables(result.templates[0].body, mapOf("الاسم" to "سوق")))
        try {
            TemplatePackCodec.decode("""{"format":"other","version":1,"templates":[]}""")
            fail("حزمة غريبة يجب أن تُرفض")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("قوالب"))
        }
    }

    @Test fun cinematicContinuityWarnsHonestly() {
        val board = EpisodeBoard(
            title = "حلقة", targetSeconds = 20,
            shots = listOf(
                StoryboardShot(ideaAr = "افتتاح", subjectEn = "dam",
                    duration = ClipDuration.S10, voiceoverAr = "نص"),
                StoryboardShot(ideaAr = "افتتاح", duration = ClipDuration.S5,
                    characterCardId = 99)
            ),
            characters = listOf(CharacterCard(id = 1, nameAr = "الملك",
                descriptionEn = "a king"))
        )
        val report = CinematicContinuity.check(board)
        assertFalse(report.ready)
        assertEquals(15, report.totalSeconds)
        assertEquals(listOf("SH02"), report.shotsWithoutVoiceover)
        assertTrue(report.warnings.any { it.contains("ينقص 5") })
        assertTrue(report.warnings.any { it.contains("مكررة") })
        assertTrue(report.warnings.any { it.contains("غير موجودة") })
        assertTrue(report.warnings.any { it.contains("غير مستخدمة") })
    }

    @Test fun contrastMeetsWcagMath() {
        assertEquals(21.0, Contrast.ratio("#000000", "#FFFFFF")!!, 0.1)
        assertTrue(Contrast.passesAa("#1A1A1A", "#FFFFFF"))
        assertFalse(Contrast.passesAa("#AAAAAA", "#FFFFFF"))
        assertEquals("#000000", Contrast.bestTextOn("#FFD27A"))
        assertEquals("#FFFFFF", Contrast.bestTextOn("#2A1A44"))
        assertEquals(null, Contrast.ratio("red", "#FFFFFF"))
        // أزواج ثيم فعلية (Color.kt): الأساسي والحالة يجتازان AA للنص
        // العادي، والذهبي للنص الكبير/الزخرفة فقط لا للنص العادي.
        assertTrue(Contrast.passesAa("#FFFFFF", "#5B21B6"))
        assertTrue(Contrast.passesAa("#1B7F4B", "#FFFFFF"))
        assertTrue(Contrast.passesAa("#B3261E", "#FFFFFF"))
        assertFalse(Contrast.passesAa("#B8860B", "#FFFFFF"))
        assertTrue(Contrast.passesAa("#B8860B", "#FFFFFF", largeText = true))
    }

    @Test fun exportSafetyNamesAndMarkdown() {
        assertEquals("مشروعي.md", ExportSafety.safeFileName("مشروعي", "md"))
        assertFalse(ExportSafety.safeFileName("../../etc/passwd", "txt").contains("/"))
        assertEquals("con-file.txt", ExportSafety.safeFileName("con", "txt"))
        assertEquals("forgeprom.txt", ExportSafety.safeFileName("///", "../txt"))
        assertTrue(ExportSafety.escapeMarkdownInline("# عنوان [رابط]")
            .startsWith("\\#"))
    }

    @Test fun endpointPolicyBlocksMetadataHosts() {
        assertTrue(EndpointPolicy.validateBaseUrl("https://169.254.169.254/v1") != null)
        assertTrue(EndpointPolicy.validateBaseUrl("https://metadata.google.internal/") != null)
        assertEquals(null, EndpointPolicy.validateBaseUrl("https://api.example.com/v1"))
        assertEquals(null, EndpointPolicy.validateBaseUrl("http://localhost:11434"))
    }

    @Test fun storyContextDropsNearDuplicates() {
        val notes = "الملك بنى السد العظيم في مأرب.\n" +
            "في مأرب بنى الملك السد العظيم.\n" +
            "الملكة استقبلت الوفد في القصر."
        val ranked = StoryContext.rank("الملك السد مأرب", notes, limit = 3)
        assertEquals(1, ranked.count { it.text.contains("السد") })
    }
}
