package app.soulcold.desktop.pages

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.soulcold.desktop.a11y.A11yScene
import app.soulcold.desktop.nav.SettingsKey
import app.soulcold.desktop.settings.AppSettings
import app.soulcold.desktop.settings.themes
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.pickTheme
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// The Kept on this computer card with each Download format picked, at a
// smaller Download quality and at Original, in a dark and a light theme, and
// at a width where its choices fold into a button, kept as pictures for
// looking at. Only when asked: SOULCOLD_SHOTS=1 ./gradlew :desktop:test --tests
// '*DownloadFormatShotsTest*'; saved to SOULCOLD_SHOTS_DIR, else build/shots.
class DownloadFormatShotsTest {
    @get:Rule val folder = TemporaryFolder()

    private fun look(theme: ThemeChoice, quality: String, format: String): (AppSettings) -> AppSettings = { settings ->
        val themes = pickTheme(settings.appearance.themes, theme)
        settings.copy(
            appearance = settings.appearance.copy(
                ambientGlow = false,
                accent = AccentChoice.SoulCold,
                theme = themes.theme,
                themeLight = themes.light,
                themeDark = themes.dark,
                themeMatch = themes.match,
            ),
            offline = settings.offline.copy(downloadQuality = quality, downloadFormat = format),
        )
    }

    private fun keep(image: Image, name: String) {
        val dir = File(System.getenv("SOULCOLD_SHOTS_DIR") ?: "build/shots").apply { mkdirs() }
        File(dir, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    // With `menu`, the format's menu is opened too and kept as "<name>-menu".
    private fun shot(name: String, theme: ThemeChoice, quality: String, format: String, width: Int = 1440, menu: Boolean = false) {
        A11yScene(folder.newFolder(), width = width, height = 1_100, look = look(theme, quality, format)).use { s ->
            s.onUi { s.app.openSettings(SettingsKey.Offline) }
            keep(s.settle(1_500), name)
            if (menu) {
                val label = app.soulcold.playback.DownloadFormat.named(format).label
                val button = s.nodes(merged = true).first { node ->
                    node.config.getOrNull(SemanticsActions.OnClick) != null &&
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == label }
                }
                s.onUi { button.config[SemanticsActions.OnClick].action?.invoke() }
                keep(s.settle(1_200), "$name-menu")
            }
        }
    }

    @Test(timeout = 600_000)
    fun theDownloadFormatRowAsPictures() {
        assumeTrue(System.getenv("SOULCOLD_SHOTS") == "1")
        for (format in listOf("Opus", "Aac", "Mp3")) {
            shot("download-format-dark-standard-${format.lowercase()}", ThemeChoice.SoulCold, "Standard", format, menu = format == "Opus")
        }
        shot("download-format-dark-original-opus", ThemeChoice.SoulCold, "Original", "Opus")
        shot("download-format-light-standard-opus", ThemeChoice.Daylight, "Standard", "Opus", menu = true)
        shot("download-format-light-standard-aac", ThemeChoice.Daylight, "Standard", "Aac")
        shot("download-format-dark-narrow-opus", ThemeChoice.SoulCold, "Standard", "Opus", width = 900)
        shot("download-format-dark-narrow-mp3", ThemeChoice.SoulCold, "Standard", "Mp3", width = 900)
    }
}
