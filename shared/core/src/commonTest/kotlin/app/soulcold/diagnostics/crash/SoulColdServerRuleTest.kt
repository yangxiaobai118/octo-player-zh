package app.soulcold.diagnostics.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoulColdServerRuleTest {
    @Test
    fun aServerIsSoulColdWhenProbedNamedSoOrListingAnSoulColdExtension() {
        assertTrue(isSoulColdServer(true, null, emptySet()))
        assertTrue(isSoulColdServer(false, "SOULCOLD", emptySet()))
        assertTrue(isSoulColdServer(false, "navidrome", setOf("songInfo", "soulcoldRadio")))
        assertFalse(isSoulColdServer(false, "navidrome", setOf("songInfo")))
        assertFalse(isSoulColdServer(false, null, emptySet()))
    }

    @Test
    fun aReportIsKeptUnlessTheSwitchIsOnAndTheServerIsSignedInSoulColdAndNotAnApiKey() {
        val good = ServerFacts("Home", signedIn = true, apiKey = false, soulcold = true)
        assertFalse(CrashRules.kept(good, true))
        assertTrue(CrashRules.kept(good, false))
        assertTrue(CrashRules.kept(null, true))
        assertTrue(CrashRules.kept(good.copy(signedIn = false), true))
        assertTrue(CrashRules.kept(good.copy(apiKey = true), true))
        assertTrue(CrashRules.kept(good.copy(soulcold = false), true))
        assertEquals(CrashState.Waiting, CrashRules.stateAtCollection(good, true))
        assertEquals(CrashState.Kept, CrashRules.stateAtCollection(good, false))
    }
}
