package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.soulcold.animated.AnimatedArtSetting
import app.soulcold.animated.onAlbumPage
import app.soulcold.desktop.animated.AnimatedCover
import app.soulcold.desktop.settings.animatedArtSetting
import app.soulcold.desktop.ui.LocalWindowShown
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.soulcold.design.Corner
import app.soulcold.design.DesktopType
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.desktop.AppState
import app.soulcold.desktop.addOutsideAlbum
import app.soulcold.server.albumAddShown
import app.soulcold.server.refusalNote
import app.soulcold.desktop.SidePanel
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.library.LibraryShare
import app.soulcold.desktop.library.SongColumn
import app.soulcold.desktop.library.discHeadings
import app.soulcold.desktop.library.formatSummary
import app.soulcold.desktop.library.libraryShareOf
import app.soulcold.desktop.library.shelfAlbumsOf
import app.soulcold.desktop.library.librarySongs
import app.soulcold.desktop.library.sortAlbums
import app.soulcold.desktop.search.FetchPhase
import app.soulcold.desktop.search.inFlight
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.ui.AlbumMenu
import app.soulcold.desktop.ui.LinkText
import app.soulcold.desktop.ui.PageSide
import app.soulcold.desktop.ui.SongTable
import app.soulcold.desktop.ui.collectSlice
import app.soulcold.desktop.ui.rememberOutside
import app.soulcold.desktop.ui.rememberListState
import app.soulcold.desktop.ui.rememberLoad
import app.soulcold.desktop.ui.show
import app.soulcold.desktop.ui.HeldPlaces
import app.soulcold.desktop.ui.TableNote
import app.soulcold.discovery.ALBUM_FILL_IN_MOST_WAITING
import app.soulcold.discovery.ALBUM_FILL_IN_WAITS_MS
import app.soulcold.discovery.AlbumFillInPhase
import app.soulcold.discovery.ONLY_MY_SONGS
import app.soulcold.discovery.albumFillInLine
import app.soulcold.discovery.albumFillInSlotSpoken
import app.soulcold.discovery.albumQueueTopUp
import app.soulcold.discovery.albumSlots
import app.soulcold.discovery.asksAlbumFillIn
import app.soulcold.discovery.followAlbumFillIn
import app.soulcold.discovery.slotPlaces
import app.soulcold.discovery.stillPlayingFromAlbum
import app.soulcold.playback.QueueSource
import app.soulcold.sort.SortList
import app.soulcold.subsonic.Album
import app.soulcold.subsonic.AlbumWithSongs
import app.soulcold.subsonic.Song
import app.soulcold.subsonic.SubsonicException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.soulcold.design.Space
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

// How long an album page waits before each further fill-in ask; tests
// override it so they finish at once.
internal val LocalAlbumFillInWaitsMs = staticCompositionLocalOf { ALBUM_FILL_IN_WAITS_MS }

// What the page last showed, by id, and whether songs from a fill-in have
// just landed, for the queue's top-up once the rows are read again.
private class AlbumArrivals {
    var shown: List<String> = emptyList()
    var landed = false
}

// An album and the artist's other albums, as the page shows them.
class AlbumView(val album: AlbumWithSongs, val others: List<Album>)

// An album: a compact header (cover, names, year, genre, songs, length and
// format), Play, Shuffle, the heart, Add to queue and More, then its songs
// in album order with a heading for each disc (named as the album names
// them), and the artist's other albums at the foot.
@Composable
fun AlbumPage(app: AppState, visit: Visit, id: String) {
    val connection = app.connection ?: return
    val loaded = rememberLoad(connection, id) {
        coroutineScope {
            val album = connection.client.album(id)
            val others = async {
                val artistId = album.artistId?.takeIf(String::isNotEmpty) ?: return@async emptyList()
                try {
                    sortAlbums(connection.client.artist(artistId).album.filter { it.id != id }, SortList.ArtistAlbums.default)
                } catch (e: SubsonicException) {
                    emptyList()
                }
            }
            AlbumView(album, others.await())
        }
    }
    val list = rememberListState(app.navigator, visit)
    loaded.show(Modifier.padding(horizontal = PageSide)) { view ->
        // While SoulCold is still looking up the songs the library lacks, it
        // answers with the library's alone and says so: the page says so
        // too, holds the missing songs' places, asks again on a widening
        // schedule until they come, keeps what it has when an ask fails, and
        // says quietly when they did not come in time.
        var album by remember(view) { mutableStateOf(view.album) }
        var fillIn by remember(view) { mutableStateOf(AlbumFillInPhase.Settled) }
        val arrivals = remember(view) { AlbumArrivals() }
        val fillInWaits = LocalAlbumFillInWaitsMs.current
        LaunchedEffect(view) {
            if (!asksAlbumFillIn(view.album.song.size)) return@LaunchedEffect
            followAlbumFillIn(
                first = view.album,
                waitsMs = fillInWaits,
                pending = { it.soulcoldFillInPending },
                ask = {
                    try {
                        connection.client.album(id)
                    } catch (e: SubsonicException) {
                        null
                    }
                },
                show = { next ->
                    if (next.song != album.song) arrivals.landed = true
                    album = next
                },
                phase = { fillIn = it },
            )
        }
        val whole = album.song
        // SoulCold lists every song of an album, those the library lacks too:
        // they play through SoulCold like the rest, and the table marks them.
        // "Library songs only", or this page's "Only my songs", leaves them
        // out before the table and Play count them.
        val outside = rememberOutside(app, whole)
        val settings by app.settings.state.collectAsState()
        val libraryOnly = settings.libraryOnly(app.outsideMusic)
        var onlyMine by remember(album.id) { mutableStateOf(false) }
        val songs = remember(whole, outside, libraryOnly, onlyMine) { librarySongs(whole, outside, libraryOnly || onlyMine) }
        val hideOutside = libraryOnly || onlyMine
        LaunchedEffect(songs) {
            val before = arrivals.shown
            arrivals.shown = songs.map(Song::id)
            if (arrivals.landed) {
                arrivals.landed = false
                if (!hideOutside) app.topUpAlbumQueue(before, songs)
            }
        }
        val fillInLine = if (hideOutside) null else albumFillInLine(fillIn)
        val held = remember(songs, fillIn, hideOutside, album.songCount) {
            if (fillIn != AlbumFillInPhase.Finding || hideOutside) {
                null
            } else {
                slotPlaces(albumSlots(songs, album.songCount, Song::discNumber, Song::track), Song::discNumber)
                    .takeUnless { it.isEmpty }
                    ?.let { HeldPlaces(it.before, it.after, ::albumFillInSlotSpoken) }
            }
        }
        val headings = remember(album, songs) { discHeadings(songs, album.discTitles) }
        val fetches = app.fetches
        val phases by remember(fetches) { fetches?.phases ?: MutableStateFlow(emptyMap()) }.collectAsState()
        val share = remember(whole, outside, phases, fetches) { libraryShareOf(whole, outside, phases, canFetch = fetches != null) }
        // The format of the files in the library, not of the streams.
        val format = remember(album, outside) { formatSummary(songs.filterNot { it.id in outside }) }
        // An album found online is not in the library: no heart, since on
        // SoulCold a star would fetch the whole album.
        val inLibrary = app.library?.index?.hasAlbum(album.id) ?: true
        val artistName = album.displayArtist ?: album.artist
        // "More by" as the artist page's shelves show them: outside albums
        // marked, and left out with "Library songs only" on.
        val others = remember(view.others, libraryOnly) { shelfAlbumsOf(view.others, libraryOnly) }
        BoxWithConstraints {
            val columns = cardColumns(maxWidth)
            SongTable(
                app,
                songs,
                listOf(SongColumn.Number, SongColumn.Title, SongColumn.Artist, SongColumn.Plays, SongColumn.Favourite, SongColumn.Length),
                list,
                id = "album",
                covers = false,
                number = { index, song -> song.track?.toString() ?: "${index + 1}" },
                groupTitle = { index -> headings.getOrNull(index) },
                held = held,
                note = fillInLine?.takeIf { songs.isEmpty() && fillIn == AlbumFillInPhase.Finding }?.let { line ->
                    TableNote(0, icon = {}, waiting = album.songCount.coerceIn(0, ALBUM_FILL_IN_MOST_WAITING)) { FillInLine(line) }
                },
                empty = {
                    NextStep(
                        "This album has no songs",
                        "Your server lists the album but has no songs for it. A rescan on the server may bring them back.",
                        *listOfNotNull(album.artistId?.takeIf(String::isNotEmpty)?.let { artist -> "Go to $artistName" to { app.navigator.go(Page.Artist(artist, album.artist)) } }).toTypedArray(),
                    )
                },
                footer = {
                    if (others.isNotEmpty()) {
                        val page = PageItems(this, HashMap())
                        page.item("more-title") {
                            GroupTitle("More by $artistName", action = if (others.size > columns) "See all" else null) {
                                album.artistId?.let { app.navigator.go(Page.Artist(it, album.artist)) }
                            }
                        }
                        page.cards("more", others.take(columns), columns) { AlbumCard(app, it, outside = it.isExternal) }
                    }
                },
            ) {
                item(key = "head") {
                    EntityHeader(
                        album.name,
                        picture = { modifier -> AlbumArt(app, album, modifier, online = !inLibrary) },
                        // No line at all for an album with no artist, rather than an empty one.
                        subtitle = artistName?.takeIf(String::isNotBlank)?.let { name -> { LinkText(name, album.artistId) { app.navigator.go(Page.Artist(it, album.artist)) } } },
                        facts = albumFacts(app, album, songs.size, songs.sumOf { it.duration }, format),
                        control = if (share == null && fillInLine == null) {
                            null
                        } else {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
                                    share?.let {
                                        LibraryNote(
                                            it,
                                            follow = if (app.downloads?.supported == true && onTheWay(whole, outside, phases)) ({ app.downloads?.showList(); app.showSidePanel(SidePanel.Downloads) }) else null,
                                            // The setting already leaves them out; the toggle is for this album alone.
                                            onlyMine = if (libraryOnly || outside.isEmpty()) null else onlyMine,
                                            onOnlyMine = { onlyMine = !onlyMine },
                                            addNote = app.outside.add.takeIf { !albumAddShown(it) }?.let { refusalNote(app.outsideMusic, it) },
                                        ) {
                                            app.addOutsideAlbum(id, whole, outside)
                                        }
                                    }
                                    if (fillInLine != null && (songs.isNotEmpty() || fillIn != AlbumFillInPhase.Finding)) FillInLine(fillInLine)
                                }
                            }
                        },
                        actionsLead = true,
                    ) {
                        PlayAndShuffleWords({ app.play(songs) }, { app.play(songs, shuffle = true) }, enabled = songs.isNotEmpty())
                        if (inLibrary) {
                            val starred = app.isAlbumStarred(album.id, album.starred ?: app.library?.index?.albums?.firstOrNull { it.id == album.id }?.starred)
                            HeaderIcon(if (starred) SoulColdIcons.Liked else SoulColdIcons.Like, if (starred) "Remove from favorites" else "Add to favorites", { app.setAlbumStarred(album.id, !starred) }, toggled = starred)
                        }
                        HeaderIcon(SoulColdIcons.AddToQueue, "Add to queue", { app.addToQueue(songs) }, enabled = songs.isNotEmpty())
                        MoreButton(app, "More for this album") { close -> AlbumMenu(app, album.asAlbum(), close, outside = !inLibrary) }
                    }
                }
            }
        }
    }
}

// The album's cover in its header, with its square animated loop over it
// when it has one and the setting plays it, held while the page is under
// the full player or the window is away.
@Composable
private fun AlbumArt(app: AppState, album: AlbumWithSongs, modifier: Modifier, online: Boolean) {
    val setting by app.settings.collectSlice("animatedArt") { it.appearance.animatedArtSetting }
    LaunchedEffect(album.id, album.animatedArt) { app.animated.note(album.id, album.animatedArt) }
    val art = if (setting == AnimatedArtSetting.Off) null else album.animatedArt ?: app.animated.artOf(album.id).value
    AnimatedCover(
        app.animated,
        album.id,
        setting.onAlbumPage(art),
        seen = LocalWindowShown.current && !app.fullPlayer,
        shape = Corner.ArtLShape,
        modifier = modifier,
    ) { Cover(album.coverArt, it, shape = Corner.ArtLShape, online = online) }
}

// How much of an album is in the library, under its facts, with a way to
// add the rest and, while songs are on their way, to follow them in the
// downloads drawer. "Only my songs" (`onlyMine`, when offered) hides the
// rest on this page.
@Composable
private fun LibraryNote(
    share: LibraryShare,
    follow: (() -> Unit)? = null,
    onlyMine: Boolean? = null,
    onOnlyMine: () -> Unit = {},
    // Why the album cannot be added here, in place of its add, or null.
    addNote: String? = null,
    addRest: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val note = addNote?.takeIf { share.action != null }
        Txt(if (note != null) "${share.line}. $note" else share.line, DesktopType.meta, SoulColdColors.TextSecondary)
        if (note == null) share.action?.let { TextAction(it, addRest, icon = SoulColdIcons.AddToLibrary) }
        follow?.let { TextAction("Show downloads", it, icon = SoulColdIcons.Downloading) }
        onlyMine?.let { on -> TextAction(ONLY_MY_SONGS, onOnlyMine, icon = SoulColdIcons.Library, checked = on) }
    }
}

// Whether the album is still being filled in, or could not be in time:
// quiet, and read out when it changes.
@Composable
private fun FillInLine(line: String) {
    Txt(line, DesktopType.meta, SoulColdColors.TextMuted, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

// Songs that arrived while the queue still plays what the page showed
// (`shown`, by id) join it as the album's own: in album order after the
// album song before each, or shuffled among the songs still to come.
private fun AppState.topUpAlbumQueue(shown: List<String>, album: List<Song>) {
    val now = player.state.value
    val current = now.current ?: return
    val source = current.source as? QueueSource.Played ?: return
    val queued = now.queue.map { it.song.id }
    if (!stillPlayingFromAlbum(shown, queued, current.song.id)) return
    val runs = albumQueueTopUp(album, Song::id, queued.toHashSet(), current.song.id, now.upcoming.map { it.song.id }, now.shuffle)
    for (run in runs) {
        val state = player.state.value
        val spots = listOfNotNull(state.current) + state.upcoming
        val at = spots.indexOfFirst { it.song.id == run.after }
        if (at < 0) continue
        player.insert(run.songs, spots.getOrNull(at + 1)?.key, source)
    }
}

// Whether any of the album's songs found online is being fetched now.
private fun onTheWay(songs: List<Song>, outside: Set<String>, phases: Map<String, FetchPhase>): Boolean =
    songs.any { it.id in outside && phases[it.id]?.inFlight == true }

// The line under an album's name: year, genre (opening the genre), how
// many songs and how long, and the format.
private fun albumFacts(app: AppState, album: AlbumWithSongs, count: Int, seconds: Int, format: String?): List<Fact> {
    val genre = (album.genres.firstOrNull() ?: album.genre)?.trim()?.takeIf(String::isNotEmpty)
    return listOfNotNull(
        (album.year ?: album.releaseDate?.year)?.takeIf { it > 0 }?.let { Fact(it.toString()) },
        genre?.let { Fact(it) { app.navigator.go(Page.Genre(it)) } },
        Fact(songsLine(count, seconds)),
        format?.let(::Fact),
    )
}

// The album as a card or menu takes it.
fun AlbumWithSongs.asAlbum() = Album(
    id = id,
    name = name,
    artist = artist,
    artistId = artistId,
    displayArtist = displayArtist,
    coverArt = coverArt,
    songCount = songCount,
    duration = duration,
    year = year,
    genre = genre,
    starred = starred,
    isCompilation = isCompilation,
    discTitles = discTitles,
    releaseTypes = releaseTypes,
)
