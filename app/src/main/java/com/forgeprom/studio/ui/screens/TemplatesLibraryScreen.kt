package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.domain.PromptTemplates
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.LiquidDialog
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidPillTab
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.components.QuickLink
import com.forgeprom.studio.ui.components.RelatedLinksSection
import com.forgeprom.studio.ui.components.liquidGlassTextFieldColors
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground

enum class TemplateCategory(val labelAr: String) {
    ALL("الكل"),
    ANDROID("أندرويد"),
    WEB("ويب"),
    SMART("ذكاء"),
    FIX("إصلاح")
}

@Immutable
data class TemplateLibraryItem(
    val id: String,
    val title: String,
    val description: String,
    val category: TemplateCategory,
    val idea: String,
    val goal: String,
    val tech: String,
    val isCustom: Boolean = false
)

/** مكتبة القوالب المستقلة قابلة للاختبار وإعادة الاستخدام. */
@Composable
fun TemplatesLibraryScreen(
    items: List<TemplateLibraryItem>,
    selectedCategory: TemplateCategory,
    query: String,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (TemplateCategory) -> Unit,
    onApply: (TemplateLibraryItem) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCreatePrompt: () -> Unit = {},
    onOpenPromptLibrary: () -> Unit = {},
    onOpenCinematic: () -> Unit = {}
) {
    val palette = LiquidGlassTheme.colors
    var deleting by remember { mutableStateOf<TemplateLibraryItem?>(null) }
    val visibleItems = items.filter { item ->
        (selectedCategory == TemplateCategory.ALL || item.category == selectedCategory) &&
            (query.isBlank() || item.title.contains(query.trim(), ignoreCase = true) ||
                item.description.contains(query.trim(), ignoreCase = true) ||
                item.tech.contains(query.trim(), ignoreCase = true))
    }

    LiquidMeshBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "templates-heading") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        onClick = onBack,
                        size = 42.dp,
                        tint = palette.textPrimary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        LocalizedText(
                            text = "مكتبة القوالب",
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        LocalizedText(
                            text = "ابدأ من قالب جاهز وعدّله بضغطة واحدة",
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { LocalizedText("ابحث في القوالب") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            LiquidGlassIconButton(
                                icon = Icons.Outlined.Clear,
                                contentDescription = "مسح البحث",
                                onClick = { onQueryChange("") },
                                size = 40.dp,
                                tint = palette.textSecondary
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "templates-count") {
                LocalizedText(
                    text = "عدد القوالب المعروضة: " + visibleItems.size,
                    color = palette.textSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            item(key = "categories") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TemplateCategory.entries, key = { it.name }) { category ->
                        LiquidPillTab(
                            title = category.labelAr,
                            selected = selectedCategory == category,
                            onClick = { onCategoryChange(category) }
                        )
                    }
                }
            }

            if (visibleItems.isEmpty()) {
                item(key = "empty") {
                    LiquidBentoCard(
                        title = "لا توجد قوالب مطابقة",
                        subtitle = "جرّب كلمة بحث أخرى أو اختر «الكل».",
                        icon = Icons.Outlined.Search,
                        accentTint = palette.accentGold
                    ) {
                        LocalizedText(
                            text = "يمكنك أيضاً حفظ أفكارك المتكررة كقوالب مخصّصة من شاشة بناء الموجّه.",
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                items(visibleItems, key = { "${if (it.isCustom) "custom" else "builtin"}-${it.id}" }) { item ->
                    TemplateGlassCard(
                        item = item,
                        onApply = { onApply(item) },
                        onDelete = if (item.isCustom) {
                            { deleting = item }
                        } else {
                            null
                        }
                    )
                }
            }

            item(key = "templates-related") {
                RelatedLinksSection(
                    links = listOf(
                        QuickLink(Icons.Outlined.AutoAwesome, "إنشاء موجه من الصفر", onCreatePrompt),
                        QuickLink(Icons.Outlined.History, "مكتبة الموجهات", onOpenPromptLibrary),
                        QuickLink(Icons.Outlined.Movie, "السينمائي", onOpenCinematic)
                    )
                )
            }
        }
    }

    deleting?.let { item ->
        LiquidDialog(
            title = "حذف القالب المخصّص",
            text = "سيُحذف «${item.title}» من هذا الجهاز فقط. لن تتأثر مشاريعك أو موجّهاتك المحفوظة.",
            confirmLabel = "حذف",
            onConfirm = {
                onDeleteCustom(item.id)
                deleting = null
            },
            onDismiss = { deleting = null },
            destructive = true
        )
    }
}

@Composable
private fun TemplateGlassCard(
    item: TemplateLibraryItem,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val palette = LiquidGlassTheme.colors
    val accent = when (item.category) {
        TemplateCategory.ANDROID -> palette.accentCyan
        TemplateCategory.WEB -> palette.actionBlue
        TemplateCategory.SMART -> palette.accentGold
        TemplateCategory.FIX -> palette.danger
        TemplateCategory.ALL -> palette.accentPrimary
    }
    LiquidBentoCard(
        title = item.title,
        subtitle = "${item.category.labelAr} · ${item.tech}",
        icon = if (item.isCustom) Icons.Outlined.Widgets else Icons.Outlined.AutoAwesome,
        accentTint = accent,
        highlighted = item.isCustom,
        trailing = {
            if (onDelete != null) {
                LiquidGlassIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "حذف القالب",
                    onClick = onDelete,
                    size = 34.dp,
                    tint = palette.danger
                )
            }
        }
    ) {
        LocalizedText(
            text = item.description,
            color = palette.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 4
        )
        Spacer(Modifier.height(4.dp))
        LiquidGlassActionButton(
            label = "تطبيق القالب",
            icon = Icons.Outlined.AutoAwesome,
            onClick = onApply,
            compact = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** الغلاف المرتبط بالقوالب المدمجة والمخصّصة المخزّنة محلياً. */
@Composable
fun TemplatesLibraryScreen(
    container: AppContainer,
    onApply: (PromptBuilderSeed) -> Unit,
    onBack: () -> Unit,
    onCreatePrompt: () -> Unit = {},
    onOpenPromptLibrary: () -> Unit = {},
    onOpenCinematic: () -> Unit = {}
) {
    val customTemplates by container.customTemplates.templates.collectAsState()
    val toast = LocalLiquidToast.current
    var selectedCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var query by remember { mutableStateOf("") }

    val items = remember(customTemplates) {
        PromptTemplates.all.map { template ->
            TemplateLibraryItem(
                id = template.id,
                title = template.title,
                description = template.idea,
                category = categoryFor(template.tech, template.goal, template.id),
                idea = template.idea,
                goal = template.goal,
                tech = template.tech
            )
        } + customTemplates.map { template ->
            TemplateLibraryItem(
                id = template.id,
                title = template.title,
                description = template.body,
                category = categoryFor("", "عام", template.id, template.category),
                idea = template.body,
                goal = "غير متأكد",
                tech = "اقترح لي",
                isCustom = true
            )
        }
    }

    TemplatesLibraryScreen(
        items = items,
        selectedCategory = selectedCategory,
        query = query,
        onQueryChange = { query = it },
        onCategoryChange = { selectedCategory = it },
        onApply = { item ->
            toast.show("تم تطبيق قالب «${item.title}»", GlassNoticeTone.Success)
            onApply(
                PromptBuilderSeed(
                    idea = item.idea,
                    goal = item.goal,
                    tech = item.tech,
                    templateId = item.id
                )
            )
        },
        onDeleteCustom = { id ->
            container.customTemplates.delete(id)
            toast.show("تم حذف القالب المخصّص", GlassNoticeTone.Success)
        },
        onBack = onBack,
        onCreatePrompt = onCreatePrompt,
        onOpenPromptLibrary = onOpenPromptLibrary,
        onOpenCinematic = onOpenCinematic
    )
}

private fun categoryFor(
    tech: String,
    goal: String,
    id: String,
    customCategory: String? = null
): TemplateCategory = when {
    id == "professional-prompt" || customCategory?.contains("ذكاء", ignoreCase = true) == true -> TemplateCategory.SMART
    goal == "إصلاح خطأ" -> TemplateCategory.FIX
    tech == "Kotlin Compose" || tech == "Flutter" || tech == "React Native" || tech == "SwiftUI" -> TemplateCategory.ANDROID
    tech.isNotBlank() -> TemplateCategory.WEB
    else -> TemplateCategory.SMART
}
