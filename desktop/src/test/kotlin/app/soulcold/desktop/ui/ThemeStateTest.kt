package app.soulcold.desktop.ui

import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.SoulColdAccentArgb
import app.soulcold.theme.ThemeChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ThemeStateTest {
    @get:Rule val folder = TemporaryFolder()

    private fun store() = SettingsStore(File(folder.root, "soulcold/${SettingsStore.FILE_NAME}"))

    private fun <T> waiting(block: suspend () -> T): T = runBlocking { withTimeout(10_000) { block() } }

    // A pick draws at once; with Match on the computer's mode picks the Day
    // or Night theme, and a flip of the mode is one switch.
    @Test
    fun thePaletteFollowsThePickAndTheDevice() {
        val settings = store()
        val dark = MutableStateFlow(true)
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val theme = ThemeState(settings.state, dark, flowOf(null), scope)
        assertEquals(ThemeChoice.SoulCold, theme.palette.value.theme)
        settings.pickTheme(ThemeChoice.Paper)
        assertEquals(ThemeChoice.Paper, waiting { theme.palette.first { it.theme == ThemeChoice.Paper } }.theme)
        settings.setThemeMatch(true, dark.value)
        assertEquals(ThemeChoice.SoulCold, waiting { theme.palette.first { it.theme == ThemeChoice.SoulCold } }.theme)
        dark.value = false
        assertEquals(ThemeChoice.Paper, waiting { theme.palette.first { it.theme == ThemeChoice.Paper } }.theme)
        assertTrue(theme.palette.value.light)
        dark.value = true
        assertFalse(waiting { theme.palette.first { !it.light } }.light)
        scope.cancel()
    }

    // The playing cover's color moves the accent only while the accent
    // follows the art.
    @Test
    fun theCoverColorMovesOnlyTheArtAccent() {
        val settings = store()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val theme = ThemeState(settings.state, MutableStateFlow(true), flowOf(0xFF3366CC.toInt()), scope)
        assertEquals(SoulColdAccentArgb, theme.palette.value.accents.accent)
        settings.update { it.copy(appearance = it.appearance.copy(accent = AccentChoice.FromArt)) }
        val followed = waiting { theme.palette.first { it.accents.accent != SoulColdAccentArgb } }
        assertNotEquals(SoulColdAccentArgb, followed.accents.accent)
        scope.cancel()
    }

    @Test
    fun theFrameIsDarkOverArtAndOnDarkThemes() {
        val light = paletteFor(store().current.copy(appearance = store().current.appearance.copy(theme = ThemeChoice.Daylight)), true)
        assertFalse(chromeDark(light, fullPlayer = false))
        assertTrue(chromeDark(light, fullPlayer = true))
        assertTrue(chromeDark(paletteFor(store().current, true), fullPlayer = false))
    }
}
