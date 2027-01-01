package app.soulcold.ui.menu

import app.soulcold.covers.playlistGlyph
import app.soulcold.ui.common.PlaylistArtwork
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import app.soulcold.catalog.PinKind
import app.soulcold.design.GlassPopup
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.PopupPager
import app.soulcold.favourites.PinKey
import app.soulcold.listening.FavouriteKind
import app.soulcold.ui.common.Artwork
import app.soulcold.ui.common.GlassMenuAction
import app.soulcold.ui.common.GlassMenuGroups
import app.soulcold.ui.common.GlassMenuHeader
import app.soulcold.ui.common.GlassMenuNote
import app.soulcold.ui.common.GlassMenuPage
import app.soulcold.ui.common.GlassMenuSeparator
import app.soulcold.ui.common.LocalHaze
import app.soulcold.ui.common.PopupNameForm
import app.soulcold.ui.common.albums
import app.soulcold.ui.common.rememberOpenedBeside
import app.soulcold.ui.common.songs
import app.soulcold.ui.nav.ArtistRoute
import app.soulcold.ui.playlist.ConfirmDelete
import app.soulcold.ui.playlist.PlaylistCover
import app.soulcold.data.AlbumUpgrade
import app.soulcold.ui.playlist.AddSource
import app.soulcold.ui.playlist.PlaylistPickerPage
import app.soulcold.ui.playlist.PlaylistSheetsViewModel
import app.soulcold.playlists.PlaylistFolderWords
import app.soulcold.ui.playlist.FolderMoveTarget
import app.soulcold.ui.playlist.MoveToFolderPage
import app.soulcold.ui.playlist.deletes
import app.soulcold.ui.playlist.fileable
import app.soulcold.ui.playlist.placeKey
import app.soulcold.ui.playlist.renames
import app.soulcold.ui.common.PopupQuestion
import app.soulcold.ui.upgrade.KEEPS_ORIGINAL
import app.soulcold.ui.upgrade.findHigherQualityAsk
import app.soulcold.ui.upgrade.findHigherQualityLabel
import dev.chrisbanes.haze.HazeState

// The menu for an album, an artist or a playlist, a glass card like the
// song menu's, beside the card or row held. Adding to a playlist, renaming
// and deleting open as its next pages. `onOpen` goes to a page.
@Composable
fun CollectionMenuHost(
    state: CollectionMenuState,
    onOpen: (NavKey) -> Unit,
    backdrop: HazeState = LocalHaze.current,
    vm: CollectionMenuViewModel = hiltViewModel(),
) {
    val open = state.target != null
    GlassPopup(
        visible = open,
        anchor = rememberOpenedBeside(open),
        onDismiss = state::close,
        backdrop = backdrop,
        title = "Menu",
        onBack = state.pages::back,
    ) {
        val target = state.last ?: return@GlassPopup
        val back: () -> Unit = { state.pages.back() }
        PopupPager(state.pages) { page, _ ->
            when (page) {
                CollectionPage.Actions -> when (target) {
                    is CollectionTarget.Album -> AlbumMenu(target, state, vm, onOpen)
                    is CollectionTarget.Artist -> ArtistMenu(target, state, vm)
                    is CollectionTarget.Playlist -> PlaylistMenu(target, state, vm)
                }
                // The songs are named by what they are, and walked a page at
                // a time once a playlist is picked.
                CollectionPage.AddToPlaylist -> PlaylistPickerPage(AddSource.Spec(vm.addSpecOf(target)), onBack = back, onDone = state::close)
                CollectionPage.MoveToFolder -> PlaylistMoveToFolder(target, vm, onBack = back, onDone = state::close)
                CollectionPage.Rename -> PlaylistRename(target, onBack = back, onDone = state::close)
                CollectionPage.Delete -> PlaylistDelete(target, vm, onBack = back, onDone = state::close)
                CollectionPage.FindFlac -> AlbumFindFlac(target, vm, onBack = back, onDone = state::close)
            }
        }
    }
}

@Composable
private fun AlbumMenu(target: CollectionTarget.Album, state: CollectionMenuState, vm: CollectionMenuViewModel, onOpen: (NavKey) -> Unit) {
    val album by remember(target) { vm.album(target.id) }.collectAsStateWithLifecycle(null)
    val canDownload by remember(target) { vm.canDownload(target.id) }.collectAsStateWithLifecycle(false)
    val changes by remember { vm.trackChanges }.collectAsStateWithLifecycle(Unit)
    val favourites by vm.favouriteAlbums.collectAsStateWithLifecycle()
    val pin = PinKey(PinKind.Album, target.id)
    // From the row as it stands, so the menu opens on the right choice.
    val spot by remember(target) { vm.spotOf(pin) }.collectAsStateWithLifecycle(pinSpot(vm.pinned.value, pin))
    val radio by vm.radio.collectAsStateWithLifecycle()
    val discoveryRadioAvailable by vm.discoveryRadioAvailable.collectAsStateWithLifecycle()
    val canUpgrade by vm.canUpgrade.collectAsStateWithLifecycle()
    // Read again when the album's songs change, as after a FLAC lands.
    val lossy by produceState(0, target, canUpgrade, changes) {
        value = if (canUpgrade) vm.upgradableInAlbum(target.id).count else 0
    }
    val shown = album ?: return
    val actions = albumActions(
        canDownload = canDownload,
        favourite = target.id in favourites,
        pin = spot,
        radio = radio,
        lossy = lossy,
        discoveryRadio = radio && discoveryRadioAvailable,
    )
    CollectionActionsPage(
        shown.title,
        shown.artist,
        { Artwork(shown.artwork, 40.dp, shape = RoundedCornerShape(6.dp)) },
        target,
        actions,
        state,
        vm,
        lossy = lossy,
    ) { action ->
        when (action) {
            CollectionAction.Download -> vm.downloadAlbum(target.id)
            CollectionAction.GoToArtist -> onOpen(ArtistRoute(shown.artistId))
            CollectionAction.StartRadio -> vm.startAlbumRadio(target.id)
            CollectionAction.DiscoveryRadio -> vm.startDiscoveryRadio(target)
            else -> favouriteOrPin(action, vm, FavouriteKind.Album, pin)
        }
    }
}

@Composable
private fun ArtistMenu(target: CollectionTarget.Artist, state: CollectionMenuState, vm: CollectionMenuViewModel) {
    val artist by remember(target) { vm.artist(target.id) }.collectAsStateWithLifecycle(null)
    val radio by vm.radio.collectAsStateWithLifecycle()
    val discoveryRadioAvailable by vm.discoveryRadioAvailable.collectAsStateWithLifecycle()
    val favourites by vm.favouriteArtists.collectAsStateWithLifecycle()
    val pin = PinKey(PinKind.Artist, target.id)
    val spot by remember(target) { vm.spotOf(pin) }.collectAsStateWithLifecycle(pinSpot(vm.pinned.value, pin))
    val shown = artist ?: return
    val actions = artistActions(
        radio = radio,
        favourite = target.id in favourites,
        pin = spot,
        discoveryRadio = radio && discoveryRadioAvailable,
    )
    CollectionActionsPage(shown.name, albums(shown.albumCount), { Artwork(shown.artwork, 40.dp, shape = CircleShape) }, target, actions, state, vm) { action ->
        when (action) {
            CollectionAction.StartRadio -> vm.startRadio(target.id)
            CollectionAction.DiscoveryRadio -> vm.startDiscoveryRadio(target)
            else -> favouriteOrPin(action, vm, FavouriteKind.Artist, pin)
        }
    }
}

@Composable
private fun PlaylistMenu(target: CollectionTarget.Playlist, state: CollectionMenuState, vm: CollectionMenuViewModel) {
    val playlist by remember(target) { vm.playlist(target.id) }.collectAsStateWithLifecycle(null)
    val pinned by vm.pinned.collectAsStateWithLifecycle()
    val shown = playlist ?: return
    val pin = PinKey(PinKind.Playlist, target.id)
    val foldersOn by vm.foldersOffered.collectAsStateWithLifecycle()
    val publicMap by vm.publicPlaylists.collectAsStateWithLifecycle()
    val canTogglePublic = !shown.family && !shown.octoImport && !shown.serverReadOnly && !shown.upkeep && shown.octoNotice == null
    val isPublic = if (canTogglePublic) shown.serverId?.let { publicMap[it] } else null
    // An imported playlist's copy is never renamed or deleted here; one that
    // can be filed moves to a folder while folders are offered.
    val actions = playlistActions(
        empty = shown.songCount == 0,
        pin = pinSpot(pinned, pin),
        renames = shown.renames,
        deletes = shown.deletes,
        moves = foldersOn && shown.fileable,
        isPublic = isPublic,
    )
    CollectionActionsPage(
        shown.name,
        songs(shown.songCount),
        {
            PlaylistArtwork(shown.id, shown.name, shown.covers, 40.dp, shape = RoundedCornerShape(6.dp), glyph = playlistGlyph(shown.octoNotice, null)) {
                PlaylistCover(shown.covers, 40.dp, shape = RoundedCornerShape(6.dp))
            }
        },
        target,
        actions,
        state,
        vm,
    ) { action ->
        when (action) {
            CollectionAction.Duplicate -> vm.duplicatePlaylist(target.id)
            CollectionAction.MakePublic -> shown.serverId?.let { vm.setPlaylistPublic(it, public = true) }
            CollectionAction.MakePrivate -> shown.serverId?.let { vm.setPlaylistPublic(it, public = false) }
            else -> favouriteOrPin(action, vm, null, pin)
        }
    }
}

// The favourite and pin choices, the same for every kind. `kind` is null
// for a playlist, which cannot be a favourite.
private fun favouriteOrPin(action: CollectionAction, vm: CollectionMenuViewModel, kind: FavouriteKind?, pin: PinKey) {
    when (action) {
        CollectionAction.AddToFavourites -> kind?.let { vm.setFavourite(it, pin.id, favourite = true) }
        CollectionAction.RemoveFromFavourites -> kind?.let { vm.setFavourite(it, pin.id, favourite = false) }
        CollectionAction.PinToHome -> vm.pin(pin)
        CollectionAction.Unpin -> vm.unpin(pin)
        CollectionAction.MoveToFront -> vm.moveToFront(pin)
        else -> Unit
    }
}

// The collection at the top, then its actions in their groups. Playing and
// queueing work the same for every kind; the next pages open in place;
// `other` does the rest. Every other choice closes the menu.
@Composable
private fun CollectionActionsPage(
    title: String,
    subtitle: String,
    picture: @Composable () -> Unit,
    target: CollectionTarget,
    actions: List<CollectionAction>,
    state: CollectionMenuState,
    vm: CollectionMenuViewModel,
    // How many songs Find higher quality would ask for, for its words.
    lossy: Int = 0,
    other: (CollectionAction) -> Unit,
) {
    GlassMenuPage(
        header = {
            GlassMenuHeader(title, subtitle, picture)
            GlassMenuSeparator()
        },
    ) {
        GlassMenuGroups(collectionMenuGroups(actions)) { action ->
            val (icon, label) = when (action) {
                CollectionAction.Play -> SoulColdIcons.Play to "Play"
                CollectionAction.Shuffle -> SoulColdIcons.Shuffle to "Shuffle"
                CollectionAction.PlayNext -> SoulColdIcons.PlayNext to "Play next"
                CollectionAction.AddToQueue -> SoulColdIcons.AddToQueue to "Add to queue"
                CollectionAction.AddToPlaylist -> SoulColdIcons.AddToPlaylist to "Add to playlist"
                CollectionAction.Download -> SoulColdIcons.Download to "Download"
                CollectionAction.FindFlac -> SoulColdIcons.Lossless to findHigherQualityLabel(lossy)
                CollectionAction.StartRadio -> SoulColdIcons.Radio to "Start radio"
                CollectionAction.DiscoveryRadio -> SoulColdIcons.Radio to "Discovery radio"
                CollectionAction.AddToFavourites -> SoulColdIcons.Like to "Add to favorites"
                CollectionAction.RemoveFromFavourites -> SoulColdIcons.Liked to "Remove from favorites"
                CollectionAction.PinToHome -> SoulColdIcons.Pin to "Pin to Home"
                CollectionAction.Unpin -> SoulColdIcons.Pin to "Unpin"
                CollectionAction.MoveToFront -> SoulColdIcons.Pin to "Move to front"
                CollectionAction.GoToArtist -> SoulColdIcons.Artist to "Go to artist"
                CollectionAction.Rename -> SoulColdIcons.Rename to "Rename"
                CollectionAction.MoveToFolder -> SoulColdIcons.PlaylistFolder to PlaylistFolderWords.MOVE_TO_FOLDER
                CollectionAction.Duplicate -> SoulColdIcons.AddToPlaylist to "Duplicate"
                CollectionAction.MakePublic -> SoulColdIcons.Share to "Make public"
                CollectionAction.MakePrivate -> SoulColdIcons.Share to "Make private"
                CollectionAction.Delete -> SoulColdIcons.Delete to "Delete"
            }
            val page = when (action) {
                CollectionAction.AddToPlaylist -> CollectionPage.AddToPlaylist
                CollectionAction.Rename -> CollectionPage.Rename
                CollectionAction.Delete -> CollectionPage.Delete
                CollectionAction.FindFlac -> CollectionPage.FindFlac
                CollectionAction.MoveToFolder -> CollectionPage.MoveToFolder
                else -> null
            }
            GlassMenuAction(icon, label, opensPage = page != null, destructive = action == CollectionAction.Delete, onClick = {
                if (page != null) {
                    state.pages.open(page)
                    return@GlassMenuAction
                }
                state.close()
                when (action) {
                    CollectionAction.Play -> vm.play(target, shuffle = false)
                    CollectionAction.Shuffle -> vm.play(target, shuffle = true)
                    CollectionAction.PlayNext -> vm.playNext(target)
                    CollectionAction.AddToQueue -> vm.addToQueue(target)
                    else -> other(action)
                }
            })
        }
    }
}

// Renaming a playlist, a page of its menu.
@Composable
private fun PlaylistRename(target: CollectionTarget, onBack: () -> Unit, onDone: () -> Unit, sheets: PlaylistSheetsViewModel = hiltViewModel()) {
    val playlist = target as? CollectionTarget.Playlist ?: return
    val playlists by sheets.playlists.collectAsStateWithLifecycle()
    val name = playlists.firstOrNull { it.id == playlist.id }?.name ?: return
    PopupNameForm("Rename playlist", "Playlist name", "Save", onBack = onBack, initial = name, onDone = { typed ->
        sheets.rename(playlist.id, typed)
        onDone()
    })
}

// Asking before an album's songs go to the server to be looked for, a page
// of its menu, since it may be many downloads.
@Composable
private fun AlbumFindFlac(target: CollectionTarget, vm: CollectionMenuViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val album = target as? CollectionTarget.Album ?: return
    val asks by produceState<AlbumUpgrade?>(null, album) { value = vm.upgradableInAlbum(album.id) }
    val source by vm.upgradeSource.collectAsStateWithLifecycle()
    val shown = asks
    when {
        shown == null -> GlassMenuPage { GlassMenuNote("Gathering the songs") }
        shown.count == 0 -> GlassMenuPage { GlassMenuNote("Every song here is being looked for already") }
        else -> PopupQuestion(findHigherQualityAsk(shown.count, source), KEEPS_ORIGINAL, "Find higher quality", onConfirm = {
            vm.findFlac(shown)
            onDone()
        }, onCancel = onBack)
    }
}

// Moving a playlist to a folder, a page of its menu.
@Composable
private fun PlaylistMoveToFolder(
    target: CollectionTarget,
    vm: CollectionMenuViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
    sheets: PlaylistSheetsViewModel = hiltViewModel(),
) {
    val playlist = target as? CollectionTarget.Playlist ?: return
    val shown by remember(playlist) { vm.playlist(playlist.id) }.collectAsStateWithLifecycle(null)
    val summary = shown ?: return
    MoveToFolderPage(FolderMoveTarget.Playlists(listOf(summary.placeKey), summary.name), onBack = onBack, onDone = onDone, vm = sheets)
}

// Asking before a playlist is deleted, a page of its menu.
@Composable
private fun PlaylistDelete(
    target: CollectionTarget,
    vm: CollectionMenuViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
    sheets: PlaylistSheetsViewModel = hiltViewModel(),
) {
    val playlist = target as? CollectionTarget.Playlist ?: return
    val shown by remember(playlist) { vm.playlist(playlist.id) }.collectAsStateWithLifecycle(null)
    val summary = shown ?: return
    ConfirmDelete(summary.name, summary.onServer, family = summary.family, onCancel = onBack) {
        sheets.delete(summary.id)
        onDone()
    }
}
