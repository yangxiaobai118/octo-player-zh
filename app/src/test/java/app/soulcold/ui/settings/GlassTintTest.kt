package app.soulcold.ui.settings

import app.soulcold.backup.Backup
import app.soulcold.backup.BackupRead
import app.soulcold.backup.PlayerBackup
import app.soulcold.backup.decodeBackup
import app.soulcold.backup.encodeBackup
import app.soulcold.player.PlayerPrefs
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.FixedAccents
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.resolvePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class GlassTintTest {
    @Test
    fun theGlassKeepsTheThemesOwnAccentUntilItIsAskedToTakeTheAccent() {
        for (theme in ThemeChoice.entries) {
            val own = resolvePalette(theme, AccentChoice.SoulCold, null, false).accents.accent
            for (choice in FixedAccents.filter { it != AccentChoice.SoulCold }) {
                val off = resolvePalette(theme, choice, null, false)
                val on = resolvePalette(theme, choice, null, true)
                assertNotEquals("${theme.label} ${choice.label} accent", own, off.accents.accent)
                assertEquals("${theme.label} ${choice.label} glass off", own, off.accents.glassAccent)
                assertEquals("${theme.label} ${choice.label} glass on", on.accents.accent, on.accents.glassAccent)
            }
        }
    }

    @Test
    fun theGlassIsLeftAloneByDefaultAndTheChoiceIsBackedUp() {
        assertFalse(PlayerPrefs().glassTint)
        val read = decodeBackup(encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(glassTint = true))))) as BackupRead.Read
        assertEquals(true, read.backup.player?.prefs?.glassTint)
    }
}
