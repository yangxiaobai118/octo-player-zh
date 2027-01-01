package app.soulcold.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import app.soulcold.catalog.drawnCoverStamp
import app.soulcold.covers.CHART_COVER_LINE
import app.soulcold.covers.CoverSpec
import app.soulcold.covers.LIVE_LIST_COVER_LINE
import app.soulcold.covers.PLAYLIST_COVER_LINE
import app.soulcold.covers.PlaylistCoverStyle
import app.soulcold.covers.STATION_COVER_LINE
import app.soulcold.covers.coverArtKey
import app.soulcold.covers.backgroundColour
import app.soulcold.covers.chooseBackground
import app.soulcold.covers.coverPaletteKey
import app.soulcold.covers.coverSide
import app.soulcold.covers.coverSources
import app.soulcold.covers.playlistCoverFooter
import app.soulcold.covers.playlistGlyph
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.artworkRim
import app.soulcold.desktop.AppState
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.library.CoverOrder
import app.soulcold.desktop.library.LibraryState
import app.soulcold.desktop.library.LocalCovers
import app.soulcold.desktop.liveListSongs
import app.soulcold.livelists.LiveList
import app.soulcold.subsonic.Playlist
import app.soulcold.subsonic.PlaylistWithSongs
import app.soulcold.subsonic.RadioStation
import app.soulcold.subsonic.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Whether playlists show designed covers or their album mosaics, as set in
// Settings > Appearance.
@Composable
fun playlistCoverStyle(app: AppState): PlaylistCoverStyle {
    val settings by app.settings.state.collectAsState()
    return settings.appearance.playlistCovers
}

// A designed cover filling its box, drawn at the size shown. Until it is
// ready the box holds the colour it will open with, so nothing flashes.
@Composable
fun DesignedCover(app: AppState, order: CoverOrder, modifier: Modifier, shape: Shape) {
    val client = LocalCovers.current
    BoxWithConstraints(modifier.clip(shape)) {
        val px = with(LocalDensity.current) { maxOf(maxWidth, maxHeight).roundToPx() }
        val side = coverSide(px)
        val store = app.playlistArt
        val paletteKey = coverPaletteKey(client?.primaryUrl?.host.orEmpty(), order.sources + listOfNotNull(order.stamp))
        val palette by produceState(store.knownPalette(paletteKey), paletteKey, client) {
            if (value == null) value = store.palette(client, order, paletteKey)
        }
        val spec = palette?.let { CoverSpec(order.id, order.name, order.line, order.footer, it, order.coverTitle, order.glyph) }
        val key = spec?.let { coverArtKey(it, side) }
        // The last picture stays up while a changed one is drawn.
        var shown by remember { mutableStateOf<ImageBitmap?>(null) }
        val ready = key?.let(store::known)
        LaunchedEffect(key) {
            if (spec != null && ready == null) shown = store.art(spec, side)
        }
        val bare = SoulColdColors.BackgroundTertiary
        val ground = remember(spec?.id, palette, bare) {
            spec?.let { s -> Color(backgroundColour(chooseBackground(s.id, s.palette))) } ?: bare
        }
        Box(Modifier.matchParentSize().background(ground))
        (ready ?: shown)?.let {
            Image(it, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High)
        }
        Box(Modifier.matchParentSize().artworkRim(shape))
    }
}

// A playlist's order: its name, "Playlist", and its size or whose it is,
// its colours from the server's picture of its first albums. A list with
// cover words from the server is a chart; a marked list carries its glyph.
fun playlistOrder(playlist: Playlist, you: String?) = CoverOrder(
    playlist.id,
    playlist.name,
    if (playlist.soulcoldCoverTitle != null) CHART_COVER_LINE else PLAYLIST_COVER_LINE,
    playlistCoverFooter(playlist.songCount, playlist.owner, you),
    listOfNotNull(playlist.coverArt),
    quarters = true,
    stamp = playlist.changed,
    coverTitle = playlist.soulcoldCoverTitle,
    glyph = playlistGlyph(playlist.octoNotice, playlist.soulcoldList),
)

// A playlist read with its songs, as the list of playlists has it.
fun PlaylistWithSongs.summary() = Playlist(id, name, comment, owner, public, songCount, duration, coverArt, changed, readonly, created, soulcoldList = soulcoldList, octoNotice = octoNotice, soulcoldCoverTitle = soulcoldCoverTitle, octoFamily = octoFamily, octoFamilyCreatedBy = octoFamilyCreatedBy, octoFamilyMayRename = octoFamilyMayRename, octoFamilyMayDelete = octoFamilyMayDelete, soulcoldUpkeep = soulcoldUpkeep, octoImport = octoImport, soulcoldSmart = soulcoldSmart, soulcoldUpkeepKind = soulcoldUpkeepKind)

// A playlist's picture, as the listener chose: designed, or the server's mosaic.
@Composable
fun PlaylistPicture(app: AppState, playlist: Playlist, modifier: Modifier, shape: Shape) {
    if (playlistCoverStyle(app) == PlaylistCoverStyle.Mosaic) {
        Cover(playlist.coverArt, modifier, shape = shape, placeholder = SoulColdIcons.Playlists)
    } else {
        DesignedCover(app, playlistOrder(playlist, app.connection?.client?.username), modifier, shape)
    }
}

// A live list's covers for its colours, from the songs it picks now.
fun liveListOrder(list: LiveList, songs: List<Song>) =
    CoverOrder(list.id, list.name, LIVE_LIST_COVER_LINE, null, coverSources(songs.map { it.albumId to it.coverArt }))

// A live list's picture: designed from its songs, or, as a mosaic, its own
// mark (`mosaic`, which the caller draws).
@Composable
fun LiveListPicture(app: AppState, list: LiveList, modifier: Modifier, shape: Shape, songs: List<Song>? = null, mosaic: @Composable () -> Unit) {
    if (playlistCoverStyle(app) == PlaylistCoverStyle.Mosaic) {
        mosaic()
        return
    }
    // Worked out again once the library is read, and whenever it changes.
    val index = app.library?.let { store -> (store.state.collectAsState().value as? LibraryState.Ready)?.index }
    val picked by produceState(songs, list, index, songs) {
        if (songs == null) value = withContext(Dispatchers.Default) { app.liveListSongs(list) }
    }
    val found = picked
    if (found == null) {
        Box(modifier.clip(shape).background(SoulColdColors.BackgroundTertiary))
        return
    }
    DesignedCover(app, liveListOrder(list, found), modifier, shape)
}

// A station SoulCold runs: designed, with its name, when covers are designed;
// the server's picture otherwise.
@Composable
fun StationPicture(app: AppState, station: RadioStation, modifier: Modifier, shape: Shape) {
    if (playlistCoverStyle(app) == PlaylistCoverStyle.Mosaic) {
        Cover(station.coverArt ?: station.id, modifier, shape = shape)
    } else {
        DesignedCover(app, stationOrder(station, System.currentTimeMillis()), modifier, shape)
    }
}

// A station's order, its colours from the server's picture of it. That
// picture changes with the station's songs, so they are worked out again
// each day, as the picture is fetched again.
fun stationOrder(station: RadioStation, nowMs: Long) = CoverOrder(
    station.id,
    station.name,
    STATION_COVER_LINE,
    null,
    listOfNotNull(station.coverArt ?: station.id),
    quarters = true,
    stamp = drawnCoverStamp(nowMs),
)
