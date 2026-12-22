package com.forgeprom.studio.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.forgeprom.studio.core.AppContainer
import com.forgeprom.studio.core.settings.AppSettings
import com.forgeprom.studio.ui.screens.AboutScreen
import com.forgeprom.studio.ui.screens.AnalysisScreen
import com.forgeprom.studio.ui.screens.BackupScreen
import com.forgeprom.studio.ui.screens.CinematicPromptScreen
import com.forgeprom.studio.ui.screens.DashboardScreen
import com.forgeprom.studio.ui.screens.EditorScreen
import com.forgeprom.studio.ui.screens.ImageScreen
import com.forgeprom.studio.ui.screens.ModelsScreen
import com.forgeprom.studio.ui.screens.ProjectChatScreen
import com.forgeprom.studio.ui.screens.ProjectConversationsScreen
import com.forgeprom.studio.ui.screens.ProjectDetailScreen
import com.forgeprom.studio.ui.screens.ProjectsHomeScreen
import com.forgeprom.studio.ui.screens.PromptBuilderScreen
import com.forgeprom.studio.ui.screens.PromptBuilderSeed
import com.forgeprom.studio.ui.screens.PromptLibraryScreen
import com.forgeprom.studio.ui.screens.ResultScreen
import com.forgeprom.studio.ui.screens.SettingsProvidersScreen
import com.forgeprom.studio.ui.screens.SettingsProvidersTab
import com.forgeprom.studio.ui.screens.StoryBooksScreen
import com.forgeprom.studio.ui.screens.TemplatesLibraryScreen
import com.forgeprom.studio.ui.state.ConversationsViewModel
import com.forgeprom.studio.ui.state.EditorViewModel
import com.forgeprom.studio.ui.state.GenerationViewModel
import com.forgeprom.studio.ui.state.ProjectChatViewModel
import com.forgeprom.studio.ui.state.ProjectsViewModel
import com.forgeprom.studio.ui.state.StoryBooksViewModel

/** انتقالات زجاجية موحّدة: fade ناعم مع انزلاق أفقي خفيف. */
private fun NavGraphBuilder.glassComposable(
    route: String,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        enterTransition = {
            fadeIn(animationSpec = tween(240)) +
                slideInHorizontally(animationSpec = tween(240)) { it / 14 }
        },
        exitTransition = { fadeOut(animationSpec = tween(180)) },
        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
        popExitTransition = {
            fadeOut(animationSpec = tween(180)) +
                slideOutHorizontally(animationSpec = tween(180)) { -it / 14 }
        },
        content = content
    )
}

/**
 * رسم التنقل المركزي لكل شاشات ForgeProm. يفصل المسارات عن الهيكل الخارجي
 * ويستخدم ViewModels وقاعدة البيانات الحالية دون تغيير عقدهما.
 */
@Composable
fun ForgePromNavGraph(
    navController: NavHostController,
    container: AppContainer,
    generationViewModel: GenerationViewModel,
    projectsViewModel: ProjectsViewModel,
    editorViewModel: EditorViewModel,
    conversationsViewModel: ConversationsViewModel,
    projectChatViewModel: ProjectChatViewModel,
    storyBooksViewModel: StoryBooksViewModel,
    promptSeed: PromptBuilderSeed?,
    onConsumePromptSeed: () -> Unit,
    onApplyTemplate: (PromptBuilderSeed) -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenTopMenu: () -> Unit,
    onSignOut: () -> Unit,
    glassBottomClearance: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.DASHBOARD,
        modifier = modifier
            .widthIn(max = 960.dp)
            .fillMaxSize(),
        enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 14 } },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 14 } }
    ) {
        glassComposable(Destinations.DASHBOARD) {
            DashboardScreen(
                container = container,
                onCreate = { navController.navigate(Destinations.CREATE) },
                onProjects = { onSelectTab(Destinations.PROJECTS) },
                onImage = { navController.navigate(Destinations.IMAGE) },
                onTemplates = { navController.navigate(Destinations.TEMPLATES) },
                onAbout = { navController.navigate(Destinations.ABOUT) },
                onPromptHistory = { navController.navigate(Destinations.PROMPT_LIBRARY) },
                onStoryBooks = { navController.navigate(Destinations.STORY_BOOKS) },
                onCinematic = { navController.navigate(Destinations.CINEMATIC) }
            )
        }

        glassComposable(Destinations.CREATE) {
            PromptBuilderScreen(
                container = container,
                viewModel = generationViewModel,
                seed = promptSeed,
                onAnalyzed = { navController.navigate(Destinations.ANALYSIS) },
                onGenerated = { navController.navigate(Destinations.RESULT) },
                onBack = { navController.popBackStack() },
                onOpenProviders = { onSelectTab(Destinations.MODELS) },
                onConsumeSeed = onConsumePromptSeed
            )
        }

        glassComposable(Destinations.ANALYSIS) {
            AnalysisScreen(
                container = container,
                viewModel = generationViewModel,
                onApproved = { navController.navigate(Destinations.RESULT) }
            )
        }

        glassComposable(Destinations.RESULT) {
            val lifecycleOwner = LocalLifecycleOwner.current
            val settings by container.settings.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
                lifecycle = lifecycleOwner.lifecycle
            )
            ResultScreen(
                container = container,
                onSaved = { id -> navController.navigate(Destinations.projectDetail(id)) },
                onBack = { navController.popBackStack() },
                onRegenerate = { generationViewModel.generate(settings.promptLanguage) },
                viewModel = generationViewModel,
                onOpenMenu = onOpenTopMenu
            )
        }

        glassComposable(Destinations.IMAGE) {
            ImageScreen(
                container = container,
                generationViewModel = generationViewModel,
                onUseAnalysis = { navController.navigate(Destinations.ANALYSIS) },
                onBack = { navController.popBackStack() },
                onOpenMenu = onOpenTopMenu
            )
        }

        glassComposable(Destinations.PROJECTS) {
            ProjectsHomeScreen(
                container = container,
                viewModel = projectsViewModel,
                onOpen = { id -> navController.navigate(Destinations.projectDetail(id)) },
                onCreatePrompt = { onSelectTab(Destinations.CREATE) },
                onOpenImageAnalysis = { navController.navigate(Destinations.IMAGE) },
                onOpenPromptLibrary = { navController.navigate(Destinations.PROMPT_LIBRARY) },
                onOpenTemplates = { navController.navigate(Destinations.TEMPLATES) },
                onOpenStoryBooks = { navController.navigate(Destinations.STORY_BOOKS) },
                onOpenProviders = { onSelectTab(Destinations.MODELS) },
                onOpenSettings = { onSelectTab(Destinations.SETTINGS) },
                bottomBarClearance = glassBottomClearance
            )
        }

        glassComposable(Destinations.TEMPLATES) {
            TemplatesLibraryScreen(
                container = container,
                onApply = { seed ->
                    onApplyTemplate(seed)
                    navController.navigate(Destinations.CREATE) {
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        glassComposable(Destinations.PROMPT_LIBRARY) {
            PromptLibraryScreen(
                container = container,
                onOpenPrompt = { id -> navController.navigate(Destinations.editor(id)) }
            )
        }

        glassComposable(Destinations.STORY_BOOKS) {
            StoryBooksScreen(container = container, viewModel = storyBooksViewModel)
        }

        glassComposable(Destinations.CINEMATIC) {
            CinematicPromptScreen(
                container = container,
                onSaved = { id -> navController.navigate(Destinations.projectDetail(id)) }
            )
        }

        glassComposable(Destinations.PROJECT_DETAIL) { entry ->
            val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
            ProjectDetailScreen(
                container = container,
                projectId = id,
                onOpenEditor = { promptId -> navController.navigate(Destinations.editor(promptId)) },
                onOpenConversations = { projectId ->
                    navController.navigate(Destinations.projectConversations(projectId))
                }
            )
        }

        glassComposable(Destinations.PROJECT_CONVERSATIONS) { entry ->
            val projectId = entry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            ProjectConversationsScreen(
                container = container,
                viewModel = conversationsViewModel,
                projectId = projectId,
                onOpenConversation = { id -> navController.navigate(Destinations.projectChat(id)) }
            )
        }

        glassComposable(Destinations.PROJECT_CHAT) { entry ->
            val conversationId = entry.arguments?.getString("conversationId")?.toLongOrNull() ?: 0L
            ProjectChatScreen(
                container = container,
                viewModel = projectChatViewModel,
                conversationId = conversationId,
                onOpenModels = { onSelectTab(Destinations.MODELS) },
                onOpenSettings = { onSelectTab(Destinations.SETTINGS) }
            )
        }

        glassComposable(Destinations.EDITOR) { entry ->
            val promptId = entry.arguments?.getString("promptId")?.toLongOrNull() ?: 0L
            EditorScreen(
                container = container,
                viewModel = editorViewModel,
                promptId = promptId,
                onDone = { navController.popBackStack() },
                onOpenCinematic = { navController.navigate(Destinations.CINEMATIC) }
            )
        }

        glassComposable(Destinations.MODELS) {
            ModelsScreen(
                container = container,
                onOpenProviders = { navController.navigate(Destinations.PROVIDERS) }
            )
        }

        glassComposable(Destinations.PROVIDERS) {
            SettingsProvidersScreen(
                container = container,
                onBackup = { navController.navigate(Destinations.BACKUP) },
                onAbout = { navController.navigate(Destinations.ABOUT) },
                onSignOut = onSignOut,
                initialTab = SettingsProvidersTab.PROVIDERS,
                bottomBarClearance = glassBottomClearance
            )
        }

        glassComposable(Destinations.SETTINGS) {
            SettingsProvidersScreen(
                container = container,
                onBackup = { navController.navigate(Destinations.BACKUP) },
                onAbout = { navController.navigate(Destinations.ABOUT) },
                onSignOut = onSignOut,
                initialTab = SettingsProvidersTab.SETTINGS,
                bottomBarClearance = glassBottomClearance
            )
        }

        glassComposable(Destinations.BACKUP) { BackupScreen(container = container) }
        glassComposable(Destinations.ABOUT) { AboutScreen() }
    }
}
