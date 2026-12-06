package com.forgeprom.studio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.forgeprom.studio.R
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.backup.PromptFile
import com.forgeprom.studio.core.common.UiState
import com.forgeprom.studio.core.data.ProjectEntity
import com.forgeprom.studio.core.util.UriText
import com.forgeprom.studio.domain.ProjectFilterMode
import com.forgeprom.studio.domain.ProjectTags
import com.forgeprom.studio.ui.components.GlassElevation
import com.forgeprom.studio.ui.components.GlassNoticeTone
import com.forgeprom.studio.ui.components.LiquidBentoCard
import com.forgeprom.studio.ui.components.LiquidBentoMetricTile
import com.forgeprom.studio.ui.components.LiquidBentoRow
import com.forgeprom.studio.ui.components.LiquidGlassActionButton
import com.forgeprom.studio.ui.components.LiquidGlassCapsule
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassIconOrb
import com.forgeprom.studio.ui.components.LiquidGlassNoticeBanner
import com.forgeprom.studio.ui.components.LiquidGlassSearchBar
import com.forgeprom.studio.ui.components.LiquidGlassSecondaryButton
import com.forgeprom.studio.ui.components.LiquidGlassSectionHeader
import com.forgeprom.studio.ui.components.LiquidGlassSegment
import com.forgeprom.studio.ui.components.LiquidGlassSegmentedControl
import com.forgeprom.studio.ui.components.LiquidGlassStatusPill
import com.forgeprom.studio.ui.components.LiquidGlassSurface
import com.forgeprom.studio.ui.i18n.Text as LocalizedText
import com.forgeprom.studio.ui.state.ProjectsViewModel
import com.forgeprom.studio.ui.theme.LiquidGlassColors
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** البيانات الوصفية البصرية لنوع المشروع داخل شبكة البينتو. */
@Immutable
data class ProjectKindMeta(
    val kind: String,
    val labelAr: String,
    val icon: ImageVector
)

/** تحويل نوع المشروع (`app | feature | edit | analysis | prompt`) إلى تسمية وأيقونة. */
fun projectKindMeta(kind: String): ProjectKindMeta = when (kind.lowercase(Locale.ROOT)) {
    "app" -> ProjectKindMeta("app", "تطبيق", Icons.Outlined.Code)
    "feature" -> ProjectKindMeta("feature", "ميزة", Icons.Outlined.Category)
    "edit" -> ProjectKindMeta("edit", "تعديل", Icons.Outlined.Edit)
    "analysis" -> ProjectKindMeta("analysis", "تحليل", Icons.Outlined.Search)
    else -> ProjectKindMeta("prompt", "موجّه", Icons.Outlined.Description)
}

private fun projectKindAccent(kind: String, colors: LiquidGlassColors): Color =
    when (kind.lowercase(Locale.ROOT)) {
        "app" -> colors.bentoBlue.copy(alpha = 1f)
        "feature" -> colors.bentoEmerald.copy(alpha = 1f)
        "edit" -> colors.bentoGold.copy(alpha = 1f)
        "analysis" -> colors.actionBlue
        else -> colors.bentoPurple.copy(alpha = 1f)
    }

/**
 * الشاشة الرئيسية للمشاريع بتصميم Liquid Glass Bento Grid.
 *
 * تحافظ على كافة تدفقات [ProjectsViewModel] (إنشاء، تعديل، تثبيت، أرشفة، حذف،
 * بحث عربي مطبّع، تصفية بالوسوم، واستيراد ملفات `.forgeprom`) مع طبقة عرض
 * زجاجية وشبكة بينتو متجاوبة للهواتف والأجهزة اللوحية.
 */
@Composable
fun ProjectsHomeScreen(
    container: AppContainer,
    viewModel: ProjectsViewModel,
    onOpen: (Long) -> Unit,
    onCreatePrompt: (() -> Unit)? = null,
    onOpenImageAnalysis: (() -> Unit)? = null,
    onOpenPromptLibrary: (() -> Unit)? = null,
    onOpenStoryBooks: (() -> Unit)? = null,
    onOpenProviders: (() -> Unit)? = null,
    bottomBarClearance: Dp = 104.dp
) {
    val colors = LiquidGlassTheme.colors
    val state by viewModel.state.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val allProjects by viewModel.allProjectsState.collectAsState()
    val hubState by container.providerConnections.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val promptCount by produceState(initialValue = 0, container, totalCount) {
        value = withContext(Dispatchers.IO) {
            runCatching { container.db.promptDao().count() }.getOrDefault(0)
        }
    }

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleting by remember { mutableStateOf<ProjectEntity?>(null) }
    var formSaving by remember { mutableStateOf(false) }
    var importBusy by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerTone by remember { mutableStateOf(GlassNoticeTone.Info) }
    val busy = formSaving || importBusy

    val shortDateFmt = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }

    val pinnedCount = remember(allProjects) { allProjects.count { it.isPinned && !it.isArchived } }
    val archivedTotal = remember(allProjects) { allProjects.count { it.isArchived } }
    val availableTags = remember(allProjects) { ProjectTags.all(allProjects.map { it.tags }) }
    val enabledProviders = remember(hubState.connections) { hubState.connections.count { it.enabled } }

    LaunchedEffect(notice) {
        val current = notice ?: return@LaunchedEffect
        if (showForm && !current.error) showForm = false
        if (current.error) {
            formError = current.text
            bannerTone = GlassNoticeTone.Error
        } else {
            bannerTone = GlassNoticeTone.Success
        }
        bannerText = current.text
        formSaving = false
        viewModel.consumeNotice()
    }

    fun openForm(project: ProjectEntity? = null) {
        editing = project
        formError = null
        showForm = true
    }

    fun toggleTag(tag: String) {
        val isSelected = filter.tag?.let { ProjectTags.sameTag(tag, it) } == true
        viewModel.setTag(if (isSelected) null else tag)
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importBusy = true
        bannerText = null
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    UriText.readLimited(context, uri, PromptFile.MAX_FILE_CHARS)
                }
                if (text == null) {
                    bannerTone = GlassNoticeTone.Error
                    bannerText = "تعذّرت قراءة الملف أو أنه يتجاوز الحد الأقصى."
                    importBusy = false
                } else {
                    val data = try {
                        PromptFile.decode(text)
                    } catch (_: IllegalArgumentException) {
                        bannerTone = GlassNoticeTone.Error
                        bannerText = "الملف ليس ملف موجّه Forgeprom صالحاً أو أن إصداره غير مدعوم."
                        importBusy = false
                        return@launch
                    }
                    if (data.content.isBlank()) {
                        bannerTone = GlassNoticeTone.Error
                        bannerText = "ملف الموجّه لا يحتوي نصاً قابلاً للاستيراد."
                        importBusy = false
                    } else {
                        viewModel.importPrompt(
                            data = data,
                            onSuccess = { msg ->
                                bannerTone = GlassNoticeTone.Success
                                bannerText = msg
                                importBusy = false
                            },
                            onError = { err ->
                                bannerTone = GlassNoticeTone.Error
                                bannerText = err
                                importBusy = false
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                importBusy = false
                throw e
            } catch (_: Exception) {
                bannerTone = GlassNoticeTone.Error
                bannerText = "تعذّر الاستيراد. تحقّق من الملف ثم أعد المحاولة."
                importBusy = false
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 680.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomBarClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) ترويسة مساحة المشاريع
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassIconOrb(
                        icon = Icons.Filled.Folder,
                        size = 44.dp,
                        tint = colors.accentPrimary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        LocalizedText(
                            text = "المشاريع",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        LocalizedText(
                            text = if (totalCount == 0) {
                                "مساحة عملك الذكية للموجّهات"
                            } else {
                                "$totalCount مشروع · $pinnedCount مثبّت"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LiquidGlassIconButton(
                        icon = Icons.Outlined.UploadFile,
                        contentDescription = "استيراد موجّه (.forgeprom)",
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        size = 42.dp,
                        tint = colors.iconPrimary
                    )
                    LiquidGlassActionButton(
                        label = "جديد",
                        icon = Icons.Filled.Add,
                        enabled = !busy,
                        compact = true,
                        onClick = { openForm() }
                    )
                }
            }

            // 2) شريط البحث الكبسولي
            item(key = "search") {
                LiquidGlassSearchBar(
                    query = filter.query,
                    onQueryChange = viewModel::setQuery,
                    placeholder = "ابحث بالاسم أو الوصف أو الوسم"
                )
            }

            // 3) شريط الإشعارات / التحميل
            if (busy && !showForm) {
                item(key = "busy-indicator") {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = GlassElevation.UltraThin,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LocalizedText(
                                "جارٍ تحديث المشاريع…",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accentPrimary,
                                trackColor = colors.divider
                            )
                        }
                    }
                }
            }

            bannerText?.let { msg ->
                item(key = "banner") {
                    LiquidGlassNoticeBanner(
                        message = msg,
                        tone = bannerTone,
                        onDismiss = { bannerText = null }
                    )
                }
            }

            // 4) شبكة البينتو التلخيصية (تُخفى مؤقتاً أثناء البحث أو التصفية لسرعة الوصول للنتائج)
            if (!filter.isActive) {
                val spotlight = allProjects.firstOrNull { !it.isArchived }
                item(key = "bento-spotlight") {
                    if (spotlight != null) {
                        FeaturedProjectBentoCard(
                            project = spotlight,
                            dateLabel = shortDateFmt.format(Date(spotlight.updatedAt)),
                            enabled = !busy,
                            onOpen = { onOpen(spotlight.id) },
                            onEdit = { openForm(spotlight) },
                            onPin = { viewModel.setPinned(spotlight) },
                            onArchive = { viewModel.setArchived(spotlight) },
                            onDelete = { deleting = spotlight },
                            onTagClick = ::toggleTag
                        )
                    } else if (state !is UiState.Loading) {
                        WelcomeProjectsBentoCard(
                            enabled = !busy,
                            onCreate = { openForm() },
                            onImport = { importLauncher.launch(arrayOf("*/*")) }
                        )
                    }
                }

                item(key = "bento-metrics") {
                    LiquidBentoRow(spacing = 10.dp) {
                        LiquidBentoMetricTile(
                            icon = Icons.Outlined.Folder,
                            value = totalCount.toString(),
                            label = "مشاريع",
                            sublabel = if (archivedTotal > 0) "$archivedTotal مؤرشف" else "نشطة",
                            accentColor = colors.accentPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        LiquidBentoMetricTile(
                            icon = Icons.Outlined.Description,
                            value = promptCount.toString(),
                            label = "موجّهات",
                            sublabel = "محفوظة محلياً",
                            accentColor = colors.accentCyan,
                            onClick = onOpenPromptLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        if (hubState.connections.isNotEmpty()) {
                            LiquidBentoMetricTile(
                                icon = Icons.Outlined.Cloud,
                                value = "$enabledProviders/${hubState.connections.size}",
                                label = "المزوّدون",
                                sublabel = if (enabledProviders > 0) "متصل" else "متوقف",
                                accentColor = colors.accentGold,
                                onClick = onOpenProviders,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        } else {
                            LiquidBentoMetricTile(
                                icon = Icons.Filled.Star,
                                value = pinnedCount.toString(),
                                label = "المثبتة",
                                sublabel = "محلي جاهز",
                                accentColor = colors.accentGold,
                                onClick = {
                                    if (pinnedCount > 0) viewModel.setMode(ProjectFilterMode.PINNED)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                if (onCreatePrompt != null || onOpenImageAnalysis != null) {
                    item(key = "bento-shortcuts") {
                        LiquidBentoRow(spacing = 10.dp) {
                            if (onCreatePrompt != null) {
                                LiquidBentoCard(
                                    title = "توليد موجّه",
                                    subtitle = "حلّل الفكرة وابنِ خطة تنفيذ",
                                    icon = Icons.Outlined.AutoAwesome,
                                    accentTint = colors.accentPrimary,
                                    elevation = GlassElevation.Tinted,
                                    cornerRadius = 22.dp,
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = onCreatePrompt,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .fillMaxHeight()
                                )
                            }
                            if (onOpenImageAnalysis != null) {
                                LiquidBentoCard(
                                    title = "تحليل صورة",
                                    subtitle = "استلهام واجهة",
                                    icon = Icons.Outlined.Image,
                                    accentTint = colors.accentCyan,
                                    elevation = GlassElevation.Regular,
                                    cornerRadius = 22.dp,
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = onOpenImageAnalysis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                item(key = "utility-capsules") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item(key = "cap-import") {
                            LiquidGlassCapsule(
                                label = "استيراد موجّه (.forgeprom)",
                                icon = Icons.Outlined.UploadFile,
                                enabled = !busy,
                                onClick = { importLauncher.launch(arrayOf("*/*")) }
                            )
                        }
                        if (onOpenPromptLibrary != null) {
                            item(key = "cap-library") {
                                LiquidGlassCapsule(
                                    label = "الموجهات السابقة",
                                    icon = Icons.Outlined.History,
                                    onClick = onOpenPromptLibrary
                                )
                            }
                        }
                        if (onOpenStoryBooks != null) {
                            item(key = "cap-books") {
                                LiquidGlassCapsule(
                                    label = "مكتبة الكتب",
                                    icon = Icons.Outlined.MenuBook,
                                    onClick = onOpenStoryBooks
                                )
                            }
                        }
                        if (onOpenProviders != null) {
                            item(key = "cap-providers") {
                                LiquidGlassCapsule(
                                    label = "مركز المزوّدين",
                                    icon = Icons.Outlined.Cloud,
                                    badge = if (enabledProviders > 0) enabledProviders.toString() else null,
                                    onClick = onOpenProviders
                                )
                            }
                        }
                    }
                }
            }

            // 5) شريط التصفية الكبسولي (الكل / المثبتة / المؤرشفة)
            if (totalCount > 0 || filter.isActive) {
                item(key = "filter-segments") {
                    LiquidGlassSegmentedControl(
                        segments = listOf(
                            LiquidGlassSegment(
                                value = ProjectFilterMode.ALL,
                                label = "الكل",
                                badge = totalCount.takeIf { it > 0 }?.toString()
                            ),
                            LiquidGlassSegment(
                                value = ProjectFilterMode.PINNED,
                                label = "المثبتة",
                                badge = pinnedCount.takeIf { it > 0 }?.toString()
                            ),
                            LiquidGlassSegment(
                                value = ProjectFilterMode.ARCHIVED,
                                label = "المؤرشفة",
                                badge = archivedTotal.takeIf { it > 0 }?.toString()
                            )
                        ),
                        selected = filter.mode,
                        onSelect = viewModel::setMode
                    )
                }
            }

            // 6) كبسولات الوسوم
            if (availableTags.isNotEmpty()) {
                item(key = "tag-row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(availableTags, key = { "tag-$it" }) { tag ->
                            val selected = filter.tag?.let { ProjectTags.sameTag(tag, it) } == true
                            LiquidGlassCapsule(
                                label = "#$tag",
                                selected = selected,
                                compact = true,
                                onClick = { toggleTag(tag) }
                            )
                        }
                    }
                }
            }

            // 7) حالة قائمة المشاريع وشبكة البينتو
            when (val current = state) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        LiquidBentoCard(
                            title = "جارٍ تحميل المشاريع…",
                            icon = Icons.Outlined.Folder,
                            elevation = GlassElevation.UltraThin
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accentPrimary,
                                trackColor = colors.divider
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        LiquidBentoCard(
                            title = "تعذّر تحميل المشاريع.",
                            icon = Icons.Outlined.Refresh,
                            accentTint = colors.danger
                        ) {
                            LiquidGlassSecondaryButton(
                                label = "إعادة المحاولة",
                                icon = Icons.Outlined.Refresh,
                                onClick = { viewModel.retry() }
                            )
                        }
                    }
                }

                is UiState.Empty -> {
                    if (filter.isActive) {
                        item(key = "empty-filter") {
                            LiquidBentoCard(
                                title = "لا توجد مشاريع مطابقة للبحث أو التصفية الحالية.",
                                icon = Icons.Outlined.Inbox,
                                elevation = GlassElevation.UltraThin
                            ) {
                                LiquidGlassSecondaryButton(
                                    label = "مسح الفلاتر",
                                    onClick = { viewModel.clearFilters() }
                                )
                            }
                        }
                    }
                }

                is UiState.Content -> {
                    val itemsList = current.value
                    if (filter.isActive) {
                        item(key = "filter-count") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                LocalizedText(
                                    text = "النتائج: ${itemsList.size} من $totalCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                LiquidGlassCapsule(
                                    label = "مسح الفلاتر",
                                    compact = true,
                                    onClick = { viewModel.clearFilters() }
                                )
                            }
                        }
                    }

                    val activeAll = itemsList.filter { !it.isArchived }
                    val spotlightId = if (!filter.isActive) activeAll.firstOrNull()?.id else null
                    val gridActive = if (spotlightId != null) {
                        activeAll.filterNot { it.id == spotlightId }
                    } else {
                        activeAll
                    }
                    val archived = itemsList.filter { it.isArchived }

                    if (gridActive.isNotEmpty()) {
                        item(key = "active-section-header") {
                            LiquidGlassSectionHeader(
                                title = if (spotlightId != null) "شبكة المشاريع" else "المشاريع النشطة",
                                icon = Icons.Outlined.Folder,
                                countLabel = gridActive.size.toString()
                            )
                        }

                        val rows = gridActive.chunked(columns)
                        items(
                            items = rows,
                            key = { row -> "bento-row-" + row.joinToString("-") { it.id.toString() } }
                        ) { rowProjects ->
                            if (rowProjects.size == 1) {
                                val single = rowProjects.first()
                                ProjectBentoTile(
                                    project = single,
                                    dateLabel = shortDateFmt.format(Date(single.updatedAt)),
                                    wideLayout = true,
                                    enabled = !busy,
                                    onOpen = { onOpen(single.id) },
                                    onEdit = { openForm(single) },
                                    onPin = { viewModel.setPinned(single) },
                                    onArchive = { viewModel.setArchived(single) },
                                    onDelete = { deleting = single },
                                    onTagClick = ::toggleTag,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LiquidBentoRow(spacing = 10.dp) {
                                    rowProjects.forEach { project ->
                                        ProjectBentoTile(
                                            project = project,
                                            dateLabel = shortDateFmt.format(Date(project.updatedAt)),
                                            wideLayout = false,
                                            enabled = !busy,
                                            onOpen = { onOpen(project.id) },
                                            onEdit = { openForm(project) },
                                            onPin = { viewModel.setPinned(project) },
                                            onArchive = { viewModel.setArchived(project) },
                                            onDelete = { deleting = project },
                                            onTagClick = ::toggleTag,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    repeat(columns - rowProjects.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (archived.isNotEmpty()) {
                        item(key = "archived-header") {
                            Spacer(Modifier.height(4.dp))
                            LiquidGlassSectionHeader(
                                title = "المؤرشفة",
                                icon = Icons.Filled.Archive,
                                countLabel = archived.size.toString()
                            )
                        }
                        items(archived, key = { "archived-${it.id}" }) { project ->
                            ArchivedProjectGlassRow(
                                project = project,
                                dateLabel = shortDateFmt.format(Date(project.updatedAt)),
                                enabled = !busy,
                                onOpen = { onOpen(project.id) },
                                onRestore = { viewModel.setArchived(project) },
                                onEdit = { openForm(project) },
                                onDelete = { deleting = project }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ProjectFormDialog(
            original = editing,
            busy = busy,
            formError = formError,
            onDismiss = {
                showForm = false
                formSaving = false
                formError = null
            },
            onSave = { name, description, tags ->
                formSaving = true
                formError = null
                val original = editing
                if (original == null) viewModel.create(name, description, tags)
                else viewModel.update(original, name, description, tags)
            }
        )
    }

    deleting?.let { project ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = colors.glassDialog,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { LocalizedText(stringResource(R.string.project_delete)) },
            text = {
                LocalizedText(
                    stringResource(
                        R.string.project_delete_confirmation,
                        "\u2068${project.name}\u2069"
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    viewModel.delete(project)
                }) {
                    LocalizedText(
                        stringResource(R.string.action_delete),
                        color = colors.danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    LocalizedText(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun WelcomeProjectsBentoCard(
    enabled: Boolean,
    onCreate: () -> Unit,
    onImport: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Tinted,
        highlighted = true,
        accentTint = colors.accentPrimary,
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassIconOrb(
                    icon = Icons.Outlined.AutoAwesome,
                    size = 46.dp,
                    tint = colors.accentPrimary
                )
                LiquidGlassStatusPill(
                    label = "مساحة محلية خاصة",
                    color = colors.success,
                    containerColor = colors.successContainer
                )
            }
            LocalizedText(
                text = "ابدأ مشروعك الأول",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            LocalizedText(
                text = stringResource(R.string.projects_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassActionButton(
                    label = stringResource(R.string.project_new),
                    icon = Icons.Filled.Add,
                    enabled = enabled,
                    onClick = onCreate
                )
                LiquidGlassSecondaryButton(
                    label = "استيراد",
                    icon = Icons.Outlined.UploadFile,
                    enabled = enabled,
                    onClick = onImport
                )
            }
        }
    }
}

@Composable
private fun FeaturedProjectBentoCard(
    project: ProjectEntity,
    dateLabel: String,
    enabled: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onTagClick: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val meta = projectKindMeta(project.kind)
    val accent = projectKindAccent(project.kind, colors)
    val tags = remember(project.tags) { ProjectTags.parse(project.tags) }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = GlassElevation.Tinted,
        highlighted = project.isPinned,
        accentTint = accent,
        onClick = onOpen,
        enabled = enabled,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIconOrb(icon = meta.icon, size = 40.dp, tint = accent)
                LiquidGlassStatusPill(
                    label = if (project.isPinned) "مشروع مثبّت" else "الأحدث",
                    color = if (project.isPinned) colors.accentGold else accent,
                    containerColor = if (project.isPinned) colors.warningContainer else accent.copy(
                        alpha = if (colors.isDark) 0.24f else 0.14f
                    )
                )
                LiquidGlassCapsule(label = meta.labelAr, compact = true)
                Spacer(Modifier.weight(1f))
                LocalizedText(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            LocalizedText(
                text = project.name,
                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (project.description.isNotBlank()) {
                LocalizedText(
                    text = project.description,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tags.take(3).forEach { tag ->
                        LiquidGlassCapsule(
                            label = "#$tag",
                            compact = true,
                            enabled = enabled,
                            onClick = { onTagClick(tag) }
                        )
                    }
                    if (tags.size > 3) {
                        LiquidGlassCapsule(
                            label = "+${tags.size - 3}",
                            compact = true
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(colors.divider)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIconButton(
                    icon = if (project.isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (project.isPinned) "إلغاء التثبيت" else "تثبيت المشروع",
                    onClick = onPin,
                    enabled = enabled,
                    size = 34.dp,
                    tint = if (project.isPinned) colors.accentGold else colors.textSecondary,
                    containerTint = if (project.isPinned) colors.accentGold else null
                )
                LiquidGlassIconButton(
                    icon = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.project_edit),
                    onClick = onEdit,
                    enabled = enabled,
                    size = 34.dp,
                    tint = colors.textSecondary
                )
                LiquidGlassIconButton(
                    icon = Icons.Filled.Archive,
                    contentDescription = "أرشفة المشروع",
                    onClick = onArchive,
                    enabled = enabled,
                    size = 34.dp,
                    tint = colors.textSecondary
                )
                LiquidGlassIconButton(
                    icon = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.project_delete),
                    onClick = onDelete,
                    enabled = enabled,
                    size = 34.dp,
                    tint = colors.danger
                )
                Spacer(Modifier.weight(1f))
                LiquidGlassSecondaryButton(
                    label = "فتح",
                    compact = true,
                    enabled = enabled,
                    tint = accent,
                    onClick = onOpen
                )
            }
        }
    }
}

@Composable
private fun ProjectBentoTile(
    project: ProjectEntity,
    dateLabel: String,
    wideLayout: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val meta = projectKindMeta(project.kind)
    val accent = projectKindAccent(project.kind, colors)
    val tags = remember(project.tags) { ProjectTags.parse(project.tags) }
    var menuExpanded by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        elevation = if (project.isPinned) GlassElevation.Elevated else GlassElevation.Regular,
        highlighted = project.isPinned,
        accentTint = accent,
        onClick = onOpen,
        enabled = enabled,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            modifier = if (wideLayout) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassIconOrb(icon = meta.icon, size = 34.dp, tint = accent)
                if (wideLayout) {
                    LiquidGlassCapsule(label = meta.labelAr, compact = true)
                    if (project.isPinned) {
                        LiquidGlassStatusPill(
                            label = "مثبّت",
                            color = colors.accentGold,
                            containerColor = colors.warningContainer
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                LiquidGlassIconButton(
                    icon = if (project.isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (project.isPinned) "إلغاء التثبيت" else "تثبيت المشروع",
                    onClick = onPin,
                    enabled = enabled,
                    size = 30.dp,
                    tint = if (project.isPinned) colors.accentGold else colors.iconMuted
                )
                Box {
                    LiquidGlassIconButton(
                        icon = Icons.Filled.MoreVert,
                        contentDescription = "خيارات المشروع",
                        onClick = { menuExpanded = true },
                        enabled = enabled,
                        size = 30.dp,
                        tint = colors.iconMuted
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.glassDialog
                    ) {
                        DropdownMenuItem(
                            text = { LocalizedText(stringResource(R.string.project_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                LocalizedText(if (project.isPinned) "إلغاء التثبيت" else "تثبيت المشروع")
                            },
                            leadingIcon = {
                                Icon(
                                    if (project.isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onPin()
                            }
                        )
                        DropdownMenuItem(
                            text = { LocalizedText("أرشفة المشروع") },
                            leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onArchive()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                LocalizedText(
                                    stringResource(R.string.project_delete),
                                    color = colors.danger
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = colors.danger
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            LocalizedText(
                text = project.name,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (project.description.isNotBlank()) {
                LocalizedText(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = colors.textSecondary,
                    maxLines = if (wideLayout) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val visibleLimit = if (wideLayout) 3 else 1
            if (tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tags.take(visibleLimit).forEach { tag ->
                        LiquidGlassCapsule(
                            label = "#$tag",
                            compact = true,
                            enabled = enabled,
                            onClick = { onTagClick(tag) },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (tags.size > visibleLimit) {
                        LiquidGlassCapsule(
                            label = "+${tags.size - visibleLimit}",
                            compact = true
                        )
                    }
                }
            }

            if (!wideLayout) {
                Spacer(Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(colors.divider)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LocalizedText(
                    text = meta.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                LocalizedText(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ArchivedProjectGlassRow(
    project: ProjectEntity,
    dateLabel: String,
    enabled: Boolean,
    onOpen: () -> Unit,
    onRestore: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val meta = projectKindMeta(project.kind)
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = GlassElevation.UltraThin,
        onClick = onOpen,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassIconOrb(
                icon = meta.icon,
                size = 34.dp,
                tint = colors.iconMuted
            )
            Column(modifier = Modifier.weight(1f)) {
                LocalizedText(
                    text = project.name,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LocalizedText(
                    text = "${meta.labelAr} · $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }
            LiquidGlassIconButton(
                icon = Icons.Outlined.Unarchive,
                contentDescription = "استعادة المشروع",
                onClick = onRestore,
                enabled = enabled,
                size = 34.dp,
                tint = colors.accentCyan
            )
            LiquidGlassIconButton(
                icon = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.project_edit),
                onClick = onEdit,
                enabled = enabled,
                size = 34.dp,
                tint = colors.textSecondary
            )
            LiquidGlassIconButton(
                icon = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.project_delete),
                onClick = onDelete,
                enabled = enabled,
                size = 34.dp,
                tint = colors.danger
            )
        }
    }
}
