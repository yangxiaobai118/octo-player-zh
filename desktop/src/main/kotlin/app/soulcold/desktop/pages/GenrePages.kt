package app.soulcold.desktop.pages

import app.soulcold.design.LocalReduceMotion
import app.soulcold.design.scrollbar
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.soulcold.design.Corner
import app.soulcold.design.DesktopType
import app.soulcold.design.SoulColdColors
import app.soulcold.design.PageSize
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.library.GenreContents
import app.soulcold.desktop.library.GenreCount
import app.soulcold.desktop.library.SongColumn
import app.soulcold.desktop.library.genreContents
import app.soulcold.desktop.library.genreCovers
import app.soulcold.desktop.library.mosaicCovers
import app.soulcold.desktop.library.filteredCount
import app.soulcold.desktop.library.rememberFiltered
import app.soulcold.desktop.library.rememberSorted
import app.soulcold.desktop.library.totalLengthText
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.ui.PageLoadingLine
import app.soulcold.desktop.ui.ReadAgainLine
import app.soulcold.desktop.ui.readingAgain
import app.soulcold.desktop.ui.FilterBar
import app.soulcold.desktop.ui.LocalBottomRoom
import app.soulcold.desktop.ui.NoMatches
import app.soulcold.desktop.ui.PageTitle
import app.soulcold.desktop.ui.SongTable
import app.soulcold.desktop.ui.pagePadding
import app.soulcold.desktop.ui.rememberGridState
import app.soulcold.desktop.ui.rememberListState
import app.soulcold.desktop.ui.rememberShownFields
import app.soulcold.desktop.ui.saveAsLiveList
import app.soulcold.query.FilterPresets
import app.soulcold.query.LibraryQuery
import app.soulcold.query.SongFields
import app.soulcold.sort.SortList
import app.soulcold.subsonic.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Every genre as a dense list: a small mosaic of its albums' covers, its
// name, and how many songs and albums it has. The covers are worked out
// away from the window's thread and fill in when ready.
@Composable
fun GenresPage(app: AppState, visit: Visit) {
    val grid = rememberGridState(app.navigator, visit)
    WithLibrary(app) { index ->
        val genres = index.genres
        val covers by produceState(emptyMap<String, List<String>>(), index) {
            value = withContext(Dispatchers.Default) { genreCovers(index) }
        }
        // Four covers a genre across a whole screen of them at once held the
        // window for a third of a second, so they fill in from the top, a
        // few genres a frame.
        var filled by remember(covers) { mutableIntStateOf(0) }
        LaunchedEffect(covers) {
            if (covers.isEmpty()) return@LaunchedEffect
            while (filled < genres.size) {
                withFrameNanos { }
                filled += GENRES_A_FRAME
            }
        }
        LazyVerticalGrid(
            GridCells.Adaptive(PageSize.GenreLine),
            Modifier.scrollbar(grid, LocalBottomRoom.current),
            state = grid,
            contentPadding = pagePadding(LocalBottomRoom.current),
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            header { PageTitle("Genres", detail = countText(genres.size, "genre")) }
            if (genres.isEmpty()) {
                header {
                    NextStep(
                        "No genres",
                        "The songs on your server have no genre tags. Tag them, rescan the server, and they show here.",
                        "Go to Albums" to { app.navigator.go(Page.Albums) },
                    )
                }
            }
            itemsIndexed(genres, key = { _, genre -> genre.name }) { at, genre ->
                val ready = filled >= genres.size || at - grid.firstVisibleItemIndex < filled
                GenreLine(genre, if (ready) covers[genre.name.lowercase()].orEmpty() else emptyList()) { app.navigator.go(Page.Genre(genre.name)) }
            }
        }
    }
}

// How many genres' covers are built in one frame as the page fills in.
private const val GENRES_A_FRAME = 4

// One genre in the list.
@Composable
private fun GenreLine(genre: GenreCount, covers: List<String>, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().hoverLift(Corner.PanelShape).clickable(role = Role.Button, onClick = onOpen).padding(Space.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Mosaic(covers, Modifier.size(PageSize.Mosaic), side = PageSize.Mosaic)
        Column(Modifier.weight(1f)) {
            Txt(genre.name, DesktopType.emphasis)
            Txt(genreCounts(genre.songs, genre.albums), DesktopType.meta, SoulColdColors.TextMuted)
        }
    }
}

// "42 songs · 5 albums".
fun genreCounts(songs: Int, albums: Int): String =
    listOf(if (songs == 1) "1 song" else "$songs songs", albumCount(albums)).joinToString(" · ")

private fun albumCount(albums: Int) = if (albums == 1) "1 album" else "$albums albums"

// One genre: its counts, Play and Shuffle, links down to its Artists,
// Albums and Songs, then a row of its artists, its albums as a grid, and
// its songs as a table sorted by any column, which the bar above them
// filters.
@Composable
fun GenrePage(app: AppState, visit: Visit, name: String) {
    val list = rememberListState(app.navigator, visit)
    val query = app.navigator.filterOf(visit)
    val filter: (LibraryQuery) -> Unit = { app.navigator.keepFilter(visit, it) }
    val fields = rememberShownFields(app)
    WithLibrary(app) { index ->
        // The library is scanned for the genre away from the window's thread.
        val contents by produceState<GenreContents?>(null, index, name) {
            value = withContext(Dispatchers.Default) { genreContents(index, name) }
        }
        val found = contents ?: return@WithLibrary PageLoadingLine()
        GenreBody(app, name, found, list, query, filter, fields)
    }
}

@Composable
private fun GenreBody(
    app: AppState,
    name: String,
    contents: GenreContents,
    list: androidx.compose.foundation.lazy.LazyListState,
    query: LibraryQuery,
    filter: (LibraryQuery) -> Unit,
    fields: SongFields<Song>,
) {
    var order by remember { mutableStateOf(SortList.GenreSongs.default) }
    val songs = rememberFiltered(rememberSorted(contents.songs, order), query, fields)?.songs ?: return PageLoadingLine()
    val covers = remember(contents) { mosaicCovers(contents.albums) }
    var artistsAll by remember(name) { mutableStateOf(false) }
    val spots = remember(name) { HashMap<String, Int>() }
    val scope = rememberCoroutineScope()
    val still = LocalReduceMotion.current
    fun jump(key: String) {
        spots[key]?.let { at -> scope.launch { if (still) list.scrollToItem(at) else list.animateScrollToItem(at) } }
    }
    BoxWithConstraints {
        val columns = cardColumns(maxWidth)
        val artistColumns = cardColumns(maxWidth, PageSize.ArtistCard)
        SongTable(
            app,
            songs,
            listOf(SongColumn.Number, SongColumn.Title, SongColumn.Artist, SongColumn.Album, SongColumn.Year, SongColumn.Favourite, SongColumn.Length),
            list,
            id = "genre",
            order = order,
            onSort = { order = it },
            empty = {
                val reading = readingAgain(app)
                if (query.filters && contents.songs.isNotEmpty()) {
                    NoMatches { filter(query.cleared()) }
                } else if (reading != null) {
                    // The read asked for here shows here.
                    ReadAgainLine(reading, Modifier.padding(vertical = Space.Xxl))
                } else NextStep(
                    "No songs in $name",
                    "The library may have changed since it was read.",
                    "Read the library again" to { app.library?.load() },
                    "All genres" to { app.navigator.go(Page.Genres) },
                )
            },
        ) {
            val page = PageItems(this, spots)
            page.item("head") {
                EntityHeader(
                    name,
                    picture = { Mosaic(covers, it) },
                    facts = listOf(
                        Fact(if (query.filters) "${filteredCount(songs.size, contents.songs.size, true)} · ${albumCount(contents.albums.size)}" else genreCounts(songs.size, contents.albums.size)),
                        Fact(if (contents.artists.size == 1) "1 artist" else "${contents.artists.size} artists"),
                        Fact(totalLengthText(songs.sumOf { it.duration })),
                    ),
                    control = if (contents.songs.isEmpty()) null else ({
                        JumpLinks(
                            app,
                            listOfNotNull(
                                ("Artists" to { jump("artists") }).takeIf { contents.artists.isNotEmpty() },
                                ("Albums" to { jump("albums") }).takeIf { contents.albums.isNotEmpty() },
                                "Songs" to { jump("songs") },
                            ),
                        )
                    }),
                ) {
                    PlayAndShuffle({ app.play(songs) }, { app.play(songs, shuffle = true) }, enabled = songs.isNotEmpty())
                }
            }
            if (contents.songs.isEmpty()) return@SongTable
            if (contents.artists.isNotEmpty()) {
                page.item("artists") {
                    GroupTitle(
                        "Artists",
                        contents.artists.size,
                        action = when {
                            contents.artists.size <= artistColumns -> null
                            artistsAll -> "Show fewer"
                            else -> "Show all ${contents.artists.size}"
                        },
                    ) { artistsAll = !artistsAll }
                }
                page.cards("artist-cards", if (artistsAll) contents.artists else contents.artists.take(artistColumns), artistColumns) { ArtistCard(app, it) }
            }
            if (contents.albums.isNotEmpty()) {
                page.item("albums") { GroupTitle("Albums", contents.albums.size) }
                page.cards("album-cards", contents.albums, columns) { AlbumCard(app, it) }
            }
            page.item("songs") { GroupTitle("Songs", contents.songs.size) }
            page.item("filters") { FilterBar(app, query, filter, contents.songs, onSaveAsLive = { saveAsLiveList(app, listOf(FilterPresets.genre(name)), query, null) }) }
        }
    }
}
