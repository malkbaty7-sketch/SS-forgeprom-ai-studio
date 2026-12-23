package com.forgeprom.studio.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.forgeprom.studio.R
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.settings.ThemeMode
import com.forgeprom.studio.ui.components.LiquidGlassFloatingBar
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassNavItem
import com.forgeprom.studio.ui.components.LiquidGlassTopBar
import com.forgeprom.studio.ui.components.LiquidToastController
import com.forgeprom.studio.ui.components.LiquidToastHost
import com.forgeprom.studio.ui.components.LiquidTopMenu
import com.forgeprom.studio.ui.components.LiquidTopMenuButton
import com.forgeprom.studio.ui.components.LiquidTopMenuItem
import com.forgeprom.studio.ui.components.LocalLiquidToast
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.screens.PromptBuilderSeed
import com.forgeprom.studio.ui.state.ConversationsViewModel
import com.forgeprom.studio.ui.state.EditorViewModel
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.state.ProjectChatViewModel
import com.forgeprom.studio.ui.state.ProjectsViewModel
import com.forgeprom.studio.ui.state.StoryBooksViewModel
import com.forgeprom.studio.ui.state.appViewModel
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private val baseNavItems = listOf(
    LiquidGlassNavItem(Destinations.DASHBOARD, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    LiquidGlassNavItem(Destinations.CREATE, "توليد", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    LiquidGlassNavItem(Destinations.PROJECTS, "المشاريع", Icons.Filled.Folder, Icons.Outlined.Folder),
    LiquidGlassNavItem(Destinations.MODELS, "المحركات", Icons.Filled.Memory, Icons.Outlined.Memory),
    LiquidGlassNavItem(Destinations.SETTINGS, "الإعدادات", Icons.Filled.Tune, Icons.Outlined.Tune)
)

@Composable
fun AppNavHost(container: AppContainer, onSignOut: () -> Unit = {}) {
    val nav: NavHostController = rememberNavController()
    val generationViewModel: GenerationViewModel = appViewModel(container)
    val projectsViewModel: ProjectsViewModel = appViewModel(container)
    val editorViewModel: EditorViewModel = appViewModel(container)
    val conversationsViewModel: ConversationsViewModel = appViewModel(container)
    val projectChatViewModel: ProjectChatViewModel = appViewModel(container)
    val storyBooksViewModel: StoryBooksViewModel = appViewModel(container)

    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val hubState by container.providerConnections.state.collectAsState()
    val enabledProviders = remember(hubState.connections) { hubState.connections.count { it.enabled } }
    val navItems = remember(enabledProviders) {
        baseNavItems.map { item ->
            if (item.route == Destinations.SETTINGS) item.copy(badgeCount = enabledProviders) else item
        }
    }

    val colors = LiquidGlassTheme.colors
    val themeState = LiquidGlassTheme.state
    val hazeState = remember { HazeState() }
    val toastController = remember { LiquidToastController() }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var promptSeed by remember { mutableStateOf<PromptBuilderSeed?>(null) }

    LaunchedEffect(currentRoute) {
        topMenuExpanded = false
    }

    fun select(route: String) {
        if (currentRoute == route) return
        nav.navigate(route) {
            popUpTo(Destinations.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val detailTitle = when (currentRoute) {
        Destinations.ANALYSIS -> "التحليل"
        Destinations.RESULT -> "النتيجة"
        Destinations.IMAGE -> "الصورة"
        Destinations.TEMPLATES -> "مكتبة القوالب"
        Destinations.PROJECT_DETAIL -> "تفاصيل المشروع"
        Destinations.PROJECT_CONVERSATIONS -> "محادثات المشروع"
        Destinations.PROJECT_CHAT -> "محادثات المشروع"
        Destinations.EDITOR -> "محرّر الموجّه"
        Destinations.BACKUP -> "النسخ الاحتياطي"
        Destinations.ABOUT -> "حول التطبيق"
        Destinations.PROMPT_LIBRARY -> "الموجهات السابقة"
        Destinations.STORY_BOOKS -> "مكتبة الكتب"
        Destinations.PROVIDERS -> "مزوّدو الذكاء الاصطناعي"
        Destinations.CINEMATIC -> "صانع برومبتات الفيديو"
        else -> null
    }
    val activeTab = navItems.firstOrNull { it.route == currentRoute }
    val activeDockRoute = when (currentRoute) {
        Destinations.PROVIDERS -> Destinations.MODELS
        Destinations.TEMPLATES -> Destinations.CREATE
        else -> currentRoute
    }
    val edgeToEdgeBottomScreen = currentRoute == Destinations.PROJECTS ||
        currentRoute == Destinations.SETTINGS ||
        currentRoute == Destinations.PROVIDERS
    val fullScreenRoute = currentRoute == Destinations.IMAGE || currentRoute == Destinations.RESULT

    LiquidMeshBackground(hazeState = hazeState) {
        CompositionLocalProvider(LocalLiquidToast provides toastController) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 720.dp && maxHeight >= 500.dp
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val glassBottomClearance = if (wide) 24.dp else 98.dp + navBarBottom
                val contentModifier = when {
                    fullScreenRoute -> Modifier
                    wide -> Modifier.navigationBarsPadding()
                    edgeToEdgeBottomScreen -> Modifier
                    else -> Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                }

                val themeIcon = when (themeState.themeMode) {
                    ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                }

                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        if (!fullScreenRoute) {
                            LiquidGlassTopBar(
                                title = detailTitle ?: activeTab?.label ?: "Forgeprom",
                                onBack = if (detailTitle != null) {
                                    { nav.popBackStack() }
                                } else {
                                    null
                                },
                                leading = if (detailTitle == null) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.glassChip)
                                                .border(
                                                    width = 0.9.dp,
                                                    brush = LiquidGlassTheme.specularBorderBrush(colors),
                                                    shape = RoundedCornerShape(12.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_brand),
                                                contentDescription = null,
                                                tint = colors.accentPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                actions = {
                                    LiquidTopMenuButton(
                                        expanded = topMenuExpanded,
                                        onClick = { topMenuExpanded = !topMenuExpanded }
                                    )
                                    LiquidGlassIconButton(
                                        icon = themeIcon,
                                        contentDescription = "المظهر",
                                        onClick = { themeState.cycleMode() },
                                        size = 36.dp,
                                        tint = colors.iconPrimary
                                    )
                                }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (wide && !fullScreenRoute) {
                                NavigationRail(
                                    containerColor = colors.glassDock,
                                    contentColor = colors.textPrimary
                                ) {
                                    navItems.forEach { tab ->
                                        val selected = activeDockRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { select(tab.route) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.icon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = colors.activePillText,
                                                selectedTextColor = colors.textPrimary,
                                                indicatorColor = colors.activePillBg,
                                                unselectedIconColor = colors.iconMuted,
                                                unselectedTextColor = colors.textSecondary
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(0.75.dp)
                                        .background(colors.divider)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .hazeSource(state = hazeState, zIndex = 1f, key = "app-content")
                                    .then(contentModifier),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                ForgePromNavGraph(
                                    navController = nav,
                                    container = container,
                                    generationViewModel = generationViewModel,
                                    projectsViewModel = projectsViewModel,
                                    editorViewModel = editorViewModel,
                                    conversationsViewModel = conversationsViewModel,
                                    projectChatViewModel = projectChatViewModel,
                                    storyBooksViewModel = storyBooksViewModel,
                                    promptSeed = promptSeed,
                                    onConsumePromptSeed = { promptSeed = null },
                                    onApplyTemplate = { promptSeed = it },
                                    onSelectTab = ::select,
                                    onOpenTopMenu = { topMenuExpanded = true },
                                    onSignOut = onSignOut,
                                    glassBottomClearance = glassBottomClearance,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (!wide && !fullScreenRoute) {
                        LiquidGlassFloatingBar(
                            items = navItems,
                            currentRoute = activeDockRoute,
                            onSelect = ::select,
                            hazeState = hazeState,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    LiquidTopMenu(
                        visible = topMenuExpanded,
                        onDismiss = { topMenuExpanded = false },
                        items = listOf(
                            LiquidTopMenuItem("المشاريع", Icons.Outlined.Folder, colors.accentPrimary) {
                                select(Destinations.PROJECTS)
                            },
                            LiquidTopMenuItem("تحليل الصور", Icons.Outlined.Image, colors.accentCyan) {
                                nav.navigate(Destinations.IMAGE)
                            },
                            LiquidTopMenuItem("القوالب", Icons.Outlined.MenuBook, colors.accentGold) {
                                nav.navigate(Destinations.TEMPLATES)
                            },
                            LiquidTopMenuItem("صانع برومبتات الفيديو", Icons.Outlined.Movie, colors.accentPrimary) {
                                nav.navigate(Destinations.CINEMATIC)
                            },
                            LiquidTopMenuItem("مكتبة الموجهات", Icons.Outlined.History, colors.accentCyan) {
                                nav.navigate(Destinations.PROMPT_LIBRARY)
                            },
                            LiquidTopMenuItem("مكتبة الكتب", Icons.Outlined.MenuBook, colors.accentGold) {
                                nav.navigate(Destinations.STORY_BOOKS)
                            },
                            LiquidTopMenuItem("النسخ الاحتياطي", Icons.Outlined.Backup, colors.actionBlue) {
                                nav.navigate(Destinations.BACKUP)
                            },
                            LiquidTopMenuItem("المحركات", Icons.Outlined.Cloud, colors.actionBlue) {
                                select(Destinations.MODELS)
                            },
                            LiquidTopMenuItem("الإعدادات", Icons.Outlined.Settings, colors.bentoPurple) {
                                select(Destinations.SETTINGS)
                            }
                        )
                    )

                    LiquidToastHost(
                        controller = toastController,
                        bottomPadding = if (fullScreenRoute) 24.dp else 96.dp
                    )
                }
            }
        }
    }
}
