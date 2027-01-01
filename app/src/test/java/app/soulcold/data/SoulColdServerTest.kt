package app.soulcold.data

import app.soulcold.diagnostics.crash.isSoulColdServer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoulColdServerTest {
    @Test
    fun soulcoldAwayFromHomeIsKnownByItsExtensions() {
        assertTrue(isSoulColdServer(probed = false, serverType = "navidrome", extensions = setOf("octoAcquisitions:1")))
        assertTrue(isSoulColdServer(probed = false, serverType = "navidrome", extensions = setOf("octoLyrics:1")))
    }

    @Test
    fun soulcoldAtHomeIsKnownByItsStatusPage() {
        assertTrue(isSoulColdServer(probed = true, serverType = "navidrome", extensions = emptySet()))
    }

    @Test
    fun aServerCallingItselfSoulColdIsSoulCold() {
        assertTrue(isSoulColdServer(probed = false, serverType = "SoulCold", extensions = emptySet()))
    }

    @Test
    fun theTypeIsComparedIgnoringCaseAndTheExtensionByItsPrefix() {
        assertTrue(isSoulColdServer(probed = false, serverType = "SOULCOLD", extensions = emptySet()))
        assertTrue(isSoulColdServer(probed = false, serverType = null, extensions = setOf("soulcold:1")))
        assertFalse(isSoulColdServer(probed = false, serverType = "snowflake", extensions = emptySet()))
        assertFalse(isSoulColdServer(probed = false, serverType = null, extensions = setOf("notsoulcold:1")))
    }

    @Test
    fun plainNavidromeIsNotSoulCold() {
        val navidrome = setOf("songLyrics:1", "transcodeOffset:1", "formPost:1", "apiKeyAuthentication:1")
        assertFalse(isSoulColdServer(probed = false, serverType = "navidrome", extensions = navidrome))
        assertFalse(isSoulColdServer(probed = false, serverType = null, extensions = emptySet()))
    }
}
