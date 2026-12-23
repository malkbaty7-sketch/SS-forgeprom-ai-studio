package com.forgeprom.studio.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioComponentsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun relatedLinksRenderLabelsAndInvokeClick() {
        var clicked = ""
        compose.setContent {
            MaterialTheme {
                RelatedLinksSection(
                    links = listOf(
                        QuickLink(Icons.Outlined.Folder, "المشاريع") { clicked = "projects" },
                        QuickLink(Icons.Outlined.Movie, "السينمائي") { clicked = "cinematic" }
                    )
                )
            }
        }
        compose.onNodeWithText("روابط ذات صلة").assertIsDisplayed()
        compose.onNodeWithText("المشاريع").assertIsDisplayed().performClick()
        assertEquals("projects", clicked)
    }

    @Test
    fun loadingStateShowsArabicMessage() {
        compose.setContent {
            MaterialTheme { LoadingState() }
        }
        compose.onNodeWithText("جارٍ التحميل…").assertIsDisplayed()
    }

    @Test
    fun emptyRelatedLinksRenderNothing() {
        compose.setContent {
            MaterialTheme { RelatedLinksSection(links = emptyList()) }
        }
        compose.onNodeWithText("روابط ذات صلة").assertDoesNotExist()
    }
}
