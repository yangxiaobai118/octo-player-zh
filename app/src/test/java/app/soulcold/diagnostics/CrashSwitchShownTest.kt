package app.soulcold.diagnostics

import app.soulcold.connection.StoredConnection
import app.soulcold.connection.encodeConnection
import app.soulcold.data.KeptServers
import app.soulcold.subsonic.AuthMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashSwitchShownTest {
    @Test
    fun anSoulColdServerSignedInShowsTheSwitch() {
        assertTrue(crashSwitchShown(kept(soulcoldServer())))
    }

    @Test
    fun soulcoldAwayFromHomeKnownByItsExtensionsShowsTheSwitch() {
        val away = soulcoldServer(soulcold = false).copy(serverType = "navidrome", extensions = setOf("octoLyrics:1"))
        assertTrue(crashSwitchShown(kept(away)))
    }

    @Test
    fun plainNavidromeASignedOutServerAnApiKeyAndNoServerShowNoSwitch() {
        assertFalse(crashSwitchShown(kept(soulcoldServer(soulcold = false))))
        assertFalse(crashSwitchShown(kept(soulcoldServer(signedIn = false))))
        assertFalse(crashSwitchShown(kept(soulcoldServer(signedIn = true).copy(signedOut = true))))
        assertFalse(crashSwitchShown(kept(soulcoldServer().copy(connection = encodeConnection(StoredConnection(authMode = AuthMode.ApiKey))))))
        assertFalse(crashSwitchShown(KeptServers()))
    }

    @Test
    fun theServerInUseDecidesNotTheOthersKept() {
        val soulcold = soulcoldServer(id = "a")
        val navidrome = soulcoldServer(id = "b", soulcold = false)
        assertTrue(crashSwitchShown(kept(soulcold, navidrome, active = "a")))
        assertFalse(crashSwitchShown(kept(soulcold, navidrome, active = "b")))
    }

    @Test
    fun theFactsAreTheStoredListAloneAndNoServerIsNoFacts() {
        assertNull(serverFactsOf(null))
        val facts = checkNotNull(serverFactsOf(soulcoldServer(label = "Home")))
        assertEquals("Home", facts.label)
        assertTrue(facts.signedIn)
        assertFalse(facts.apiKey)
        assertTrue(facts.soulcold)
    }
}
