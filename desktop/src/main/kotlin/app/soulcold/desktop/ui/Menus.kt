package app.soulcold.desktop.ui

import app.soulcold.ui.family.offersRemoveOn
import app.soulcold.desktop.removeFromMyLibrary
import app.soulcold.design.LocalPopups
import app.soulcold.desktop.pages.askForCopy
import app.soulcold.ui.family.offersRemoveFromMyLibrary
import app.soulcold.desktop.addOutside
import app.soulcold.server.refusalNote
import androidx.compose.foundation.layout.size
import app.soulcold.design.Corner
import app.soulcold.design.FrameSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.soulcold.desktop.AppState
import app.soulcold.desktop.artistSongs
import app.soulcold.desktop.library.isOutsideSong
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.playlistSongs
import app.soulcold.desktop.ratingOf
import app.soulcold.desktop.removeFromPlaylist
import app.soulcold.desktop.removeFromQueue
import app.soulcold.desktop.setRating
import app.soulcold.desktop.startAlbumRadio
import app.soulcold.desktop.startArtistRadio
import app.soulcold.desktop.startRadio
import app.soulcold.radio.discoveryQuickStartPercent
import app.soulcold.design.GlassField
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.Glyph
import app.soulcold.design.IconSize
import app.soulcold.design.MenuBack
import app.soulcold.design.MenuRow
import app.soulcold.design.MenuSeparator
import app.soulcold.design.MenuTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Space
import app.soulcold.subsonic.Album
import app.soulcold.subsonic.Artist
import app.soulcold.subsonic.Playlist
import app.soulcold.subsonic.Song
import app.soulcold.subsonic.SubsonicException
import app.soulcold.ui.family.offlineCopiesAllowed
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import app.soulcold.desktop.AddQuestion
import app.soulcold.desktop.addSongsToPlaylist
import app.soulcold.desktop.addToPlaylistChecked
import app.soulcold.desktop.checkAdd
import app.soulcold.desktop.deletePlaylist
import app.soulcold.desktop.duplicatePlaylist
import app.soulcold.desktop.exportPlaylist
import app.soulcold.desktop.lastPlaylists
import app.soulcold.desktop.moveInPlaylist
import app.soulcold.desktop.newPlaylistWith
import app.soulcold.desktop.playlistView
import app.soulcold.desktop.playlists.PlaylistMove
import app.soulcold.desktop.playlists.choosePlaylistFile
import app.soulcold.desktop.playlists.movesAnything
import app.soulcold.desktop.renamePlaylist
import app.soulcold.desktop.setPlaylistPublic
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.system.JumpKind
import app.soulcold.desktop.system.JumpTarget
import app.soulcold.design.SoulColdType
import app.soulcold.design.Txt
import app.soulcold.playlists.playlistFileName
import app.soulcold.ui.playlist.ADD_NEW_ONES
import app.soulcold.ui.playlist.addAgainChoice
import app.soulcold.desktop.playlists.refusesFinds
import app.soulcold.playlists.PlaylistFolderTree
import app.soulcold.playlists.PlaylistFolderWords
import app.soulcold.ui.playlist.PickerGroups
import app.soulcold.design.DesktopType
import app.soulcold.design.PopupPadding
import app.soulcold.desktop.system.isOpenedFile
import app.soulcold.desktop.songfix.fixSongCover
import app.soulcold.desktop.songfix.listsSongFix
import app.soulcold.desktop.songfix.offersSoulColdAdminLibraryActions
import app.soulcold.desktop.songfix.offersSongFixFor
import app.soulcold.desktop.upgrade.UpgradeModel
import app.soulcold.query.isUpgradable
import app.soulcold.songfix.SongFixWords
import app.soulcold.ui.upgrade.findHigherQualityLabel
import app.soulcold.ui.upgrade.findHigherQualityQuestion
import app.soulcold.versions.StreamVersionWords
import kotlinx.coroutines.launch

private enum class MenuPage { Main, Playlists, Rate, Move }

// The menu for songs: one, or everything picked in a table. Its rows and
// groups come from songMenuActions; `place` says where it was opened, for
// taking the songs out of a playlist or the queue. Songs found online
// (`outside`) are not in the library, so they have no favourite heart (on
// SoulCold a star would fetch them), no rating and no album or artist to open.
// `extra` is a first group of the place's own rows (the queue's moves).
@Composable
fun ColumnScope.SongMenu(
    app: AppState,
    songs: List<Song>,
    close: () -> Unit,
    outside: Boolean = false,
    place: SongPlace = SongPlace.Library,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    var page by remember { mutableStateOf(MenuPage.Main) }
    // The playlist the chooser adds to at once: the last one used.
    var start by remember { mutableStateOf<Playlist?>(null) }
    if (songs.isEmpty()) return
    val one = songs.singleOrNull()
    val inPlaylist = place as? SongPlace.Playlist
    when (page) {
        MenuPage.Main -> {
            MenuTitle(one?.title ?: "${songs.size} songs")
            val access = inPlaylist?.let { p -> app.playlists.firstOrNull { it.id == p.id }?.let(app::access) }
            val starred = songs.all(app::isStarred)
            val rating = sharedRating(songs.map(app::ratingOf))
            if (extra != null) {
                extra()
                MenuSeparator()
            }
            val last = app.lastPlaylists().firstOrNull()
            val fetches = app.fetches
            val upgrades = app.upgrades
            // The picked songs a FLAC could replace, less any already looked for.
            val upgradable = if (upgrades?.canUpgrade == true && !outside) upgradableOf(songs, upgrades) else emptyList()
            val me = app.family.me
            val family = app.outside
            val saves = app.outsideMusic.savesOutside
            val popups = LocalPopups.current
            val index = app.library?.index
            val outsideSongs = songs.filter { isOutsideSong(it, index, canFetch = true) }
            val saved = outsideSongs.isNotEmpty() && outsideSongs.all(app::isStarred)
            val canDiscoveryRadio = !app.libraryOnlyNow && app.connection != null
            val canFix = one != null && app.offersSongFixFor(one, outsideHint = outside)
            val adminManage = app.offersSoulColdAdminLibraryActions(songs)
            val fixLabel = if (app.listsSongFix) SongFixWords.MENU_ROW else StreamVersionWords.MENU_ROW
            val fixIcon = if (app.listsSongFix) SoulColdIcons.Wrench else SoulColdIcons.LeftRight
            songMenuActions(
                songs.size,
                place,
                outside,
                ownsPlaylist = access?.remove == true,
                movesInPlaylist = access?.reorder == true,
                lastPlaylist = last != null,
                inFolder = !one?.parent.isNullOrEmpty(),
                canAdd = fetches != null,
                canUpgrade = upgradable.isNotEmpty(),
                canFind = app.downloads?.supported == true,
                canDelete = canDeleteFromDisk(app, songs),
                canRequest = family.offersRequest,
                canKeep = true,
                outsideToPlaylists = app.playlistSongs || songs.any { !it.isExternal },
                canRemoveFromMine = offersRemoveFromMyLibrary(me) &&
                    songs.all { offersRemoveOn(it.soulcoldPersonal, index?.marksPersonal == true) },
                discoveryRadio = canDiscoveryRadio && one != null && !isOpenedFile(one.id),
                canFix = canFix,
                canEditTags = adminManage,
                canFixCover = adminManage,
                canMoveToTrash = adminManage,
                outsideAdd = family.add,
                savesOutside = saves,
                canOpenOutsideAlbum = !one?.album.isNullOrBlank() && !one?.albumId.isNullOrEmpty(),
                canOpenOutsideArtist = !(one?.displayArtist ?: one?.artist).isNullOrBlank() && !one?.artistId.isNullOrEmpty(),
            ).forEachIndexed { index, group ->
                if (index > 0) MenuSeparator()
                group.forEach { action ->
                    val kept = songs.all { app.offline.isKeptByHand(it.id) }
                    val label = songActionLabel(
                        action,
                        if (action == SongAction.AddToLibrary) saved else starred,
                        last?.name,
                        family.addLabel,
                        kept,
                        fixLabel = fixLabel,
                    )
                    when (action) {
                        SongAction.Play -> MenuRow(label, { app.play(songs); close() }, SoulColdIcons.Play)
                        SongAction.PlayNext -> MenuRow(label, { app.playNext(songs); close() }, SoulColdIcons.PlayNext)
                        SongAction.AddToQueue -> MenuRow(label, { app.addToQueue(songs); close() }, SoulColdIcons.AddToQueue)
                        SongAction.StartRadio -> MenuRow(label, { one?.let(app::startRadio); close() }, SoulColdIcons.Radio)
                        SongAction.DiscoveryRadio -> MenuRow(
                            label,
                            {
                                one?.let {
                                    app.startRadio(
                                        it,
                                        overridePercent = discoveryQuickStartPercent(app.settings.current.playback.radioDiscoveryPercent),
                                    )
                                }
                                close()
                            },
                            SoulColdIcons.Radio,
                        )
                        // Asks for the picked songs the library does not have,
                        // or for an account that saves, saves them (or takes
                        // them off Saved once every one is).
                        SongAction.AddToLibrary -> MenuRow(label, {
                            app.addOutside(outsideSongs)
                            close()
                        }, if (family.addLabel == null) SoulColdIcons.AddToLibrary else if (saved) SoulColdIcons.Liked else SoulColdIcons.Like)
                        SongAction.OutsideNote -> MenuRow(refusalNote(app.outsideMusic, family.add), {}, SoulColdIcons.Info, enabled = false)
                        // Keeps the songs on this computer, or lets them go.
                        SongAction.KeepOffline -> MenuRow(label, {
                            app.offline.keep(songs, !kept)
                            close()
                        }, if (kept) SoulColdIcons.Downloaded else SoulColdIcons.Download)
                        SongAction.RequestCopy -> MenuRow(label, {
                            close()
                            one?.let { askForCopy(popups, app, it.id, it.title) }
                        }, SoulColdIcons.Download, more = true)
                        SongAction.AddToLastPlaylist -> MenuRow(label, {
                            start = last
                            page = MenuPage.Playlists
                        }, SoulColdIcons.AddToPlaylist)
                        SongAction.AddToPlaylist -> MenuRow(label, { page = MenuPage.Playlists }, SoulColdIcons.AddToPlaylist, more = true)
                        SongAction.Favourite -> MenuRow(label, { app.setStarred(songs, !starred); close() }, if (starred) SoulColdIcons.Liked else SoulColdIcons.Like)
                        SongAction.Rate -> MenuRow(
                            label,
                            { page = MenuPage.Rate },
                            if ((rating ?: 0) > 0) SoulColdIcons.StarFilled else SoulColdIcons.Star,
                            more = true,
                            detail = rating?.let(::starsLabel),
                        )
                        // With several picked, how many of them it asks for.
                        SongAction.FindFlac -> MenuRow(
                            label,
                            { upgrades?.request(upgradable); close() },
                            SoulColdIcons.Lossless,
                            detail = if (songs.size > 1) "${upgradable.size}" else null,
                        )
                        SongAction.GoToAlbum -> MenuRow(label, { one?.albumId?.let { app.navigator.go(Page.Album(it)) }; close() }, SoulColdIcons.Album, enabled = !one?.albumId.isNullOrEmpty())
                        SongAction.GoToArtist -> MenuRow(label, { one?.artistId?.let { app.navigator.go(Page.Artist(it, one.artist.orEmpty())) }; close() }, SoulColdIcons.Artist, enabled = !one?.artistId.isNullOrEmpty())
                        SongAction.ShowInFolder -> MenuRow(label, { one?.parent?.let { app.navigator.go(Page.Folder(it, "", focus = one.id)) }; close() }, SoulColdIcons.Folder)
                        SongAction.Details -> MenuRow(label, { app.showInfo(one); close() }, SoulColdIcons.Info)
                        SongAction.FixSong -> MenuRow(label, {
                            close()
                            if (one != null) {
                                val queueKey = (place as? SongPlace.Queue)?.keys?.singleOrNull()
                                val entryId = if (queueKey != null && app.player.state.value.current?.key == queueKey) queueKey.toString() else null
                                showSongFix(app, one, entryId = entryId, outsideHint = outside)
                            }
                        }, fixIcon)
                        SongAction.FindSongs -> MenuRow(label, { one?.let(app::findSongs); close() }, SoulColdIcons.Search)
                        SongAction.EditTags -> MenuRow(label, {
                            close()
                            one?.let { showEditTagsDialog(app, it) }
                        }, SoulColdIcons.Rename)
                        SongAction.FixCoverArt -> MenuRow(label, {
                            close()
                            one?.let(app::fixSongCover)
                        }, SoulColdIcons.Album)
                        SongAction.Move -> MenuRow(label, { page = MenuPage.Move }, SoulColdIcons.Sort, more = true)
                        SongAction.RemoveFromPlaylist -> MenuRow(label, {
                            (place as? SongPlace.Playlist)?.let { app.removeFromPlaylist(it.id, it.positions) }
                            close()
                        }, SoulColdIcons.RemoveFromPlaylist, destructive = true)
                        SongAction.RemoveFromQueue -> MenuRow(label, {
                            (place as? SongPlace.Queue)?.let { app.removeFromQueue(it.keys) }
                            close()
                        }, SoulColdIcons.Close, destructive = true)
                        SongAction.RemoveFromMyLibrary -> MenuRow(label, {
                            close()
                            app.removeFromMyLibrary(songs)
                        }, SoulColdIcons.RemoveFromPlaylist, destructive = true, detail = if (songs.size > 1) "${songs.size}" else null)
                        SongAction.MoveToTrash -> MenuRow(label, {
                            close()
                            askToMoveToTrash(app, songs)
                        }, SoulColdIcons.Delete, destructive = true, detail = if (songs.size > 1) "${songs.size}" else null)
                        SongAction.DeleteFromDisk -> MenuRow(label, {
                            close()
                            askToDelete(app, songs)
                        }, SoulColdIcons.Delete, destructive = true, detail = if (songs.size > 1) "${songs.size}" else null)
                    }
                }
            }
        }
        MenuPage.Playlists -> PlaylistChooser(app, { songs }, close, start = start, forFind = app.playlistSongs && songs.any { it.isExternal }) {
            start = null
            page = MenuPage.Main
        }
        MenuPage.Rate -> RateMenu(sharedRating(songs.map(app::ratingOf)), { app.setRating(songs, it); close() }) { page = MenuPage.Main }
        MenuPage.Move -> if (inPlaylist != null) MoveMenu(app, inPlaylist, close) { page = MenuPage.Main }
    }
}

// Moving picked songs within the listener's own playlist: to the top, up
// one, down one, or to the bottom. A move that would change nothing is dim.
@Composable
private fun ColumnScope.MoveMenu(app: AppState, place: SongPlace.Playlist, close: () -> Unit, back: () -> Unit) {
    val count = app.playlistView(place.id)?.entry?.size ?: app.playlists.firstOrNull { it.id == place.id }?.songCount ?: 0
    MenuBack("Move", back)
    PlaylistMove.entries.forEach { move ->
        val icon = when (move) {
            PlaylistMove.Top, PlaylistMove.Up -> SoulColdIcons.Ascending
            PlaylistMove.Down, PlaylistMove.Bottom -> SoulColdIcons.Descending
        }
        MenuRow(move.label, { app.moveInPlaylist(place.id, place.positions, move); close() }, icon, enabled = movesAnything(move, count, place.positions))
    }
}

// Five rows of stars, most first, then none; the rating the songs share is
// ticked. The SoulCold server can act on a rating when its admin has set that
// up, just as it does for the phone's.
@Composable
private fun ColumnScope.RateMenu(current: Int?, rate: (Int) -> Unit, back: () -> Unit) {
    MenuBack("Rating", back)
    for (stars in 5 downTo 1) {
        MenuRow(starsLabel(stars)!!, { rate(stars) }, leading = { Stars(stars) }, selected = current == stars)
    }
    MenuSeparator()
    MenuRow("No rating", { rate(0) }, leading = { Stars(0) }, selected = current == 0)
}

// A rating as five stars, `lit` of them filled.
@Composable
private fun Stars(lit: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.Xxs), verticalAlignment = Alignment.CenterVertically) {
        for (star in 1..5) {
            val on = star <= lit
            Glyph(if (on) SoulColdIcons.StarFilled else SoulColdIcons.Star, size = IconSize.Inline, tint = if (on) SoulColdColors.Highlight else SoulColdColors.TextMuted)
        }
    }
}

// The rows a collection's menu shares: play, shuffle, queue it, add it to
// a playlist. The songs are read only once a row is picked.
@Composable
private fun CollectionRow(
    app: AppState,
    action: CollectionAction,
    songs: suspend () -> List<Song>,
    close: () -> Unit,
    choose: () -> Unit,
) {
    fun withSongs(use: (List<Song>) -> Unit) {
        close()
        app.scope.launch {
            val read = try {
                songs()
            } catch (e: SubsonicException) {
                emptyList()
            }
            if (read.isNotEmpty()) use(read)
        }
    }
    when (action) {
        CollectionAction.Play -> MenuRow("Play", { withSongs { app.play(it) } }, SoulColdIcons.Play)
        CollectionAction.Shuffle -> MenuRow("Shuffle", { withSongs { app.play(it, shuffle = true) } }, SoulColdIcons.Shuffle)
        CollectionAction.PlayNext -> MenuRow("Play next", { withSongs { app.playNext(it) } }, SoulColdIcons.PlayNext)
        CollectionAction.AddToQueue -> MenuRow("Add to queue", { withSongs { app.addToQueue(it) } }, SoulColdIcons.AddToQueue)
        CollectionAction.AddToPlaylist -> MenuRow("Add to playlist", choose, SoulColdIcons.AddToPlaylist, more = true)
        else -> Unit
    }
}

// The songs among `songs` a FLAC could replace: library files of a kind
// that loses detail, not files opened from this computer, and not already
// being looked for.
private fun upgradableOf(songs: List<Song>, upgrades: UpgradeModel): List<Song> {
    val pending = upgrades.pending
    return songs.filter { isUpgradable(it) && !isOpenedFile(it.id) && it.id !in pending }
}

// The menu for an album card: play it, start a radio from it, keep it, and
// on an SoulCold server that can, look for FLACs of the songs that lose detail.
@Composable
fun ColumnScope.AlbumMenu(app: AppState, album: Album, close: () -> Unit, outside: Boolean = false) {
    var choosing by remember { mutableStateOf(false) }
    val songs: suspend () -> List<Song> = { app.albumSongs(album.id) }
    if (choosing) {
        PlaylistChooser(app, songs, close, forFind = outside && app.playlistSongs) { choosing = false }
        return
    }
    MenuTitle(album.name)
    val jumpList = app.jumpList
    val upgrades = app.upgrades
    val library = app.library?.index
    val offlineAllowed = app.connection?.family != true || offlineCopiesAllowed(app.family.me)
    val albumSongs = remember(album.id, library, outside) {
        if (!outside && library != null) library.songs.filter { it.albumId == album.id } else emptyList()
    }
    // Counted from the library as read, so the row knows its number before
    // anything is asked of the server.
    val lossy = remember(album.id, library, upgrades?.canUpgrade, outside) {
        if (upgrades?.canUpgrade == true && !outside && library != null) upgradableOf(albumSongs, upgrades) else emptyList()
    }
    val canDiscoveryRadio = !app.libraryOnlyNow && app.connection != null
    albumMenuActions(
        outside,
        jumpList = jumpList != null,
        lossy = lossy.size,
        offline = offlineAllowed,
        discoveryRadio = canDiscoveryRadio,
    ).forEachIndexed { index, group ->
        if (index > 0) MenuSeparator()
        group.forEach { action ->
            when (action) {
                CollectionAction.StartRadio -> MenuRow("Start radio", { app.startAlbumRadio(album.id); close() }, SoulColdIcons.Radio)
                CollectionAction.DiscoveryRadio -> MenuRow(
                    "Discovery radio",
                    {
                        app.startAlbumRadio(
                            album.id,
                            overridePercent = discoveryQuickStartPercent(app.settings.current.playback.radioDiscoveryPercent),
                        )
                        close()
                    },
                    SoulColdIcons.Radio,
                )
                CollectionAction.KeepOffline -> {
                    val kept = albumSongs.isNotEmpty() && albumSongs.all { app.offline.isKeptByHand(it.id) }
                    MenuRow(
                        if (kept) "Remove offline copy" else "Keep offline",
                        {
                            close()
                            app.scope.launch {
                                val list = albumSongs.ifEmpty { songs() }.filter { !it.isExternal }
                                if (list.isNotEmpty()) app.offline.keep(list, !kept)
                            }
                        },
                        if (kept) SoulColdIcons.Downloaded else SoulColdIcons.Download,
                    )
                }
                CollectionAction.Favourite -> {
                    val starred = app.isAlbumStarred(album.id, album.starred)
                    MenuRow(if (starred) "Remove from favorites" else "Add to favorites", { app.setAlbumStarred(album.id, !starred); close() }, if (starred) SoulColdIcons.Liked else SoulColdIcons.Like)
                }
                CollectionAction.GoToArtist -> MenuRow("Go to artist", { album.artistId?.let { app.navigator.go(Page.Artist(it, album.artist)) }; close() }, SoulColdIcons.Artist, enabled = !album.artistId.isNullOrEmpty())
                CollectionAction.FindFlac -> MenuRow(findHigherQualityLabel(lossy.size), {
                    close()
                    if (upgrades != null) askToFindFlac(app, upgrades, album.name, lossy)
                }, SoulColdIcons.Lossless)
                CollectionAction.JumpList -> if (jumpList != null) {
                    val target = JumpTarget(JumpKind.Album, album.id, album.name, album.displayArtist ?: album.artist.ifBlank { null })
                    val pinned = jumpList.isPinned(target)
                    MenuRow(if (pinned) "Unpin from jump list" else "Pin to jump list", { jumpList.setPinned(target, !pinned); close() }, SoulColdIcons.Pin)
                }
                else -> CollectionRow(app, action, songs, close) { choosing = true }
            }
        }
    }
}

// Asks before an album's songs go to the server to be looked for, since it
// may be many downloads; each original stays until its FLAC passes.
private fun askToFindFlac(app: AppState, upgrades: UpgradeModel, name: String, songs: List<Song>) {
    app.popups.showCentred { close ->
        MenuTitle(name)
        PopupPadding {
            Txt(findHigherQualityQuestion(songs.size, upgrades.source), DesktopType.body, SoulColdColors.TextPrimary, maxLines = 6)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, "Cancel", close)
                GlazeCapsule(SoulColdIcons.Lossless, "Find higher quality", {
                    close()
                    upgrades.request(songs)
                }, lit = true)
            }
        }
    }
}

// The menu for an artist, on a card or their page: play everything they
// have, album by album, start a radio of songs like theirs, or keep them.
// `starred` is the heart the server sent with the artist.
@Composable
fun ColumnScope.ArtistMenu(app: AppState, id: String, name: String, starred: String?, close: () -> Unit, outside: Boolean = false) {
    MenuTitle(name)
    val canDiscoveryRadio = !app.libraryOnlyNow && app.connection != null
    artistMenuActions(outside, discoveryRadio = canDiscoveryRadio).forEachIndexed { index, group ->
        if (index > 0) MenuSeparator()
        group.forEach { action ->
            when (action) {
                CollectionAction.StartRadio -> MenuRow("Start radio", { app.startArtistRadio(id, name); close() }, SoulColdIcons.Radio)
                CollectionAction.DiscoveryRadio -> MenuRow(
                    "Discovery radio",
                    {
                        app.startArtistRadio(
                            id,
                            name,
                            overridePercent = discoveryQuickStartPercent(app.settings.current.playback.radioDiscoveryPercent),
                        )
                        close()
                    },
                    SoulColdIcons.Radio,
                )
                CollectionAction.Favourite -> {
                    val on = app.isArtistStarred(id, starred)
                    MenuRow(if (on) "Remove from favorites" else "Add to favorites", { app.setArtistStarred(id, !on); close() }, if (on) SoulColdIcons.Liked else SoulColdIcons.Like)
                }
                else -> CollectionRow(app, action, { app.artistSongs(id) }, close) {}
            }
        }
    }
}

// The menu for a playlist, in the sidebar, on its page or in a list: play
// it, pin it, file it in a folder, rename it in place, copy it, write it to
// a file, and for the listener's own, make it public or private or delete it
// (asked first, in the menu itself). A family playlist is renamed by anyone
// who can add to it (SoulCold answers for its maker) and deleted only by a family
// manager. An imported playlist's copy is never renamed or deleted here.
// `picked` are the playlists picked with it in the sidebar, which Move to
// folder moves together.
@Composable
fun ColumnScope.PlaylistMenu(app: AppState, playlist: Playlist, close: () -> Unit, picked: List<Playlist> = listOf(playlist)) {
    var deleting by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var name by remember(playlist.name) { mutableStateOf(playlist.name) }
    if (deleting) {
        ConfirmDelete(app, playlist, close) { deleting = false }
        return
    }
    if (moving) {
        MoveToFolderMenu(app, picked, close) { moving = false }
        return
    }
    MenuTitle(playlist.name)
    val access = app.access(playlist)
    val offlineAllowed = app.connection?.family != true || offlineCopiesAllowed(app.family.me)
    playlistMenuActions(
        empty = playlist.songCount == 0,
        owns = access.reorder,
        renames = access.rename || access.mayRename,
        visibility = access.visibility,
        deletes = access.delete,
        imported = playlist.octoImport,
        files = app.playlistFoldersOffered && PlaylistFolderTree.fileable(playlist.id) && !playlist.soulcoldUpkeep,
        offline = offlineAllowed,
    ).forEachIndexed { index, group ->
        if (index > 0) MenuSeparator()
        group.forEach { action ->
            when (action) {
                CollectionAction.Pin -> {
                    val pinned = app.isPinned(playlist.id)
                    MenuRow(if (pinned) "Unpin" else "Pin to the top", { app.setPinned(playlist.id, !pinned); close() }, SoulColdIcons.Pin)
                }
                CollectionAction.KeepOffline -> {
                    val kept = app.offline.isPlaylistKept(playlist.id)
                    MenuRow(
                        if (kept) "Remove offline copy" else "Keep offline",
                        { app.offline.keepPlaylist(playlist.id, !kept); close() },
                        if (kept) SoulColdIcons.Downloaded else SoulColdIcons.Download,
                    )
                }
                CollectionAction.MoveToFolder -> MenuRow(
                    PlaylistFolderWords.MOVE_TO_FOLDER,
                    { moving = true },
                    SoulColdIcons.PlaylistFolder,
                    more = true,
                    detail = if (picked.size > 1) "${picked.size}" else null,
                )
                CollectionAction.Rename -> if (renaming) {
                    val save = {
                        if (name.isNotBlank()) {
                            if (name.trim() != playlist.name) app.renamePlaylist(playlist.id, name)
                            close()
                        }
                    }
                    NameField(name, { name = it }, "Playlist name", "Save", save) { renaming = false }
                } else {
                    MenuRow("Rename", { renaming = true }, SoulColdIcons.Rename)
                }
                CollectionAction.Duplicate -> MenuRow("Duplicate", { app.duplicatePlaylist(playlist); close() }, SoulColdIcons.AddToPlaylist)
                CollectionAction.Export -> MenuRow("Export as M3U", {
                    close()
                    // After the menu has gone, since the file window holds the window's thread.
                    app.scope.launch { choosePlaylistFile(save = true, windows = app.os == DesktopOs.Windows, suggested = playlistFileName(playlist.name))?.let { app.exportPlaylist(playlist, it) } }
                }, SoulColdIcons.Download)
                CollectionAction.Public -> MenuRow(
                    if (playlist.public) "Make private" else "Make public",
                    { app.setPlaylistPublic(playlist.id, !playlist.public); close() },
                    SoulColdIcons.Share,
                )
                CollectionAction.Delete -> MenuRow("Delete", { deleting = true }, SoulColdIcons.Delete, destructive = true, more = true)
                else -> CollectionRow(app, action, { app.playlistSongs(playlist.id) }, close) {}
            }
        }
    }
}

// Asks before a playlist is deleted, in the menu that offered it. Its songs
// stay in the library.
@Composable
private fun ColumnScope.ConfirmDelete(app: AppState, playlist: Playlist, close: () -> Unit, cancel: () -> Unit) {
    Question("Delete \"${playlist.name}\"?", if (app.access(playlist).family) "It's deleted for everyone in the family. The songs stay in your library." else "It can't be undone. The songs stay in your library.")
    MenuRow("Delete", { app.deletePlaylist(playlist); close() }, SoulColdIcons.Delete, destructive = true)
    MenuRow("Cancel", cancel, SoulColdIcons.Close)
}

// A question a menu asks in place of its rows, with a quieter line under it.
@Composable
internal fun Question(words: String, detail: String? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.Xl, vertical = Space.M), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        Txt(words, SoulColdType.bodySmall, SoulColdColors.TextPrimary, maxLines = 3)
        if (detail != null) Txt(detail, SoulColdType.caption, SoulColdColors.TextMuted, maxLines = 3)
    }
}

// A name typed in place of a menu row, like a new playlist's or a new
// name for one: Enter or the button saves, Escape goes back to the row.
@Composable
internal fun NameField(value: String, onChange: (String) -> Unit, placeholder: String, action: String, save: () -> Unit, cancel: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focus.requestFocus() }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.L, vertical = Space.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
        GlassField(value, onChange, Modifier.weight(1f), placeholder = placeholder, focusRequester = focus, onSubmit = save, onEscape = cancel)
        GlazeCapsule(null, action, save, lit = true, enabled = value.isNotBlank())
    }
}

// Opens an artist's menu where the pointer is, for a card's right click:
// `MediaCard(..., onMenu = artistMenu(app, artist))`.
@Composable
fun artistMenu(app: AppState, artist: Artist, outside: Boolean = false): () -> Unit {
    val pointer = LocalPointer.current
    return { app.popups.showAt(pointer.point) { close -> ArtistMenu(app, artist.id, artist.name, artist.starred, close, outside) } }
}

// Opens a playlist's menu where the pointer is, for a row's right click:
// `Modifier.onRightClick(playlistMenu(app, playlist))`.
@Composable
fun playlistMenu(app: AppState, playlist: Playlist): () -> Unit {
    val pointer = LocalPointer.current
    return { app.popups.showAt(pointer.point) { close -> PlaylistMenu(app, playlist, close) } }
}

// Picks a playlist to add songs to, or makes a new one with them: the
// playlists added to lately first, then the rest the listener can add to.
// The songs are gathered only once a playlist is chosen. When some are on
// it already, the chooser turns into the question of what to add. With
// `start`, it adds to that playlist at once, as "Add to last playlist" does.
//
// The playlists come in their groups (PickerGroups): up to three added to
// lately, then those in no folder A to Z, then each folder's under its
// path, then SoulCold's library upkeep lists. For songs found online
// (`forFind`) the upkeep lists that refuse them are left out.
@Composable
fun ColumnScope.PlaylistChooser(app: AppState, songs: suspend () -> List<Song>, close: () -> Unit, start: Playlist? = null, forFind: Boolean = false, back: () -> Unit) {
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var asking by remember { mutableStateOf<AddQuestion?>(null) }
    // The playlist being checked, while the server is asked what it holds.
    var adding by remember { mutableStateOf(start) }
    suspend fun gathered(): List<Song> = try {
        songs()
    } catch (e: SubsonicException) {
        emptyList()
    }
    fun pick(playlist: Playlist) {
        adding = playlist
        app.scope.launch {
            val question = app.checkAdd(playlist, gathered())
            if (question == null) close() else asking = question
            adding = null
        }
    }
    LaunchedEffect(start) { start?.let(::pick) }
    asking?.let { question ->
        AddAgainMenu(app, question, close) { asking = null }
        return
    }
    MenuBack("Add to playlist", back)
    adding?.let {
        MenuRow("Adding to ${it.name}", {}, SoulColdIcons.AddToPlaylist, enabled = false)
        return
    }
    if (naming) {
        val create = {
            if (name.isNotBlank()) {
                close()
                app.scope.launch { app.newPlaylistWith(name, gathered()) }
            }
        }
        NameField(name, { name = it }, "Playlist name", "Create", create) { naming = false }
    } else {
        MenuRow("New playlist", { naming = true }, SoulColdIcons.AddToLibrary)
    }
    val recent = app.lastPlaylists().filterNot { it.octoImport }
    val addable = app.playlists.filter { app.access(it).add && !it.octoImport }
    val groups = PickerGroups.build(
        addable,
        id = { it.id },
        placeKey = { it.id },
        name = { it.name },
        upkeep = { it.soulcoldUpkeep },
        refusesFind = ::refusesFinds,
        recentIds = recent.map { it.id },
        tree = app.folderTree.takeIf { app.playlistFoldersOffered },
        forFind = forFind,
    )
    groups.forEach { group ->
        MenuSeparator()
        // A group's heading sits close to its own playlists, further from
        // the group above.
        group.title?.let {
            Txt(it, SoulColdType.label, SoulColdColors.TextSecondary, Modifier.padding(start = Space.Xl, end = Space.Xl, top = Space.L - Space.Xxs, bottom = Space.Xxs).semantics { heading() })
        }
        group.items.forEach { playlist ->
            MenuRow(playlist.name, { pick(playlist) }, detail = "${playlist.songCount}", leading = {
                PlaylistPicture(app, playlist, Modifier.size(FrameSize.MenuArt), Corner.ArtSShape)
            })
        }
    }
}

// Asks what to add when some of the songs are on the playlist already: only
// the new ones (when there are some), all of them anyway, or nothing. It is
// the chooser's own page, and the menu a drop on a playlist opens.
@Composable
fun ColumnScope.AddAgainMenu(app: AppState, question: AddQuestion, close: () -> Unit, back: (() -> Unit)? = null) {
    if (back != null) MenuBack(question.playlist.name, back)
    Question(question.words)
    if (question.plan.offersNewOnly) MenuRow(ADD_NEW_ONES, { app.addSongsToPlaylist(question.playlist, question.fresh); close() }, SoulColdIcons.AddToPlaylist)
    MenuRow(addAgainChoice(question.plan), { app.addSongsToPlaylist(question.playlist, question.all); close() }, SoulColdIcons.AddToPlaylist)
    MenuRow("Cancel", close, SoulColdIcons.Close)
}

// Adds songs dropped on a playlist: straight in when none are there yet,
// else the question opens where they were dropped. Only playlists the
// listener can add to take songs; a drop on another's says so in the notice line.
fun addDroppedSongs(app: AppState, playlist: Playlist, songs: List<Song>, at: IntOffset) =
    app.addToPlaylistChecked(playlist, songs) { question -> app.popups.showAt(at) { close -> AddAgainMenu(app, question, close) } }
