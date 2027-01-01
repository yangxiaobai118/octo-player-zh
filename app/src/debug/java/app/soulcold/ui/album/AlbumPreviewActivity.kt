package app.soulcold.ui.album

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.soulcold.design.GlowIcon
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.resolvePalette
import app.soulcold.ui.common.LocalHaze
import app.soulcold.ui.common.LocalPressSpot
import app.soulcold.ui.common.MoreItem
import app.soulcold.ui.common.PressSpot
import app.soulcold.ui.common.QuietIconAction
import app.soulcold.ui.common.QuietIconAlpha
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

// Debug builds only: an album page's top with sample data, for looking at
// on a phone without signing in. "state" picks library (heart and More),
// liked (the heart on), online (the add), list (neither) or long (a long
// title); "theme" one of
// ThemeChoice by name; "cover" a picture file inside the app's files folder:
//   adb shell am start -n app.soulcold.debug/app.soulcold.ui.album.AlbumPreviewActivity --es state library --es theme SoulCold --es cover cover.jpg
class AlbumPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val state = intent.getStringExtra("state") ?: "library"
        val theme = ThemeChoice.entries.firstOrNull { it.name.equals(intent.getStringExtra("theme"), ignoreCase = true) } ?: ThemeChoice.entries.first()
        val cover = intent.getStringExtra("cover")?.let { "device:preview|file://${filesDir.absolutePath}/$it" }
        setContent {
            val haze = remember { HazeState() }
            CompositionLocalProvider(LocalHaze provides haze, LocalPressSpot provides remember { PressSpot() }) {
                ProvideSoulColdTheme(resolvePalette(theme, AccentChoice.SoulCold, null, false)) {
                    Box(Modifier.fillMaxSize().background(SoulColdColors.Background).hazeSource(haze)) {
                        Column(Modifier.statusBarsPadding().padding(top = 56.dp).verticalScroll(rememberScrollState())) {
                            Preview(state, cover)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Preview(state: String, cover: String?) {
    val more = listOf(MoreItem("Share", SoulColdIcons.Share) {}, MoreItem("Add the 3 missing songs", SoulColdIcons.AddToLibrary) {})
    val heart: @Composable () -> Unit = { PreviewHeart(state == "liked") }
    val add: @Composable () -> Unit = { QuietIconAction(SoulColdIcons.AddToLibrary, "Add to your library", {}, iconSize = 24.dp) }
    when (state) {
        "online" -> AlbumHeader(cover, "Hurry Up Tomorrow", "The Weeknd", listOf("2025", "22 songs", "1 hr 24 min", "4 of 22 in your library"), {}, {}, {}, keep = add)
        "list" -> AlbumHeader(cover, "Discovery Radio", "SoulCold", listOf("50 songs", "3 hr 2 min"), null, {}, {})
        "long" -> AlbumHeader(cover, "Man On The Moon III: The Chosen (Deluxe Edition)", "Kid Cudi", listOf("2020", "18 songs", "58 min", "Hip-Hop", "Rated 4.3"), {}, {}, {}, keep = heart, more = more, moreSlot = true)
        else -> AlbumHeader(cover, "Starboy (Deluxe)", "The Weeknd", listOf("2023", "21 songs", "1 hr 20 min", "18 of 21 in your library"), {}, {}, {}, keep = heart, more = more, moreSlot = true)
    }
}

// The album page's heart as FavouriteHeart draws it, with no store behind it.
@Composable
private fun PreviewHeart(on: Boolean) {
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        GlowIcon(
            painterResource(if (on) SoulColdIcons.Liked else SoulColdIcons.Like),
            tint = if (on) SoulColdColors.Highlight else SoulColdColors.TextPrimary.copy(alpha = QuietIconAlpha),
            lit = on,
            modifier = Modifier.size(24.dp),
        )
    }
}
