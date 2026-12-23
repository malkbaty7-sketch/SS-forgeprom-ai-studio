package com.forgeprom.studio.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLinksTest {

    @Test
    fun noOrphanRoutes() {
        assertEquals(emptyList<String>(), ScreenLinks.orphanRoutes())
    }

    @Test
    fun everyDetailRouteHasVisibleReturn() {
        assertEquals(emptyList<String>(), ScreenLinks.routesWithoutReturn())
    }

    @Test
    fun dashboardShortcutsReachEveryStudioSection() {
        val targets = ScreenLinks.linksFrom(Destinations.DASHBOARD).map { it.toRoute }.toSet()
        ScreenLinks.dashboardSections.forEach { section ->
            assertTrue("الرئيسية لا تصل إلى $section", section in targets)
        }
    }

    @Test
    fun linksOnlyTargetKnownRoutesAndNeverSelf() {
        ScreenLinks.links.forEach { link ->
            assertTrue(link.fromRoute in ScreenLinks.allRoutes)
            assertTrue(link.toRoute in ScreenLinks.allRoutes)
            assertTrue(link.fromRoute != link.toRoute)
            assertTrue(link.labelAr.isNotBlank())
        }
    }

    @Test
    fun providersOnlyReachableFromModels() {
        // قرار v1.8: وجهة محركات واحدة، لا مدخل مستقل للمزوّدين.
        assertEquals(listOf(Destinations.MODELS), ScreenLinks.inboundRoutes(Destinations.PROVIDERS))
    }

    @Test
    fun resultLinksToEditorProjectsCreateAndTemplates() {
        val targets = ScreenLinks.linksFrom(Destinations.RESULT).map { it.toRoute }.toSet()
        assertTrue(Destinations.EDITOR in targets)
        assertTrue(Destinations.PROJECTS in targets)
        assertTrue(Destinations.CREATE in targets)
        assertTrue(Destinations.TEMPLATES in targets)
    }

    @Test
    fun projectDetailLinksToConversationsCinematicAndBackup() {
        val targets = ScreenLinks.linksFrom(Destinations.PROJECT_DETAIL).map { it.toRoute }.toSet()
        assertTrue(Destinations.PROJECT_CONVERSATIONS in targets)
        assertTrue(Destinations.CINEMATIC in targets)
        assertTrue(Destinations.BACKUP in targets)
        assertTrue(Destinations.EDITOR in targets)
    }
}
