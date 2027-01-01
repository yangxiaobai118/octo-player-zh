package app.soulcold.desktop.pages

import app.soulcold.desktop.ui.MarkedTitle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.library.lengthText
import app.soulcold.desktop.search.SearchTops
import app.soulcold.desktop.system.shownAlbum
import app.soulcold.desktop.ui.DOUBLE_CLICK_MS
import app.soulcold.desktop.ui.LibraryMark
import app.soulcold.desktop.ui.LocalPointer
import app.soulcold.desktop.ui.SectionTitle
import app.soulcold.desktop.ui.SongMenu
import app.soulcold.desktop.ui.isOutside
import app.soulcold.desktop.ui.onRightClick
import app.soulcold.desktop.ui.rememberLibraryCopies
import app.soulcold.discovery.SEARCH_TOP_SHOWN
import app.soulcold.discovery.TOP_CHART_SHOWN
import app.soulcold.discovery.listedLengthMs
import app.soulcold.discovery.playsText
import app.soulcold.discovery.rankedBy
import app.soulcold.subsonic.Song
import app.soulcold.subsonic.TopSong
import app.soulcold.subsonic.TopSongs

// The searched artist's most played songs, ranked, under the artists: the
// first few until "Show all". Songs in the library play from it and have
// its check, a copy found online of one it holds included; the others play
// from the server and have the "+" that adds them. Only from an SoulCold
// server that ranks them.
internal fun LazyListScope.artistTopSongs(app: AppState, tops: SearchTops) {
    val list = tops.artist ?: return
    rankedSongs(
        app,
        key = "top",
        title = "Top songs",
        detail = listOfNotNull(list.artist, rankedBy(list.source)).joinToString(" · "),
        list = list,
        shown = SEARCH_TOP_SHOWN,
        open = tops.artistOpen,
        onOpen = { tops.artistOpen = it },
        withArtist = false,
    )
}

// The chart of the moment, for a search with nothing typed yet. Asked for
// once it shows.
internal fun LazyListScope.topChart(app: AppState, tops: SearchTops) {
    item(key = "chart-ask") { LaunchedEffect(tops) { tops.loadChart() } }
    val list = tops.chart ?: return
    rankedSongs(
        app,
        key = "chart",
        title = "Popular right now",
        detail = rankedBy(list.source).orEmpty(),
        list = list,
        shown = TOP_CHART_SHOWN,
        open = tops.chartOpen,
        onOpen = { tops.chartOpen = it },
        withArtist = true,
    )
}

private fun LazyListScope.rankedSongs(
    app: AppState,
    key: String,
    title: String,
    detail: String,
    list: TopSongs,
    shown: Int,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    withArtist: Boolean,
) {
    val entries = list.entry.filter { it.song != null }
    if (entries.isEmpty()) return
    val songs = entries.map { it.song!! }
    item(key = "$key-title") {
        Column {
            SectionTitle(
                title,
                action = when {
                    entries.size <= shown -> null
                    open -> "Show fewer"
                    else -> "Show all ${entries.size}"
                },
            ) { onOpen(!open) }
            if (detail.isNotEmpty()) Txt(detail, SoulColdType.caption, SoulColdColors.TextMuted, Modifier.padding(bottom = 8.dp))
        }
    }
    itemsIndexed(if (open) entries else entries.take(shown), key = { i, e -> "$key:$i:${e.song!!.id}" }) { index, entry ->
        RankedSong(app, songs, index, entry, withArtist)
    }
}

// One ranked song: its place, cover, title, album and Last.fm plays, length,
// and whether it is in the library. A click plays the list from it, as the
// songs found online do; a right click opens its menu.
@Composable
internal fun RankedSong(app: AppState, ranked: List<Song>, index: Int, entry: TopSong, withArtist: Boolean) {
    val songs = rememberLibraryCopies(app, ranked)
    val song = songs.getOrNull(index) ?: return
    val outside = isOutside(app, song)
    val pointer = LocalPointer.current
    val clicks = remember { longArrayOf(0L) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .hoverLift(RoundedCornerShape(8.dp))
            .onRightClick { app.popups.showAt(pointer.point) { close -> SongMenu(app, listOf(song), close, outside = outside) } }
            .clickable(role = Role.Button) {
                val now = System.currentTimeMillis()
                if (now - clicks[0] >= DOUBLE_CLICK_MS) app.play(songs, index)
                clicks[0] = now
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Txt("${entry.rank.takeIf { it > 0 } ?: (index + 1)}", SoulColdType.caption, SoulColdColors.TextMuted, Modifier.width(24.dp), align = TextAlign.End)
        Cover(song.coverArt, Modifier.size(38.dp), shape = RoundedCornerShape(6.dp), online = outside, placeholder = SoulColdIcons.Songs, side = 38.dp)
        Column(Modifier.weight(1f)) {
            MarkedTitle(song, SoulColdType.bodySmall) { Txt(song.title, SoulColdType.bodySmall, modifier = it) }
            val about = listOfNotNull(
                (song.displayArtist ?: song.artist).takeIf { withArtist && !it.isNullOrBlank() },
                shownAlbum(song).ifBlank { null },
                entry.plays?.let(::playsText),
            )
            if (about.isNotEmpty()) Txt(about.joinToString(" · "), SoulColdType.caption, SoulColdColors.TextMuted)
        }
        Txt(lengthText(app.realSeconds(song) ?: (listedLengthMs(song) / 1000).toInt()), SoulColdType.caption, SoulColdColors.TextMuted, Modifier.width(52.dp))
        LibraryMark(app, song, outside)
    }
}
