package com.forgeprom.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.data.PromptEntity
import com.forgeprom.studio.core.registry.FeatureRegistry
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.domain.DemoProject
import com.forgeprom.studio.ui.components.ActivityRow
import com.forgeprom.studio.ui.components.BentoGlassCard
import com.forgeprom.studio.ui.components.EmptyState
import com.forgeprom.studio.ui.components.ErrorState
import com.forgeprom.studio.ui.components.QuickActionCard
import com.forgeprom.studio.ui.components.ScreenHeading
import com.forgeprom.studio.ui.components.SectionHeader
import com.forgeprom.studio.ui.components.SectionCard
import com.forgeprom.studio.ui.components.SkeletonCard
import com.forgeprom.studio.ui.components.StatCard
import com.forgeprom.studio.ui.components.StatusChip
import com.forgeprom.studio.ui.components.WelcomeHeroCard
import com.forgeprom.studio.ui.components.observeScreenData
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DashboardStats(
    val projects: Int = 0,
    val prompts: Int = 0,
    val activities: Int = 0,
    val readyFeatures: Int = FeatureRegistry.readyCount()
)

/**
 * الرئيسية — لمحة إحصائية + إجراءات سريعة + خط زمني للنشاط + حالة الميزات الصادقة.
 */
@Composable
fun DashboardScreen(
    container: AppContainer,
    onCreate: () -> Unit,
    onProjects: () -> Unit,
    onImage: () -> Unit,
    onTemplates: () -> Unit,
    onAbout: () -> Unit,
    onPromptHistory: () -> Unit,
    onStoryBooks: () -> Unit,
    onCinematic: () -> Unit,
    onBackup: () -> Unit = {},
    onModels: () -> Unit = {}
) {
    var retry by remember { mutableStateOf(0) }
    var demoBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
    )
    val hubState by container.providerConnections.state.collectAsStateWithLifecycle()
    val metricsMap by container.providerMetrics.metrics.collectAsStateWithLifecycle()
    val source = remember(container) { container.db.activityDao().recent(10) }
    val load by observeScreenData(source, retry)
    val stats by produceState(DashboardStats(), container, retry) {
        value = withContext(Dispatchers.IO) {
            DashboardStats(
                projects = container.db.projectDao().count(),
                prompts = container.db.promptDao().count(),
                activities = container.db.activityDao().count()
            )
        }
    }
    val fmt = SimpleDateFormat("d MMM yyyy، HH:mm", Locale.getDefault())

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeading(
            "Forgeprom Code Studio",
            subtitle = "مساحة عملك الذكية لبناء أفكارك.",
            icon = Icons.Outlined.AutoAwesome
        )

        if (hubState.connections.isNotEmpty()) {
            val enabledCount = hubState.connections.count { it.enabled }
            val topReliable = hubState.connections
                .mapNotNull { conn -> metricsMap[conn.id]?.takeIf { it.totalCalls > 0 }?.let { conn to it } }
                .maxByOrNull { it.second.successRatePercent }
            SectionCard("ملخص مركز المزوّدين") {
                Text(
                    "الاتصالات المفعّلة: $enabledCount من ${hubState.connections.size} · السياسة: ${hubState.routingPolicy.labelAr}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (topReliable != null) {
                    Text(
                        "الأعلى موثوقية: ${topReliable.first.name} (${topReliable.second.successRatePercent}% · ${topReliable.second.avgLatencyMs}ms)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (stats.projects == 0 && !settings.demoProjectDone) {
            SectionCard("ابدأ بمشروع تجريبي موجّه", icon = Icons.Outlined.AutoAwesome) {
                DemoProject.stepsAr.forEachIndexed { index, step ->
                    Text(
                        (index + 1).toString() + ". " + step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    enabled = !demoBusy,
                    onClick = {
                        demoBusy = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    val projectId = container.db.projectDao().insert(
                                        ProjectEntity(
                                            name = DemoProject.PROJECT_NAME,
                                            description = DemoProject.PROJECT_DESCRIPTION,
                                            kind = "prompt",
                                            tags = DemoProject.PROJECT_TAGS
                                        )
                                    )
                                    container.db.promptDao().insert(
                                        PromptEntity(
                                            projectId = projectId,
                                            title = DemoProject.IDEA.take(50),
                                            content = DemoProject.promptContent(),
                                            language = "ar",
                                            qualityScore = DemoProject.promptQuality(),
                                            goal = "تطبيق كامل",
                                            tech = "اقترح لي"
                                        )
                                    )
                                    val characterId = container.cinematicBoards
                                        .saveCharacter(DemoProject.characterCard())
                                    container.cinematicBoards
                                        .saveBoard(DemoProject.episodeBoard(characterId))
                                }
                                container.settings.setDemoProjectDone(true)
                                container.logActivity("save", "إنشاء المشروع التجريبي الموجّه")
                                retry++
                                onProjects()
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                demoBusy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(if (demoBusy) "جارٍ إنشاء المشروع التجريبي…" else "إنشاء المشروع التجريبي")
                }
                OutlinedButton(
                    enabled = !demoBusy,
                    onClick = { scope.launch { container.settings.setDemoProjectDone(true) } },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("تخطي — سأبدأ بنفسي") }
            }
        }

        WelcomeHeroCard(
            title = "من الفكرة إلى خطة تنفيذ واضحة",
            subtitle = "حلّل طلبك محلياً، راجع الافتراضات، ثم أنشئ موجهاً احترافياً جاهزاً.",
            actionLabel = "ابدأ إنشاء موجه",
            icon = Icons.Outlined.AutoAwesome,
            onAction = onCreate
        )

        if (stats.projects == 0) {
            SectionCard("رحلة أول استخدام", icon = Icons.Outlined.AutoAwesome) {
                Text(
                    "١) أنشئ موجهًا من فكرتك بالعربية — يعمل محليًا دون إنترنت.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "٢) راجع التحليل والأسئلة المؤثرة وعدّل الافتراضات المعلنة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "٣) احفظ النتيجة في مشروع لتفتحها لاحقًا في المحرر أو المحادثات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onCreate,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("ابدأ الخطوة الأولى: إنشاء موجه") }
            }
        }

        BentoGlassCard(
            tintColor = LiquidGlassTheme.colors.accentGold,
            onClick = onTemplates,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "القوالب الذهبية",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(5.dp))
            Text(
                "قوالب جاهزة لهندسة شاشة Compose، استخراج أنظمة الألوان، وكتابة برومبت احترافي — تُطبّق بضغطة واحدة.",
                color = Color.White.copy(alpha = 0.90f),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Icons.Outlined.Folder, stats.projects.toString(), "مشاريع", Modifier.weight(1f))
            StatCard(Icons.Outlined.Description, stats.prompts.toString(), "موجّهات", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Icons.Outlined.Verified, stats.readyFeatures.toString(), "ميزات جاهزة", Modifier.weight(1f), highlighted = true)
            StatCard(Icons.Outlined.History, stats.activities.toString(), "نشاطات", Modifier.weight(1f))
        }

        SectionHeader("أقسام الاستوديو", icon = Icons.Outlined.Widgets)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionCard(
                icon = Icons.Outlined.AutoAwesome,
                title = "إنشاء موجه جديد",
                subtitle = "من فكرة عربية إلى موجه احترافي",
                onClick = onCreate,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                icon = Icons.Outlined.Folder,
                title = "المشاريع",
                subtitle = "إدارة الموجهات المحفوظة",
                onClick = onProjects,
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionCard(
                icon = Icons.Outlined.Movie,
                title = "برومبتات فيديو سينمائي",
                subtitle = "صورة وحركة وسلبي — محليًا دون إنترنت",
                onClick = onCinematic,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                icon = Icons.Outlined.Widgets,
                title = "القوالب",
                subtitle = "قوالب جاهزة تُطبّق بضغطة واحدة",
                onClick = onTemplates,
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionCard(
                icon = Icons.Outlined.History,
                title = "مكتبة الموجهات",
                subtitle = "الموجهات السابقة المحفوظة",
                onClick = onPromptHistory,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                icon = Icons.Outlined.MenuBook,
                title = "مكتبة الكتب",
                subtitle = "كتب PDF وEPUB محلية",
                onClick = onStoryBooks,
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionCard(
                icon = Icons.Outlined.Image,
                title = "تحليل صورة واجهة",
                subtitle = "محلي أو Gemini بموافقتك",
                onClick = onImage,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                icon = Icons.Outlined.Backup,
                title = "النسخ الاحتياطي",
                subtitle = "تصدير واستعادة بياناتك محليًا",
                onClick = onBackup,
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }
        QuickActionCard(
            icon = Icons.Outlined.Memory,
            title = "المحركات والمزوّدون",
            subtitle = "المحلي يعمل دون إنترنت؛ السحابة بموافقتك فقط",
            onClick = onModels,
            modifier = Modifier.fillMaxWidth()
        )

        SectionCard("آخر النشاطات", icon = Icons.Outlined.History) {
            val current = load
            val activities = current?.getOrNull()
            when {
                activities == null && current == null -> SkeletonCard(lines = 3)
                activities == null -> ErrorState("تعذّر تحميل النشاطات.", onRetry = { retry++ })
                activities.isEmpty() -> EmptyState(
                    "لا نشاطات بعد — ابدأ بإنشاء موجه جديد.",
                    icon = Icons.Outlined.Inbox,
                    actionLabel = "إنشاء موجه جديد",
                    onAction = onCreate
                )
                else -> activities.forEach { a ->
                    ActivityRow(
                        icon = activityIcon(a.type),
                        title = activityTitle(a.type) + ": " + a.detail.take(60),
                        time = fmt.format(Date(a.at))
                    )
                }
            }
        }

        SectionCard("حالة البناء (صادقة)", icon = Icons.Outlined.Verified) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(
                    "جاهز: " + FeatureRegistry.readyCount() + " ميزة — منها المحرك المحلي دون إنترنت",
                    ready = true
                )
                StatusChip("النموذج العصبي اختياري: استورد حزمة متوافقة من شاشة المحركات", ready = false)
                StatusChip("تحليل الصور: محلي محدود أو Gemini بموافقة", ready = true)
                Text(
                    "اضغط للاطلاع على القائمة الكاملة في «حول التطبيق» من الإعدادات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Text("حول التطبيق وسجل الميزات", Modifier.padding(start = 8.dp))
        }
    }
}

private fun activityIcon(type: String): ImageVector = when (type) {
    "analyze" -> Icons.Outlined.Search
    "generate" -> Icons.Outlined.AutoAwesome
    "save" -> Icons.Outlined.Save
    "export" -> Icons.Outlined.Share
    "image" -> Icons.Outlined.Image
    "cinematic" -> Icons.Outlined.Movie
    else -> Icons.Outlined.History
}

private fun activityTitle(type: String): String = when (type) {
    "analyze" -> "تحليل"
    "generate" -> "توليد"
    "save" -> "حفظ"
    "export" -> "تصدير"
    "image" -> "تحليل صورة"
    "cinematic" -> "سينمائي"
    else -> type
}
