package app.soulcold.ui.library

import app.soulcold.server.serverDownloadsShown
import app.soulcold.ui.common.sortItem
import app.soulcold.ui.common.playShuffleItems
import app.soulcold.ui.common.LineItem
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.catalog.TrackEntity
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.livelists.liveListQueryFrom
import app.soulcold.playback.ListSpec
import app.soulcold.sort.SongScope
import app.soulcold.sort.SortList
import app.soulcold.sort.SortOrder
import app.soulcold.sort.Sorted
import app.soulcold.ui.common.LetterHeading
import app.soulcold.ui.common.picked
import app.soulcold.ui.paging.ListHandle
import app.soulcold.ui.paging.PagedPicks
import app.soulcold.ui.paging.RowPlaceholder
import app.soulcold.ui.paging.listRows
import app.soulcold.ui.paging.rememberListRows
import app.soulcold.ui.common.ScreenTitle
import app.soulcold.ui.common.AlbumCard
import app.soulcold.ui.common.ArtistRow
import app.soulcold.ui.common.CopyNote
import app.soulcold.ui.common.EmptyLibraryNote
import app.soulcold.ui.common.GlassIconButton
import app.soulcold.ui.common.LetterRail
import app.soulcold.ui.common.LocalReduceMotion
import app.soulcold.ui.common.Pickable
import app.soulcold.ui.common.letterRailRoom
import app.soulcold.ui.common.railShows
import app.soulcold.ui.common.Refreshable
import app.soulcold.ui.common.SectionTitle
import app.soulcold.ui.common.SelectableSongs
import app.soulcold.ui.common.SongRow
import app.soulcold.ui.common.MoreItem
import app.soulcold.ui.common.PageHeader
import app.soulcold.ui.common.TopOnNewOrder
import app.soulcold.ui.common.letterRuns
import app.soulcold.ui.common.letteredRows
import app.soulcold.ui.common.railStops
import app.soulcold.ui.common.railLetterAt
import androidx.compose.runtime.derivedStateOf
import app.soulcold.ui.common.screenPadding
import app.soulcold.ui.common.sortedRows
import app.soulcold.ui.nav.AlbumRoute
import app.soulcold.ui.nav.AlbumsRoute
import app.soulcold.ui.nav.ArtistRoute
import app.soulcold.ui.nav.ArtistsRoute
import app.soulcold.ui.nav.DownloadsRoute
import app.soulcold.ui.nav.FavouritesRoute
import app.soulcold.ui.nav.FoldersRoute
import app.soulcold.ui.nav.GenresRoute
import app.soulcold.ui.nav.HistoryRoute
import app.soulcold.ui.nav.LibraryHealthRoute
import app.soulcold.ui.nav.LibraryRoute
import app.soulcold.ui.nav.LiveListEditRoute
import app.soulcold.ui.nav.PlaylistsRoute
import app.soulcold.ui.nav.SongsRoute
import kotlin.math.roundToInt

// One way into the library, like Albums or Songs.
private class Section(@DrawableRes val icon: Int, val labelKey: String, val route: NavKey) {
    val label: String get() = SoulColdStrings.t(labelKey)
}

private val sections = listOf(
    Section(SoulColdIcons.Playlists, "library.playlists", PlaylistsRoute),
    Section(SoulColdIcons.Like, "library.favorites", FavouritesRoute()),
    Section(SoulColdIcons.Artist, "library.artists", ArtistsRoute),
    Section(SoulColdIcons.Album, "library.albums", AlbumsRoute),
    Section(SoulColdIcons.Songs, "library.songs", SongsRoute),
    Section(SoulColdIcons.Genres, "library.genres", GenresRoute),
    Section(SoulColdIcons.Folder, "library.folders", FoldersRoute),
    Section(SoulColdIcons.Download, "library.downloads", DownloadsRoute),
    // Stands in until the history symbol joins the icon set.
    Section(SoulColdIcons.History, "library.history", HistoryRoute()),
    Section(SoulColdIcons.Select, "library.health", LibraryHealthRoute),
)

/** Library's title line, with Devices at its end. */
@Composable
fun LibraryTitle() {
    ScreenTitle(SoulColdStrings.t("nav.library"), trailing = { app.soulcold.ui.connect.DevicesButton() })
}

// The library's front page: a menu of ways in, then the newest albums,
// two covers to a row.
@Composable
fun LibraryScreen(
    onOpen: (NavKey) -> Unit,
    vm: LibraryViewModel = hiltViewModel(),
    server: app.soulcold.ui.downloads.ServerDownloadsViewModel = hiltViewModel(),
) {
    val recent by vm.recent.collectAsStateWithLifecycle()
    val serverDownloads by server.downloads.supported.collectAsStateWithLifecycle()
    val serverRows by server.downloads.rows.collectAsStateWithLifecycle()
    val outsideMusic by server.downloads.outsideMusic.collectAsStateWithLifecycle()
    Refreshable {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = screenPadding()) {
            item { LibraryTitle() }
            sections.forEachIndexed { index, section ->
                item(key = section.labelKey) {
                    Column {
                        if (index > 0) Separator()
                        SectionRow(section) { onOpen(section.route) }
                    }
                }
            }
            if (serverDownloadsShown(serverDownloads, outsideMusic, serverRows.isNotEmpty())) {
                item(key = "server-downloads") {
                    Column {
                        Separator()
                        // "2 on the way, 1 waits for you".
                        SectionRow(
                            Section(SoulColdIcons.Cloud, "library.server_downloads", LibraryRoute),
                            detail = app.soulcold.ui.downloads.drawerState(serverRows),
                        ) { server.downloads.open() }
                    }
                }
            }
            if (recent.isNotEmpty()) {
                item { SectionTitle(SoulColdStrings.t("library.recently_added"), Modifier.padding(top = 24.dp)) }
                items(recent.chunked(2), key = { pair -> pair.first().id }) { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        pair.forEach { album ->
                            AlbumCard(album, onClick = { onOpen(AlbumRoute(album.id)) }, modifier = Modifier.weight(1f), width = null)
                        }
                        // An odd last album keeps its half width.
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionRow(section: Section, detail: String? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .height(52.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(painterResource(section.icon), contentDescription = null, tint = SoulColdColors.Accent, modifier = Modifier.size(24.dp))
        Text(section.label, style = SoulColdType.body, color = SoulColdColors.TextPrimary, modifier = Modifier.weight(1f))
        detail?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.TextMuted) }
        Icon(painterResource(SoulColdIcons.Chevron), contentDescription = null, tint = SoulColdColors.TextMuted, modifier = Modifier.size(22.dp))
    }
}

// A hairline between menu rows, starting under the labels.
@Composable
private fun Separator() {
    Box(
        Modifier
            .padding(start = 60.dp, end = 20.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(SoulColdColors.TextPrimary.copy(alpha = 0.08f)),
    )
}

// Every album, as a grid of covers, in the chosen order.
@Composable
fun AlbumsScreen(onOpen: (NavKey) -> Unit, onBack: () -> Unit, vm: LibraryViewModel = hiltViewModel()) {
    val albums by vm.albums.collectAsStateWithLifecycle()
    LibraryPage(
        "Albums",
        onBack,
        count = listCount(albums, "album"),
        lead = listOfNotNull(albums?.takeIf { it.items.isNotEmpty() }?.let { sortItem(SortList.Albums, it.order, { order -> vm.setOrder(SortList.Albums, order) }) }),
        tail = playItems(albums, vm::playAlbums),
        more = if (albums?.items.isNullOrEmpty()) {
            emptyList()
        } else {
            listOf(MoreItem("Random album", SoulColdIcons.Shuffle, detail = "Open one album picked at random", opensPage = true) { vm.randomAlbum()?.let { onOpen(AlbumRoute(it.id)) } })
        },
    ) {
        Loaded(albums) { sorted ->
            val grid = rememberLazyGridState()
            TopOnNewOrder(sorted.order, grid)
            val names = sorted.headings
            val rail = railShows(names != null, sorted.items.size)
            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    state = grid,
                    contentPadding = listPadding(rail),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(sorted.items, key = { it.id }) { album ->
                        AlbumCard(album, onClick = { onOpen(AlbumRoute(album.id)) }, modifier = Modifier.animateItem(), width = null)
                    }
                }
                if (rail && names != null) {
                    val stops = remember(names) { railStops(letterRuns(names), headed = false) }
                    val current by remember(stops, grid) { derivedStateOf { railLetterAt(stops, grid.firstVisibleItemIndex) } }
                    LetterRail(stops, current, onJump = { grid.requestScrollToItem(it) }, modifier = Modifier.fillMaxSize().padding(RailPadding))
                }
            }
        }
    }
}

// Every artist, in the chosen order: under letters when by name.
@Composable
fun ArtistsScreen(onOpen: (NavKey) -> Unit, onBack: () -> Unit, vm: LibraryViewModel = hiltViewModel()) {
    val artists by vm.artists.collectAsStateWithLifecycle()
    LibraryPage(
        "Artists",
        onBack,
        count = listCount(artists, "artist"),
        lead = listOfNotNull(artists?.takeIf { it.items.isNotEmpty() }?.let { sortItem(SortList.Artists, it.order, { order -> vm.setOrder(SortList.Artists, order) }) }),
        tail = playItems(artists, vm::playArtists),
    ) {
        Loaded(artists) { sorted ->
            SortedList(sorted, key = { it.id }) { artist ->
                ArtistRow(artist) { onOpen(ArtistRoute(artist.id)) }
            }
        }
    }
}

// Every song, in the chosen order, which the search above narrows. A
// tap plays the list as shown from that song.
@Composable
fun SongsScreen(onBack: () -> Unit, onOpen: (NavKey) -> Unit = {}, vm: LibraryViewModel = hiltViewModel()) {
    val handle by vm.songs.collectAsStateWithLifecycle()
    val order by vm.songOrder.collectAsStateWithLifecycle()
    val meta by vm.songMeta.collectAsStateWithLifecycle()
    val total by vm.songTotal.collectAsStateWithLifecycle()
    val query by vm.songFilter.collectAsStateWithLifecycle()
    val choices by vm.songChoices.collectAsStateWithLifecycle()
    val shuffleWaiting by vm.shuffleWaiting.collectAsStateWithLifecycle()
    // Search opens from the title's line and stays open while it narrows the
    // list. Closing it (its button, or Back) clears the words and the chips.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searching = searchOpen || query.filters
    // Set by a tap on Search, so the field takes the keyboard then, and not
    // when the page comes back with a search already in it.
    var focusOnOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    fun closeSearch() {
        focusManager.clearFocus()
        searchOpen = false
        focusOnOpen = false
        vm.filterSongs(query.cleared())
    }
    BackHandler(enabled = searching) { closeSearch() }
    // A filter's count shows once its pass has counted it.
    val shownCount = meta?.count
    val count = if (query.filters) shownCount?.let { filteredCount(it, total) } else shownCount?.takeIf { it > 0 }?.let { songCountLine(it) }
    val toggleSearch = {
        if (searching) {
            closeSearch()
        } else {
            searchOpen = true
            focusOnOpen = true
        }
    }
    val searchWords = if (searching) "Close the search" else "Search these songs"
    // The sort first, then Search, both once there is something to sort;
    // the sort is the first to move into More on a narrow phone, then Search.
    val known = order
    val lead = listOfNotNull(
        known?.takeIf { total > 0 }?.let { sortItem(SortList.Songs, it, { next -> vm.setOrder(SortList.Songs, next) }) },
        if (total > 0) {
            LineItem("search", overflow = 1, more = MoreItem(searchWords, if (searching) SoulColdIcons.Close else SoulColdIcons.Search, onClick = toggleSearch)) { _ ->
                GlassIconButton(if (searching) SoulColdIcons.Close else SoulColdIcons.Search, searchWords, onClick = toggleSearch, lit = searching)
            }
        } else {
            null
        },
    )
    val playable = (meta?.count ?: meta?.shown ?: 0) > 0
    LibraryPage("Songs", onBack, count = count, lead = lead, tail = if (playable) playShuffleItems({ vm.playSongs(false) }, { vm.playSongs(true) }, shuffling = shuffleWaiting) else emptyList(), panel = {
        if (known != null) {
            SearchPanel(searching) {
                SongFilterRow(
                    query,
                    choices,
                    vm::filterSongs,
                    onSaveAsLive = { onOpen(LiveListEditRoute(start = liveListQueryFrom(emptyList(), query, known))) },
                    focusOnOpen = focusOnOpen,
                    onFocused = { focusOnOpen = false },
                )
            }
        }
    }) {
        val list = handle
        when {
            list == null || known == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SoulColdColors.Accent, modifier = Modifier.size(28.dp))
            }
            total == 0 -> CopyNote { EmptyLibraryNote() }
            meta?.count == 0 && query.filters -> NoMatchesNote { vm.filterSongs(query.cleared()) }
            else -> PagedSongs(list, known, vm)
        }
    }
}

// "2,835 songs".
private fun songCountLine(count: Int) = "%,d %s".format(count, if (count == 1) "song" else "songs")

// The Songs list in pages, under letter headings with the letter rail when
// its order is by name. Rows not read yet keep their place; a jump on the
// rail reads around where it lands.
@Composable
private fun PagedSongs(handle: ListHandle<SongsQuestion, TrackEntity>, order: SortOrder, vm: LibraryViewModel) {
    val state = rememberLazyListState()
    TopOnNewOrder(order, state)
    val meta by handle.shown.collectAsStateWithLifecycle()
    val runs = meta?.runs
    val items = rememberListRows(handle, state, runs = runs, visible = vm::visible)
    val rail = railShows(runs != null, meta?.count ?: 0)
    val asked by handle.asked.collectAsStateWithLifecycle()
    PagedPicks(
        handle,
        items,
        pickOf = { key, item -> if (item.row.id == key) Pickable(key, item.row, item.key).picked() else null },
        base = ListSpec.Songs(SongScope.All, asked.order, asked.filter.takeIf { it.filters }),
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = rowsPadding(rail)) {
                listRows(items, runs, heading = { LetterHeading(it) }) { item ->
                    if (item == null) RowPlaceholder() else SongRow(item.row) { vm.playSong(item) }
                }
            }
            if (rail && runs != null) {
                val stops = remember(runs) { railStops(runs, headed = true) }
                val current by remember(stops, state) { derivedStateOf { railLetterAt(stops, state.firstVisibleItemIndex) } }
                LetterRail(stops, current, onJump = { state.requestScrollToItem(it) }, modifier = Modifier.fillMaxSize().padding(RailPadding))
            }
        }
    }
}

// "120 of 2,835 songs", for a filtered list.
internal fun filteredCount(shown: Int, all: Int): String = "%,d of %,d %s".format(shown, all, if (all == 1) "song" else "songs")

// Grids keep side margins; lists of rows run edge to edge. Both leave room
// at the bottom for the floating bar, and at the end for the letter rail
// while it shows: the grid its own margin past the rail, the rows the
// rail's room (the rail and the back gesture's strip beyond it).
@Composable
private fun listPadding(rail: Boolean) = PaddingValues(start = 20.dp, end = if (rail) letterRailRoom() + 8.dp else 20.dp, top = 4.dp, bottom = 140.dp)

@Composable
private fun rowsPadding(rail: Boolean) = PaddingValues(end = if (rail) letterRailRoom() else 0.dp, top = 4.dp, bottom = 140.dp)

// The letter rail runs beside the rows, clear of the floating bar.
private val RailPadding = PaddingValues(top = 8.dp, bottom = 132.dp)

// A long list of rows in its order: under letter headings with the letter
// rail when the order is by name, plain rows otherwise.
@Composable
private fun <T> SortedList(sorted: Sorted<T>, key: (T) -> Any, row: @Composable (T) -> Unit) {
    val state = rememberLazyListState()
    TopOnNewOrder(sorted.order, state)
    val names = sorted.headings
    val runs = remember(names) { names?.let(::letterRuns) }
    val rail = railShows(runs != null, sorted.items.size)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = rowsPadding(rail)) {
            if (runs != null) {
                letteredRows(sorted.items, runs, key) { row(it) }
            } else {
                sortedRows(sorted.items, key) { row(it) }
            }
        }
        if (rail && runs != null) {
            val stops = remember(runs) { railStops(runs, headed = true) }
            val current by remember(stops, state) { derivedStateOf { railLetterAt(stops, state.firstVisibleItemIndex) } }
            LetterRail(stops, current, onJump = { state.requestScrollToItem(it) }, modifier = Modifier.fillMaxSize().padding(RailPadding))
        }
    }
}

// A page inside the library: the back button and the title with the
// list's count, then one control line with the list's sort button (`lead`),
// round Play and Shuffle (`tail`) and More, then `panel` (the opened
// search) and the list.
@Composable
private fun LibraryPage(
    title: String,
    onBack: () -> Unit,
    count: String?,
    lead: List<LineItem>,
    tail: List<LineItem> = emptyList(),
    more: List<MoreItem> = emptyList(),
    panel: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Refreshable {
        CollapsingHeader(
            Modifier.fillMaxSize().statusBarsPadding().padding(top = 8.dp),
            header = {
                Column {
                    PageHeader(title, onBack, count = count, lead = lead, tail = tail, more = more)
                    panel()
                }
            },
            content = content,
        )
    }
}

// A header over a list that slides up out of the way as the list scrolls
// down, giving the list the whole screen, and comes back as soon as the
// list is pulled down from its top. The list itself is left as it is: the
// header gives up its height first, then the list scrolls.
@Composable
private fun CollapsingHeader(modifier: Modifier, header: @Composable () -> Unit, content: @Composable () -> Unit) {
    val state = remember { HeaderSlide() }
    Column(modifier.nestedScroll(state)) {
        Box(
            Modifier.clipToBounds().layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                state.height = placeable.height
                val moved = state.offset.roundToInt().coerceIn(-placeable.height, 0)
                layout(placeable.width, placeable.height + moved) { placeable.place(0, moved) }
            },
        ) { header() }
        Box(Modifier.weight(1f)) { content() }
    }
}

// How far the header has slid up, in pixels (0 to minus its height).
private class HeaderSlide : NestedScrollConnection {
    var height = 0
    var offset by mutableFloatStateOf(0f)

    // Scrolling down the list: the header goes first.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) slide(available.y) else Offset.Zero

    // Pulled down with the list at its top: the header comes back.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) slide(available.y) else Offset.Zero

    private fun slide(by: Float): Offset {
        val next = (offset + by).coerceIn(-height.toFloat(), 0f)
        val used = next - offset
        offset = next
        return Offset(0f, used)
    }
}

// The search under the title. It grows open from the top on a soft spring,
// pushing the list down rather than jumping it, while its field and chips
// drift down a little and fade in a beat behind; closing folds it back up,
// quicker. With the phone's animations off it only fades.
@Composable
private fun SearchPanel(open: Boolean, content: @Composable () -> Unit) {
    val still = LocalReduceMotion.current
    AnimatedVisibility(
        visible = open,
        enter = if (still) {
            fadeIn(tween(120))
        } else {
            expandVertically(spring(0.9f, Spring.StiffnessMediumLow, IntSize.VisibilityThreshold), expandFrom = Alignment.Top) +
                slideInVertically(spring(0.85f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)) { -it / 5 } +
                fadeIn(tween(220, delayMillis = 60))
        },
        exit = if (still) {
            fadeOut(tween(100))
        } else {
            shrinkVertically(spring(1f, Spring.StiffnessMedium, IntSize.VisibilityThreshold), shrinkTowards = Alignment.Top) +
                fadeOut(tween(120))
        },
    ) { content() }
}

// How many a list holds, for the title line: "2,835 songs". An empty list
// counts nothing; its note says why.
internal fun listCount(list: Sorted<*>?, noun: String): String? {
    val count = list?.items?.size?.takeIf { it > 0 } ?: return null
    return "%,d %s".format(count, if (count == 1) noun else "${noun}s")
}

// Play and Shuffle for the whole list, once it has something in it.
private fun playItems(list: Sorted<*>?, onPlay: (shuffle: Boolean) -> Unit): List<LineItem> =
    if (list == null || list.items.isEmpty()) emptyList() else playShuffleItems({ onPlay(false) }, { onPlay(true) })

// Shows a spinner until the first read, a note if there is nothing, and
// the list otherwise.
@Composable
private fun <T> Loaded(sorted: Sorted<T>?, content: @Composable (Sorted<T>) -> Unit) {
    when {
        sorted == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SoulColdColors.Accent, modifier = Modifier.size(28.dp))
        }
        // Offers phone access or a server sign-in when either is missing,
        // and says the server's music is on its way while it is.
        sorted.items.isEmpty() -> CopyNote { EmptyLibraryNote() }
        else -> content(sorted)
    }
}
