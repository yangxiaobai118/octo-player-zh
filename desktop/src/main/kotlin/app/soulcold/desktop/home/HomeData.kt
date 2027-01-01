package app.soulcold.desktop.home

import app.soulcold.desktop.liveradio.isSoulColdStation
import app.soulcold.desktop.liveradio.liveStationsOf
import app.soulcold.desktop.server.Connection
import app.soulcold.discovery.CHARTS_ROW
import app.soulcold.home.HomeSection
import app.soulcold.server.serverTime
import app.soulcold.subsonic.Album
import app.soulcold.subsonic.SOULCOLD_LIST_KINDS
import app.soulcold.subsonic.AlbumListType
import app.soulcold.subsonic.Playlist
import app.soulcold.subsonic.RadioStation
import app.soulcold.subsonic.SubsonicException
import app.soulcold.subsonic.TopSongs
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import app.soulcold.lists.SoulColdListGroup
import app.soulcold.lists.soulcoldListGroups

// How many albums each shelf on Home holds at most. A shelf shows as many
// as fit across the window.
const val SHELF_SIZE = 20

// Home's shelves from the server's own lists, plus the stations an SoulCold
// server runs: null when it was asked for them and did not answer. The
// rediscovery shelves come from the library the app already holds
// (HomeStore).
data class HomeData(
    val recentlyAdded: List<Album> = emptyList(),
    val recentlyPlayed: List<Album> = emptyList(),
    val mostPlayed: List<Album> = emptyList(),
    val favourites: List<Album> = emptyList(),
    val stations: List<RadioStation>? = emptyList(),
    // The live streams added to the server, for the Live radio shelf; null
    // the same way.
    val live: List<RadioStation>? = emptyList(),
) {
    // No album shelf has anything; the stations are counted apart (HomeStore).
    val isEmpty get() = recentlyAdded.isEmpty() && recentlyPlayed.isEmpty() && mostPlayed.isEmpty() && favourites.isEmpty()
}

// Home's server shelves as a server last gave them: its stations, the
// lists it made for the listener and the first songs of its chart, kept on
// this computer so they show at once.
@Serializable
data class KeptShelves(
    val stations: List<RadioStation> = emptyList(),
    val live: List<RadioStation> = emptyList(),
    val madeForYou: List<Playlist> = emptyList(),
    val chart: TopSongs? = null,
)

// The shelves this app draws on Home, of all Home's sections. The others
// keep their places in the order the listener saved.
val DesktopHomeSections: Set<HomeSection> = setOf(
    HomeSection.RecentlyPlayed,
    HomeSection.MadeForYou,
    HomeSection.Stations,
    HomeSection.InternetRadio,
    HomeSection.YearMixes,
    HomeSection.GenreMixes,
    HomeSection.ArtistMixes,
    HomeSection.CountryMixes,
    HomeSection.RecentlyAdded,
    HomeSection.MostPlayed,
    HomeSection.FavoriteAlbums,
    HomeSection.Charts,
    HomeSection.NotPlayedLately,
    HomeSection.NeverFinished,
    HomeSection.NeverPlayed,
)

// The part of a chart Home's row shows: its first songs.
fun homeChart(top: TopSongs): TopSongs = top.copy(entry = top.entry.filter { it.song != null }.take(CHARTS_ROW))

// Reads Home's shelves at once. A shelf the server cannot give is empty
// rather than failing the page; only when every one fails does it throw.
// The server's stations are read once for two shelves: SoulCold's own, each a
// list of songs to play (it carries its id as its cover), for Radio, and
// the live streams added to any server, for Live radio. With `stations`
// off (the Radio shelf is hidden) SoulCold's are not looked for, and with
// `live` off the streams are not; either left out comes back null, and with
// both off the server is not asked at all.
suspend fun loadHome(connection: Connection, stations: Boolean = true, live: Boolean = true): HomeData = coroutineScope {
    val client = connection.client
    suspend fun <T> shelf(read: suspend () -> T): Result<T> =
        runCatching { read() }.onFailure { if (it !is SubsonicException) throw it }
    val added = async { shelf { client.albumList(AlbumListType.NEWEST, SHELF_SIZE) } }
    val played = async { shelf { client.albumList(AlbumListType.RECENT, SHELF_SIZE) } }
    val most = async { shelf { client.albumList(AlbumListType.FREQUENT, SHELF_SIZE) } }
    val starred = async { shelf { newestFavourites(client.starred().album) } }
    val isSoulCold = connection.isSoulCold
    val serverStations = async {
        if (live || (stations && isSoulCold)) runCatching { client.radioStations() } else null
    }
    val shelves = listOf(added.await(), played.await(), most.await(), starred.await())
    shelves.firstOrNull { it.isFailure }?.takeIf { shelves.all { s -> s.isFailure } }?.exceptionOrNull()?.let { throw it }
    HomeData(
        recentlyAdded = shelves[0].getOrDefault(emptyList()),
        recentlyPlayed = shelves[1].getOrDefault(emptyList()),
        mostPlayed = shelves[2].getOrDefault(emptyList()),
        favourites = shelves[3].getOrDefault(emptyList()),
        stations = when {
            !stations -> null
            !isSoulCold -> emptyList()
            else -> serverStations.await()?.getOrNull()?.filter { isSoulColdStation(it, isSoulCold = true) }
        },
        live = if (live) serverStations.await()?.getOrNull()?.let { liveStationsOf(it, isSoulCold) } else null,
    )
}

// The latest favourite albums, the newest favourite first, as the phone
// shows them.
fun newestFavourites(albums: List<Album>): List<Album> =
    albums.sortedWith(compareByDescending<Album> { serverTime(it.starred) ?: Long.MIN_VALUE }.thenBy { it.id }).take(SHELF_SIZE)

// The lists SoulCold made for the listener (New Releases, Rediscover, Deep
// Cuts), in that order, from the playlists the sidebar already holds. Only
// an SoulCold server that makes them marks a playlist so; any other has none.
fun madeForYou(playlists: List<Playlist>): List<Playlist> =
    playlists.filter { it.soulcoldList != null }
        .sortedBy { SOULCOLD_LIST_KINDS.indexOf(it.soulcoldList).takeIf { i -> i >= 0 } ?: SOULCOLD_LIST_KINDS.size }

// The playlists the listener keeps, without the Made for you lists, which
// have a shelf of their own on Home, and, on SoulCold (`isSoulCold`), without any
// other list SoulCold made for `listener`.
fun yourPlaylists(playlists: List<Playlist>, listener: String = "", isSoulCold: Boolean = false): List<Playlist> {
    val soulcold = octoLists(playlists, listener, isSoulCold).flatMap { it.second }.mapTo(HashSet()) { it.id }
    return playlists.filter { it.soulcoldList == null && it.id !in soulcold }
}

// The lists SoulCold made for `listener`, by group, from the playlists the
// sidebar holds; none from any other server.
fun octoLists(playlists: List<Playlist>, listener: String, isSoulCold: Boolean): List<Pair<SoulColdListGroup, List<Playlist>>> =
    if (isSoulCold) soulcoldListGroups(playlists, listener) else emptyList()

// The playlists with the pinned ones first, in the order they were pinned,
// as the sidebar lists them.
fun pinnedFirst(playlists: List<Playlist>, pinned: List<String>): List<Playlist> =
    playlists.sortedBy { pinned.indexOf(it.id).takeIf { i -> i >= 0 } ?: Int.MAX_VALUE }
