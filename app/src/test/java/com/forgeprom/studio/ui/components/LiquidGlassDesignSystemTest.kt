package com.forgeprom.studio.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.settings.ThemeMode
import com.forgeprom.studio.ui.screens.ProjectSummaryUi
import com.forgeprom.studio.ui.screens.ProjectsHomeScreen
import com.forgeprom.studio.ui.screens.SettingsProvidersScreen
import com.forgeprom.studio.ui.screens.formatTokenBudget
import com.forgeprom.studio.ui.screens.projectKindMeta
import com.forgeprom.studio.ui.theme.AppThemeMode
import com.forgeprom.studio.ui.theme.DarkLiquidGlassColors
import com.forgeprom.studio.ui.theme.DarkLiquidPalette
import com.forgeprom.studio.ui.theme.ForgePromLiquidTheme
import com.forgeprom.studio.ui.theme.GlassStyle
import com.forgeprom.studio.ui.theme.LightLiquidGlassColors
import com.forgeprom.studio.ui.theme.LightLiquidPalette
import com.forgeprom.studio.ui.theme.LiquidGlassPalette
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidGlassThemeState
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.LocalLiquidHazeState
import com.forgeprom.studio.ui.theme.LocalLiquidPalette
import com.forgeprom.studio.ui.theme.resolveIsDark
import com.forgeprom.studio.ui.theme.resolveLiquidPalette
import com.forgeprom.studio.ui.theme.toAppThemeMode
import com.forgeprom.studio.ui.theme.toThemeMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidGlassDesignSystemTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun themeModeResolvesDarkAndCyclesDeterministically() {
        assertTrue(resolveIsDark(ThemeMode.DARK, systemDark = false))
        assertFalse(resolveIsDark(ThemeMode.LIGHT, systemDark = true))
        assertTrue(resolveIsDark(ThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveIsDark(ThemeMode.SYSTEM, systemDark = false))

        var chosen: ThemeMode? = null
        val state = LiquidGlassThemeState(ThemeMode.SYSTEM, isDark = false) { chosen = it }
        assertEquals(ThemeMode.LIGHT, state.nextMode())
        state.cycleMode()
        assertEquals(ThemeMode.LIGHT, chosen)
        assertEquals(ThemeMode.DARK, LiquidGlassThemeState(ThemeMode.LIGHT, isDark = false).nextMode())
        assertEquals(ThemeMode.SYSTEM, LiquidGlassThemeState(ThemeMode.DARK, isDark = true).nextMode())
    }

    @Test
    fun segmentedControlAndCapsuleDispatchSelection() {
        var selectedTab = "settings"
        var capsuleClicked = false
        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false) {
                LiquidMeshBackground(animated = false) {
                    LiquidBentoCard(title = "اختبار الزجاج") {
                        LiquidGlassSegmentedControl(
                            segments = listOf(
                                LiquidGlassSegment("settings", "الإعدادات"),
                                LiquidGlassSegment("providers", "مركز المزوّدين", badge = "2")
                            ),
                            selected = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                        LiquidGlassCapsule(
                            label = "#تصميم",
                            selected = false,
                            onClick = { capsuleClicked = true }
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("مركز المزوّدين").performClick()
        assertEquals("providers", selectedTab)
        compose.onNodeWithText("#تصميم").performClick()
        assertTrue(capsuleClicked)
    }

    @Test
    fun bentoMetricTileAndFloatingBarRenderAndSelect() {
        var activeRoute = "home"
        val items = listOf(
            LiquidGlassNavItem("home", "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
            LiquidGlassNavItem("projects", "المشاريع", Icons.Filled.Folder, Icons.Outlined.Folder),
            LiquidGlassNavItem("settings", "الإعدادات", Icons.Filled.Tune, Icons.Outlined.Tune, badgeCount = 1)
        )
        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.LIGHT, animatedMesh = false) {
                Column {
                    LiquidBentoRow {
                        LiquidBentoMetricTile(
                            icon = Icons.Outlined.Folder,
                            value = "7",
                            label = "مشاريع"
                        )
                    }
                    LiquidGlassFloatingBar(
                        items = items,
                        currentRoute = activeRoute,
                        onSelect = { activeRoute = it }
                    )
                }
            }
        }
        compose.onNodeWithText("7").assertIsDisplayed()
        compose.onNodeWithText("المشاريع").performClick()
        assertEquals("projects", activeRoute)
    }

    @Test
    fun projectKindAndBudgetFormattersCoverExpectedValues() {
        assertEquals("تطبيق", projectKindMeta("app").labelAr)
        assertEquals("ميزة", projectKindMeta("feature").labelAr)
        assertEquals("تعديل", projectKindMeta("edit").labelAr)
        assertEquals("تحليل", projectKindMeta("analysis").labelAr)
        assertEquals("موجّه", projectKindMeta("prompt").labelAr)
        assertEquals("موجّه", projectKindMeta("unknown").labelAr)

        assertEquals("بلا حد", formatTokenBudget(0L))
        assertEquals("500", formatTokenBudget(500L))
        assertEquals("50K", formatTokenBudget(50_000L))
        assertEquals("200K", formatTokenBudget(200_000L))
        assertEquals("1M", formatTokenBudget(1_000_000L))
    }

    @Test
    fun hazeStatePropagatesThroughMeshAndLayeredGlassSurfacesRender() {
        assertEquals(14.dp, glassBlurRadius(GlassElevation.UltraThin))
        assertEquals(20.dp, glassBlurRadius(GlassElevation.Regular))
        assertEquals(24.dp, glassBlurRadius(GlassElevation.Elevated))
        assertEquals(22.dp, glassBlurRadius(GlassElevation.Tinted))
        assertEquals(28.dp, glassBlurRadius(GlassElevation.Dock))

        val darkStyle = LiquidGlassTheme.hazeStyle(
            colors = DarkLiquidGlassColors,
            tintColor = DarkLiquidGlassColors.glassDock.copy(alpha = 0.52f),
            fallbackColor = DarkLiquidGlassColors.glassDock,
            blurRadius = glassBlurRadius(GlassElevation.Dock)
        )
        assertEquals(DarkLiquidGlassColors.canvasBase, darkStyle.backgroundColor)
        assertEquals(28.dp, darkStyle.blurRadius)

        val lightStyle = LiquidGlassTheme.hazeStyle(
            colors = LightLiquidGlassColors,
            tintColor = LightLiquidGlassColors.glassSurface.copy(alpha = 0.50f),
            fallbackColor = LightLiquidGlassColors.glassSurface
        )
        assertEquals(LightLiquidGlassColors.canvasBase, lightStyle.backgroundColor)
        assertEquals(20.dp, lightStyle.blurRadius)

        var providedState: HazeState? = null
        var rootState: HazeState? = null
        val items = listOf(
            LiquidGlassNavItem("home", "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
            LiquidGlassNavItem("projects", "المشاريع", Icons.Filled.Folder, Icons.Outlined.Folder)
        )
        compose.setContent {
            val shared = remember { HazeState() }
            rootState = shared
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false, blurEnabled = true) {
                LiquidMeshBackground(animated = false, hazeState = shared) {
                    providedState = LocalLiquidHazeState.current
                    Column(modifier = Modifier.fillMaxSize()) {
                        LiquidGlassTopBar(title = "شريط التمويه")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .hazeSource(state = shared, zIndex = 1f, key = "test-content")
                        ) {
                            LiquidBentoCard(title = "بطاقة مموّهة") {
                                LiquidGlassCapsule(label = "Haze 1.5.4", selected = true)
                            }
                        }
                        LiquidGlassFloatingBar(
                            items = items,
                            currentRoute = "home",
                            onSelect = {},
                            hazeState = shared
                        )
                    }
                }
            }
        }
        assertNotNull(providedState)
        assertSame(rootState, providedState)
        compose.onNodeWithText("شريط التمويه").assertIsDisplayed()
        compose.onNodeWithText("بطاقة مموّهة").assertIsDisplayed()
        compose.onNodeWithText("Haze 1.5.4").assertIsDisplayed()
    }

    @Test
    fun forgePromLiquidThemeAndOpaqueModesResolveExactPaletteAndRtl() {
        assertEquals(ThemeMode.DARK, AppThemeMode.DARK.toThemeMode())
        assertEquals(ThemeMode.LIGHT, AppThemeMode.LIGHT.toThemeMode())
        assertEquals(ThemeMode.SYSTEM, AppThemeMode.AUTO.toThemeMode())
        assertEquals(AppThemeMode.AUTO, ThemeMode.SYSTEM.toAppThemeMode())

        assertEquals(Color(0xFFE9F07E), DarkLiquidPalette.activePillBg)
        assertEquals(Color(0xFFE3EC63), LightLiquidPalette.activePillBg)
        assertEquals(Color(0xFF2882EB), DarkLiquidPalette.actionBlue)
        assertEquals(Color(0xFF247CE6), LightLiquidPalette.actionBlue)

        val darkOpaque = resolveLiquidPalette(isDark = true, glassStyle = GlassStyle.SIMPLE_OPAQUE)
        assertEquals(Color(0xFF211A3D), darkOpaque.glassSurface)
        assertEquals(GlassStyle.SIMPLE_OPAQUE, darkOpaque.glassStyle)

        val lightReduced = resolveLiquidPalette(isDark = false, reduceTransparency = true)
        assertEquals(Color(0xFFFFFFFF), lightReduced.glassSurface)
        assertTrue(lightReduced.reduceTransparency)

        val opaqueState = LiquidGlassThemeState(
            themeMode = ThemeMode.DARK,
            isDark = true,
            blurEnabled = true,
            glassStyle = GlassStyle.SIMPLE_OPAQUE
        )
        assertTrue(opaqueState.isOpaqueMode)
        assertFalse(opaqueState.effectiveBlurEnabled)

        var observedPalette: LiquidGlassPalette? = null
        var observedDir: LayoutDirection? = null
        var observedEffectiveBlur = true
        compose.setContent {
            ForgePromLiquidTheme(
                themeMode = AppThemeMode.DARK,
                glassStyle = GlassStyle.LIQUID_GLASS,
                reduceTransparency = true
            ) {
                observedPalette = LocalLiquidPalette.current
                observedDir = LocalLayoutDirection.current
                observedEffectiveBlur = LiquidGlassTheme.state.effectiveBlurEnabled
                LiquidMeshBackground(animated = false) {
                    LiquidBentoCard(title = "لوحة معتمة") {}
                }
            }
        }
        assertEquals(LayoutDirection.Rtl, observedDir)
        assertEquals(Color(0xFF211A3D), observedPalette?.glassSurface)
        assertEquals(Color(0xFFE9F07E), observedPalette?.activePillBg)
        assertFalse(observedEffectiveBlur)
        compose.onNodeWithText("لوحة معتمة").assertIsDisplayed()
    }

    @Test
    fun standaloneProjectsHomeScreenFiltersCategoriesAndOpensQuickActions() {
        val sampleProjects = listOf(
            ProjectSummaryUi("1", "موجه متجر إلكتروني", "هيكلة شاشات البيع والسلة", "الموجهات", "اليوم"),
            ProjectSummaryUi("2", "تحليل شاشة الدفع", "استخراج الألوان والتباين", "تحليل الصور", "أمس")
        )
        var openedId: String? = null
        var createdCount = 0
        var imageClicks = 0
        var settingsClicks = 0

        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false) {
                ProjectsHomeScreen(
                    projects = sampleProjects,
                    onOpenProject = { openedId = it },
                    onCreateNewProject = { createdCount++ },
                    onOpenImageAnalysis = { imageClicks++ },
                    onOpenPromptGenerator = {},
                    onOpenSettings = { settingsClicks++ }
                )
            }
        }

        compose.onNodeWithText("مشاريعك").assertIsDisplayed()
        compose.onNodeWithText("البدء السريع").assertIsDisplayed()
        compose.onNodeWithText("القوالب").assertIsDisplayed()
        compose.onNodeWithText("موجه متجر إلكتروني").assertIsDisplayed()

        // تصفية بكبسولة «تحليل الصور» تضع المشروع المطابق في بطاقة أحدث مشروع
        compose.onNode(hasText("تحليل الصور") and isSelectable()).performClick()
        compose.onNodeWithText("تحليل شاشة الدفع").performClick()
        assertEquals("2", openedId)

        // فتح قائمة الإجراءات السريعة من FloatingGlassDock وتنفيذ إجراء الإنشاء
        compose.onNodeWithContentDescription("إجراء سريع جديد").performClick()
        compose.onNodeWithText("مشروع موجه جديد").assertIsDisplayed().performClick()
        assertEquals(1, createdCount)

        // النقر على زر الإعدادات العلوي
        compose.onNodeWithContentDescription("القائمة والإعدادات").performClick()
        assertEquals(1, settingsClicks)

        // النقر على زر تحليل لقطة الشاشة في الشريط العائم
        compose.onNodeWithContentDescription("تحليل لقطة شاشة UI").performClick()
        assertEquals(1, imageClicks)
    }

    @Test
    fun standaloneSettingsProvidersScreenDispatchesAppearanceAndProviderCallbacks() {
        var selectedTheme = AppThemeMode.DARK
        var selectedStyle = GlassStyle.LIQUID_GLASS
        var reduced = false
        var openedProvider: String? = null
        var backupClicks = 0

        compose.setContent {
            LiquidGlassTheme(themeMode = ThemeMode.DARK, animatedMesh = false) {
                SettingsProvidersScreen(
                    themeMode = selectedTheme,
                    glassStyle = selectedStyle,
                    reduceTransparency = reduced,
                    onThemeModeChange = { selectedTheme = it },
                    onGlassStyleChange = { selectedStyle = it },
                    onReduceTransparencyChange = { reduced = it },
                    onOpenProviderConfig = { openedProvider = it },
                    onBackupClick = { backupClicks++ }
                )
            }
        }

        compose.onNodeWithText("الإعدادات").assertIsDisplayed()
        compose.onNodeWithText("المظهر والإحساس").assertIsDisplayed()

        compose.onNodeWithText("فاتح").performClick()
        assertEquals(AppThemeMode.LIGHT, selectedTheme)

        compose.onNodeWithText("بسيط").performClick()
        assertEquals(GlassStyle.SIMPLE_OPAQUE, selectedStyle)

        compose.onNodeWithContentDescription("تقليل الشفافية").performClick()
        assertTrue(reduced)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Google Gemini API"))
        compose.onNodeWithText("Google Gemini API").performClick()
        assertEquals("Gemini", openedProvider)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("النسخ الاحتياطي والاستعادة"))
        compose.onNodeWithText("النسخ الاحتياطي والاستعادة").performClick()
        assertEquals(1, backupClicks)
    }
}
