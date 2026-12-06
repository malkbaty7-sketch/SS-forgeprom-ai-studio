package com.forgeprom.studio.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.settings.ThemeMode
import com.forgeprom.studio.ui.screens.formatTokenBudget
import com.forgeprom.studio.ui.screens.projectKindMeta
import com.forgeprom.studio.ui.theme.LiquidGlassTheme
import com.forgeprom.studio.ui.theme.LiquidGlassThemeState
import com.forgeprom.studio.ui.theme.LiquidMeshBackground
import com.forgeprom.studio.ui.theme.resolveIsDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
