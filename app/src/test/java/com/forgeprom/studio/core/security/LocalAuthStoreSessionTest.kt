package com.forgeprom.studio.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LocalAuthStoreSessionTest {

    @Test
    fun persistsSignedInSessionAcrossCreateSignOutAndReAuthenticate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_local_auth_session", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()

        val store = LocalAuthStore(prefs)
        assertFalse(store.hasAccount())
        assertFalse(store.isSignedIn())

        val created = store.createAccount("user@example.com", "secret123".toCharArray())
        assertTrue(created.isSuccess)
        assertTrue(store.hasAccount())
        assertTrue(store.isSignedIn())
        assertEquals("user@example.com", store.savedEmail())

        // Simulate app restart with a fresh LocalAuthStore instance over the same prefs
        val restartedStore = LocalAuthStore(prefs)
        assertTrue(restartedStore.isSignedIn())

        // Sign out clears session but keeps account
        restartedStore.signOut()
        assertFalse(restartedStore.isSignedIn())
        assertTrue(restartedStore.hasAccount())

        // Wrong password does not sign in
        val badAuth = restartedStore.authenticate("user@example.com", "wrongpass".toCharArray())
        assertEquals(false, badAuth.getOrNull())
        assertFalse(restartedStore.isSignedIn())

        // Correct password restores persistent session
        val goodAuth = restartedStore.authenticate("user@example.com", "secret123".toCharArray())
        assertEquals(true, goodAuth.getOrNull())
        assertTrue(restartedStore.isSignedIn())
    }
}
