package com.forgeprom.studio.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.settings.CustomPromptTemplate
import com.forgeprom.studio.core.settings.CustomTemplateStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TextDiffAndTemplatesTest {

    @Test
    fun lineDiffDetectsAddedRemovedAndUnchangedLines() {
        val oldText = "السطر الأول\nالسطر القديم\nالسطر الأخير"
        val newText = "السطر الأول\nالسطر الجديد\nالسطر الأخير"
        val diff = TextDiff.diffLines(oldText, newText)

        assertTrue(diff.any { it.kind == DiffLineKind.UNCHANGED && it.text == "السطر الأول" })
        assertTrue(diff.any { it.kind == DiffLineKind.REMOVED && it.text == "السطر القديم" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.text == "السطر الجديد" })
        assertTrue(diff.any { it.kind == DiffLineKind.UNCHANGED && it.text == "السطر الأخير" })
    }

    @Test
    fun customTemplatesPersistAndRenderPlaceholders() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_custom_templates")
        val store = CustomTemplateStore(context)

        val tpl = CustomPromptTemplate(
            id = "t1",
            title = "قالب ميزة",
            category = "برمجة",
            body = "أنشئ ميزة لمشروع {{المشروع}} باستخدام {{التقنية}}"
        )
        store.upsert(tpl)
        assertEquals(1, store.templates.value.size)

        val rendered = CustomTemplateStore.render(
            tpl.body,
            mapOf("المشروع" to "Forgeprom", "التقنية" to "Kotlin Compose")
        )
        assertEquals("أنشئ ميزة لمشروع Forgeprom باستخدام Kotlin Compose", rendered)
    }

    @Test
    fun autoImproverIncludesQualityMissingAndCritique() {
        val report = QualityReportData(
            score = 55,
            missing = listOf("معايير القبول"),
            findings = listOf("أضف حالات الخطأ")
        )
        val critique = CritiqueData(
            strengths = emptyList(),
            weaknesses = listOf("نوع قاعدة البيانات غير محدد"),
            risks = emptyList(),
            suggestions = listOf("أضف قيود الأمان")
        )
        val instruction = PromptAutoImprover.buildImprovementInstruction("اكتب تطبيق ملاحظات", report, critique)
        assertTrue(instruction.contains("55/100"))
        assertTrue(instruction.contains("معايير القبول"))
        assertTrue(instruction.contains("نوع قاعدة البيانات غير محدد"))
        assertTrue(instruction.contains("أضف قيود الأمان"))
    }
}
