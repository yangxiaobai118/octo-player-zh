package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Space
import app.soulcold.desktop.AppState
import app.soulcold.desktop.history.HistoryRows
import app.soulcold.desktop.history.historyRows
import app.soulcold.desktop.history.recentPlays
import app.soulcold.desktop.library.SongColumn
import app.soulcold.desktop.library.filteredCount
import app.soulcold.desktop.library.rememberFiltered
import app.soulcold.desktop.listening.MAX_LOGGED_PLAYS
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.ui.PageLoadingLine
import app.soulcold.desktop.ui.FilterBar
import app.soulcold.desktop.ui.NoMatches
import app.soulcold.desktop.ui.PageHeader
import app.soulcold.desktop.ui.SongTable
import app.soulcold.desktop.ui.rememberListState
import app.soulcold.desktop.ui.rememberShownFields
import app.soulcold.query.LibraryQuery
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

// Recently played, day by day: every play on this computer, and the last
// play of songs played elsewhere, newest first, each with its time. Read
// again when the playing song changes, since that is when a play counts.
@Composable
fun HistoryPage(app: AppState, visit: Visit) {
    val list = rememberListState(app.navigator, visit)
    val query = app.navigator.filterOf(visit)
    val filter: (LibraryQuery) -> Unit = { app.navigator.keepFilter(visit, it) }
    val fields = rememberShownFields(app)
    WithLibrary(app) { index ->
        val playing by remember(app.player) { app.player.state.map { it.current?.song?.id }.distinctUntilChanged() }
            .collectAsState(app.player.state.value.current?.song?.id)
        val rows by produceState<HistoryRows?>(null, index, playing) {
            value = withContext(Dispatchers.IO) {
                val log = app.plays.log()?.read().orEmpty()
                val plays = recentPlays(log, index.songs, logCut = log.size >= MAX_LOGGED_PLAYS)
                historyRows(plays, System.currentTimeMillis(), ZoneId.systemDefault())
            }
        }
        val shown = rows ?: return@WithLibrary PageLoadingLine()
        val filtered = rememberFiltered(shown.songs, query, fields) ?: return@WithLibrary PageLoadingLine()
        val headings = remember(shown, filtered) { shown.headingsShown(filtered.songs.size, filtered::placeOf) }
        SongTable(
            app,
            filtered.songs,
            listOf(SongColumn.Number, SongColumn.Title, SongColumn.Artist, SongColumn.Album, SongColumn.Plays, SongColumn.Length),
            list,
            id = "history",
            number = { at, _ -> shown.times.getOrElse(filtered.placeOf(at)) { "" } },
            groupTitle = { at -> headings[at] },
            empty = {
                if (query.filters && shown.songs.isNotEmpty()) NoMatches { filter(query.cleared()) } else Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
                    NothingHere("Nothing played yet", "Play something and it shows here.")
                    GlazeCapsule(SoulColdIcons.Shuffle, "Shuffle your library", { app.play(index.songs, shuffle = true) }, enabled = index.songs.isNotEmpty())
                }
            },
        ) {
            item(key = "title") {
                PageHeader(
                    "Recently played",
                    detail = if (query.filters) filteredCount(filtered.songs.size, shown.songs.size, true) else "Plays on this computer, and the last play of songs played elsewhere.",
                    filters = if (shown.songs.isEmpty()) null else ({ FilterBar(app, query, filter, shown.songs, oneLine = true) }),
                    actions = if (shown.songs.isEmpty()) null else ({
                        PlayAndShuffle({ app.play(filtered.songs) }, { app.play(filtered.songs, shuffle = true) }, enabled = filtered.songs.isNotEmpty())
                    }),
                )
            }
        }
    }
}
