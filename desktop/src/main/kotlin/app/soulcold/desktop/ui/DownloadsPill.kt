package app.soulcold.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.soulcold.design.DesktopType
import app.soulcold.design.FloatingGlaze
import app.soulcold.design.IconSize
import app.soulcold.design.IslandFilm
import app.soulcold.design.IslandFrost
import app.soulcold.design.IslandSaturation
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdDuration
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.ProgressRing
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.motionScale
import app.soulcold.design.soulcoldTween
import app.soulcold.desktop.AppState
import app.soulcold.desktop.SidePanel
import app.soulcold.ui.downloads.pillLead
import app.soulcold.ui.downloads.pillSpoken
import app.soulcold.ui.downloads.onTheWayCount
import app.soulcold.ui.downloads.stepWords
import dev.chrisbanes.haze.HazeState

// The pill's height: a little under the player's controls.
val DownloadsPillHeight = 34.dp

// The widest the pill grows; a long song name is cut before that.
val DownloadsPillMax = 300.dp

// The room beside the player the pill needs to sit level with it: its
// widest, and a gap either side.
val DownloadsPillRoom = DownloadsPillMax + Space.Page

// While songs are on their way into the library, a small glazed pill at the
// foot of the page, level with the player: the ring of the song furthest
// along, the step it is on ("Downloading 42%", "Checking"), its name, and
// how many more. A click opens the Downloads panel; nothing opens by
// itself, and the pill steps aside while that panel is open or nothing is
// on its way.
// Whether the pill shows, with `running` songs on their way: not while the
// Downloads panel is drawn.
internal fun pillShows(app: AppState, running: Int): Boolean = running > 0 && app.shownPanel != SidePanel.Downloads

@Composable
fun DownloadsPill(app: AppState, backdrop: HazeState?, modifier: Modifier = Modifier) {
    val drawer = app.downloads?.takeIf { it.supported == true } ?: return
    val rows by drawer.rows.collectAsState()
    // A download waiting for the person is not on its way.
    val running = onTheWayCount(rows)
    if (!pillShows(app, running)) return
    val lead = pillLead(rows) ?: return
    val more = running - 1
    val motion = motionScale()
    SoulColdTooltip("Show downloads", modifier) {
        FloatingGlaze(
            backdrop,
            Modifier
                .height(DownloadsPillHeight)
                .widthIn(max = DownloadsPillMax)
                .clip(CircleShape)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(role = Role.Button) {
                    drawer.showList()
                    app.showSidePanel(SidePanel.Downloads)
                }
                .semantics(mergeDescendants = true) { contentDescription = "${pillSpoken(rows)}. Show downloads" }
                .animateContentSize(soulcoldTween(motion, SoulColdDuration.Card)),
            shape = CircleShape,
            film = IslandFilm,
            frost = IslandFrost,
            saturation = IslandSaturation,
            halo = true,
            seesAll = true,
        ) {
            Row(
                Modifier.align(Alignment.Center).graphicsLayer().padding(start = Space.M, end = if (more > 0) Space.S else Space.L),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.S),
            ) {
                ProgressRing(lead.fraction, size = IconSize.Table)
                // The step changes in place, a quick fade, never a jump.
                AnimatedContent(
                    stepWords(lead),
                    transitionSpec = { fadeIn(soulcoldTween(motion, SoulColdDuration.Swap)) togetherWith fadeOut(soulcoldTween(motion, SoulColdDuration.Swap)) },
                    label = "step",
                ) { words -> Txt(words, DesktopType.meta, SoulColdColors.TextPrimary) }
                Txt(lead.title, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.weight(1f, fill = false))
                if (more > 0) {
                    Txt("+$more", DesktopType.meta, SoulColdColors.Highlight, Modifier.clip(CircleShape).background(MoreChip).padding(horizontal = Space.S, vertical = Space.Xxs))
                }
            }
        }
    }
}

private val MoreChip: Color @Composable @ReadOnlyComposable get() = SoulColdColors.TextPrimary.copy(alpha = 0.12f)
