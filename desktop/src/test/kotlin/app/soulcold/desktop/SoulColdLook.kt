package app.soulcold.desktop

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import app.soulcold.design.SoulColdDefaultPalette
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.design.surfacesOf
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.ResolvedPalette
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.resolvePalette
import javax.swing.SwingUtilities

// SoulCold's own colors as plain values, for a check made outside composition,
// where the design tokens (read from the theme being drawn) cannot be read.
object SoulColdLook {
    private val surfaces = surfacesOf(SoulColdDefaultPalette)
    private val accents = SoulColdDefaultPalette.accents

    val page = surfaces.page
    val card = surfaces.card
    val text = surfaces.text
    val secondary = surfaces.secondary
    val muted = surfaces.muted
    val accent = Color(accents.accent)
    val accentSelected = Color(accents.selected)
    val onAccent = Color(accents.onAccent)
}

// What `read` gives when composed in `palette`: for a check of the tokens as
// a theme draws them.
fun <T> readIn(palette: ResolvedPalette, read: @Composable () -> T): T {
    var out: Any? = null
    var done = false
    SwingUtilities.invokeAndWait {
        val scene = ImageComposeScene(8, 8, Density(1f)) { ProvideSoulColdTheme(palette) { out = read(); done = true } }
        try {
            scene.render(System.nanoTime())
        } finally {
            scene.close()
        }
    }
    check(done) { "the tokens were not read" }
    @Suppress("UNCHECKED_CAST")
    return out as T
}

fun <T> readIn(theme: ThemeChoice, accent: AccentChoice = AccentChoice.SoulCold, read: @Composable () -> T): T =
    readIn(resolvePalette(theme, accent, null, false), read)
