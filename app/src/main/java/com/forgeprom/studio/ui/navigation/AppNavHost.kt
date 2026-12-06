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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.forgeprom.studio.R
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.core.settings.ThemeMode
import com.forgeprom.studio.ui.components.LiquidGlassFloatingBar
import com.forgeprom.studio.ui.components.LiquidGlassIconButton
import com.forgeprom.studio.ui.components.LiquidGlassNavItem
import com.forgeprom.studio.ui.components.LiquidGlassTopBar
import com.forgeprom.studio.ui.i18n.Text
import com.forgeprom.studio.ui.screens.AboutScreen
import com.forgeprom.studio.ui.screens.AnalysisScreen
import com.forgeprom.studio.ui.screens.BackupScreen
import com.forgeprom.studio.ui.screens.CreateScreen
import com.forgeprom.studio.ui.screens.DashboardScreen
import com.forgeprom.studio.ui.screens.EditorScreen
import com.forgeprom.studio.ui.screens.ImageScreen
import com.forgeprom.studio.ui.screens.ModelsScreen
import com.forgeprom.studio.ui.screens.ProjectChatScreen
import com.forgeprom.studio.ui.screens.ProjectConversationsScreen
import com.forgeprom.studio.ui.screens.ProjectDetailScreen
import com.forgeprom.studio.ui.screens.ProjectsHomeScreen
import com.forgeprom.studio.ui.screens.PromptLibraryScreen
import com.forgeprom.studio.ui.screens.ResultScreen
import com.forgeprom.studio.ui.screens.SettingsProvidersScreen
import com.forgeprom.studio.ui.screens.SettingsProvidersTab
import com.forgeprom.studio.ui.screens.StoryBooksScreen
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
    // The generation workflow spans create → analysis → result and therefore
    // shares one ViewModel at the navigation graph owner scope.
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
        Destinations.PROJECT_DETAIL -> "تفاصيل المشروع"
        Destinations.PROJECT_CONVERSATIONS -> "محادثات المشروع"
        Destinations.PROJECT_CHAT -> "محادثة المشروع"
        Destinations.EDITOR -> "محرّر الموجّه"
        Destinations.BACKUP -> "النسخ الاحتياطي"
        Destinations.ABOUT -> "حول التطبيق"
        Destinations.PROMPT_LIBRARY -> "الموجهات السابقة"
        Destinations.STORY_BOOKS -> "مكتبة الكتب"
        Destinations.PROVIDERS -> "مزوّدو الذكاء الاصطناعي"
        else -> null
    }
    val activeTab = navItems.firstOrNull { it.route == currentRoute }
    val activeDockRoute = if (currentRoute == Destinations.PROVIDERS) Destinations.SETTINGS else currentRoute
    val edgeToEdgeBottomScreen = currentRoute == Destinations.PROJECTS ||
        currentRoute == Destinations.SETTINGS ||
        currentRoute == Destinations.PROVIDERS
    // شاشتا الصور والنتيجة تديران شريطهما العلوي وهدومش الداخلي، لذلك نستبعد
    // كروم التنقل العام لهما حتى لا يتكرر الشريط أو تتداخل الأزرار السفلية.
    val fullScreenRoute = currentRoute == Destinations.IMAGE || currentRoute == Destinations.RESULT
    val hazeState = remember { HazeState() }

    LiquidMeshBackground(hazeState = hazeState) {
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
                            NavHost(
                                navController = nav,
                                startDestination = Destinations.DASHBOARD,
                                modifier = Modifier
                                    .widthIn(max = 960.dp)
                                    .fillMaxSize()
                            ) {
                                composable(Destinations.DASHBOARD) {
                                    DashboardScreen(
                                        container = container,
                                        onCreate = { nav.navigate(Destinations.CREATE) },
                                        onProjects = { select(Destinations.PROJECTS) },
                                        onImage = { nav.navigate(Destinations.IMAGE) },
                                        onAbout = { nav.navigate(Destinations.ABOUT) },
                                        onPromptHistory = { nav.navigate(Destinations.PROMPT_LIBRARY) },
                                        onStoryBooks = { nav.navigate(Destinations.STORY_BOOKS) }
                                    )
                                }
                                composable(Destinations.CREATE) {
                                    CreateScreen(
                                        container = container,
                                        viewModel = generationViewModel,
                                        onAnalyzed = { nav.navigate(Destinations.ANALYSIS) }
                                    )
                                }
                                composable(Destinations.ANALYSIS) {
                                    AnalysisScreen(
                                        container = container,
                                        viewModel = generationViewModel,
                                        onApproved = { nav.navigate(Destinations.RESULT) }
                                    )
                                }
                                composable(Destinations.RESULT) {
                                    val lifecycleOwner = LocalLifecycleOwner.current
                                    val settings by container.settings.settings.collectAsStateWithLifecycle(
                                        initialValue = AppSettings(),
                                        lifecycle = lifecycleOwner.lifecycle
                                    )
                                    ResultScreen(
                                        container = container,
                                        onSaved = { id -> nav.navigate(Destinations.projectDetail(id)) },
                                        onBack = { nav.popBackStack() },
                                        onRegenerate = {
                                            generationViewModel.generate(settings.promptLanguage)
                                        },
                                        viewModel = generationViewModel
                                    )
                                }
                                composable(Destinations.IMAGE) {
                                    ImageScreen(
                                        container = container,
                                        generationViewModel = generationViewModel,
                                        onUseAnalysis = { nav.navigate(Destinations.ANALYSIS) },
                                        onBack = { nav.popBackStack() }
                                    )
                                }
                                composable(Destinations.PROJECTS) {
                                    ProjectsHomeScreen(
                                        container = container,
                                        viewModel = projectsViewModel,
                                        onOpen = { id -> nav.navigate(Destinations.projectDetail(id)) },
                                        onCreatePrompt = { select(Destinations.CREATE) },
                                        onOpenImageAnalysis = { nav.navigate(Destinations.IMAGE) },
                                        onOpenPromptLibrary = { nav.navigate(Destinations.PROMPT_LIBRARY) },
                                        onOpenStoryBooks = { nav.navigate(Destinations.STORY_BOOKS) },
                                        onOpenProviders = { nav.navigate(Destinations.PROVIDERS) },
                                        onOpenSettings = { select(Destinations.SETTINGS) },
                                        bottomBarClearance = glassBottomClearance
                                    )
                                }
                                composable(Destinations.PROMPT_LIBRARY) {
                                    PromptLibraryScreen(
                                        container = container,
                                        onOpenPrompt = { id -> nav.navigate(Destinations.editor(id)) }
                                    )
                                }
                                composable(Destinations.STORY_BOOKS) {
                                    StoryBooksScreen(container = container, viewModel = storyBooksViewModel)
                                }
                                composable(Destinations.PROJECT_DETAIL) { entry ->
                                    val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                                    ProjectDetailScreen(
                                        container = container,
                                        projectId = id,
                                        onOpenEditor = { promptId -> nav.navigate(Destinations.editor(promptId)) },
                                        onOpenConversations = { projectId ->
                                            nav.navigate(Destinations.projectConversations(projectId))
                                        }
                                    )
                                }
                                composable(Destinations.PROJECT_CONVERSATIONS) { entry ->
                                    val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
                                    ProjectConversationsScreen(
                                        container = container,
                                        viewModel = conversationsViewModel,
                                        projectId = projectId,
                                        onOpenConversation = { id -> nav.navigate(Destinations.projectChat(id)) }
                                    )
                                }
                                composable(Destinations.PROJECT_CHAT) { entry ->
                                    val conversationId = entry.arguments?.getString("conversationId")?.toLongOrNull() ?: 0L
                                    ProjectChatScreen(
                                        container = container,
                                        viewModel = projectChatViewModel,
                                        conversationId = conversationId,
                                        onOpenModels = { select(Destinations.MODELS) },
                                        onOpenSettings = { select(Destinations.SETTINGS) }
                                    )
                                }
                                composable(Destinations.EDITOR) { entry ->
                                    val promptId = entry.arguments?.getString("promptId")?.toLongOrNull() ?: 0L
                                    EditorScreen(
                                        container = container,
                                        viewModel = editorViewModel,
                                        promptId = promptId,
                                        onDone = { nav.popBackStack() }
                                    )
                                }
                                composable(Destinations.MODELS) {
                                    ModelsScreen(
                                        container = container,
                                        onOpenProviders = { nav.navigate(Destinations.PROVIDERS) }
                                    )
                                }
                                composable(Destinations.PROVIDERS) {
                                    SettingsProvidersScreen(
                                        container = container,
                                        onBackup = { nav.navigate(Destinations.BACKUP) },
                                        onAbout = { nav.navigate(Destinations.ABOUT) },
                                        onSignOut = onSignOut,
                                        initialTab = SettingsProvidersTab.PROVIDERS,
                                        bottomBarClearance = glassBottomClearance
                                    )
                                }
                                composable(Destinations.SETTINGS) {
                                    SettingsProvidersScreen(
                                        container = container,
                                        onBackup = { nav.navigate(Destinations.BACKUP) },
                                        onAbout = { nav.navigate(Destinations.ABOUT) },
                                        onSignOut = onSignOut,
                                        initialTab = SettingsProvidersTab.SETTINGS,
                                        bottomBarClearance = glassBottomClearance
                                    )
                                }
                                composable(Destinations.BACKUP) { BackupScreen(container = container) }
                                composable(Destinations.ABOUT) { AboutScreen() }
                            }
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
            }
        }
    }
}
