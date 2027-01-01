package app.soulcold.desktop.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.onFocusChanged
import app.soulcold.design.LocalFocusVisibility
import app.soulcold.design.LocalKeyboardHere
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.soulcold.design.menuKey
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import app.soulcold.design.Corner
import app.soulcold.design.CutTxt
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.GlazeSelected
import app.soulcold.design.Glyph
import app.soulcold.design.MenuRow
import app.soulcold.design.MenuSeparator
import app.soulcold.playlists.PlaylistFolderWords
import app.soulcold.design.MenuTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.TooltipSide
import app.soulcold.design.RowHeight
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.deleteLiveList
import app.soulcold.desktop.duplicateLiveList
import app.soulcold.desktop.liveListSongs
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.renameLiveList
import app.soulcold.desktop.saveLiveListToServer
import app.soulcold.livelists.LiveList
import app.soulcold.livelists.liveListQueryFrom
import app.soulcold.query.LibraryQuery
import app.soulcold.query.QueryRule
import app.soulcold.sort.SortOrder
import app.soulcold.subsonic.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A live list's own mark, in place of a cover: the rules glyph lit in the
// key colour, on a faint wash of it, so a live list reads apart from a
// playlist's grey placeholder at a glance.
@Composable
fun LiveMark(size: Dp, modifier: Modifier = Modifier) {
    val key = LocalKeyColour.current
    Box(modifier.size(size).clip(Corner.ArtSShape).background(key.copy(alpha = MarkWash)), contentAlignment = Alignment.Center) {
        Glyph(SoulColdIcons.Filter, size = size * MarkGlyph, tint = key, exact = true)
    }
}

private const val MarkWash = 0.18f
private const val MarkGlyph = 0.62f

// A live list in the sidebar, among the playlists: its mark and name, the
// open one on the darker pill; right-click opens its menu. On the rail,
// the mark alone.
@Composable
fun LiveListRow(app: AppState, list: LiveList, selected: Boolean, rail: Boolean) {
    val pointer = LocalPointer.current
    var here by remember { mutableStateOf(false) }
    val keyboard = LocalFocusVisibility.current.keyboard
    val row: @Composable () -> Unit = {
        Box(
            Modifier
                .fillMaxWidth()
                .height(RowHeight.Nav + Space.Xs)
                .hoverLift(Corner.ControlShape, lifted = false)
                .onRightClick { app.popups.showAt(pointer.point) { close -> LiveListMenu(app, list, close) } }
                .onFocusChanged { here = it.isFocused }
                .menuKey { at -> app.popups.showUnder(at) { close -> LiveListMenu(app, list, close) } }
                .clickable(role = Role.Tab) { app.navigator.go(Page.LiveList(list.id)) }
                .semantics {
                    contentDescription = "${list.name}, live list"
                    this.selected = selected
                },
            contentAlignment = if (rail) Alignment.Center else Alignment.CenterStart,
        ) {
            if (selected) GlazeSelected(Modifier.matchParentSize(), Corner.ControlShape)
            Row(Modifier.padding(horizontal = if (rail) Space.None else Space.M), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M + Space.Xxs)) {
                LiveListPicture(app, list, Modifier.size(FrameSize.PlaylistCover), Corner.ArtSShape) { LiveMark(FrameSize.PlaylistCover) }
                CompositionLocalProvider(LocalKeyboardHere provides (here && keyboard)) { if (!rail) CutTxt(list.name, DesktopType.body, if (selected) SoulColdColors.TextPrimary else SoulColdColors.TextSecondary, Modifier.weight(1f)) }
            }
        }
    }
    if (rail) SoulColdTooltip("${list.name}, live list", side = TooltipSide.Right) { row() } else row()
}

// A live list's menu, in the sidebar and on its page: play it, change its
// rules or name, copy it, save what it holds now to the server as a
// playlist, or delete it (asked first, in the menu itself).
@Composable
fun ColumnScope.LiveListMenu(app: AppState, list: LiveList, close: () -> Unit, onEdit: (() -> Unit)? = null) {
    var deleting by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var name by remember(list.name) { mutableStateOf(list.name) }
    if (deleting) {
        Question("Delete \"${list.name}\"?", "It can't be undone. The songs stay in your library.")
        MenuRow("Delete", { app.deleteLiveList(list); close() }, SoulColdIcons.Delete, destructive = true)
        MenuRow("Cancel", { deleting = false }, SoulColdIcons.Close)
        return
    }
    // The songs it picks now, worked out off the window's thread.
    fun withSongs(use: (List<Song>) -> Unit) {
        close()
        app.scope.launch {
            val songs = withContext(Dispatchers.Default) { app.liveListSongs(list) }.orEmpty()
            if (songs.isEmpty()) app.notice = "\"${list.name}\" has no songs right now." else use(songs)
        }
    }
    MenuTitle(list.name)
    MenuRow("Play", { withSongs { app.play(it, source = list.name) } }, SoulColdIcons.Play)
    MenuRow("Shuffle", { withSongs { app.play(it, shuffle = true, source = list.name) } }, SoulColdIcons.Shuffle)
    MenuRow("Play next", { withSongs { app.playNext(it) } }, SoulColdIcons.PlayNext)
    MenuRow("Add to queue", { withSongs { app.addToQueue(it) } }, SoulColdIcons.AddToQueue)
    MenuSeparator()
    MenuRow("Edit rules", {
        close()
        if (onEdit != null) onEdit() else app.navigator.go(Page.LiveList(list.id, editing = true))
    }, SoulColdIcons.Filter)
    if (renaming) {
        val save = {
            if (name.isNotBlank()) {
                app.renameLiveList(list.id, name)
                close()
            }
        }
        NameField(name, { name = it }, "Live list name", "Save", save) { renaming = false }
    } else {
        MenuRow("Rename", { renaming = true }, SoulColdIcons.Rename)
    }
    MenuRow("Duplicate", { app.duplicateLiveList(list); close() }, SoulColdIcons.AddToPlaylist)
    MenuSeparator()
    // A snapshot on the server: an ordinary playlist of the songs it holds now.
    MenuRow("Save a copy as a playlist", { app.saveLiveListToServer(list); close() }, SoulColdIcons.Cloud)
    MenuSeparator()
    MenuRow("Delete", { deleting = true }, SoulColdIcons.Delete, destructive = true, more = true)
}

// Opens the live list editor with nothing picked yet.
fun newLiveList(app: AppState) {
    app.fullPlayer = false
    app.navigator.go(Page.NewLiveList())
}

// The sidebar's + : a new playlist, or a new live list.
fun showNewListMenu(app: AppState, at: IntOffset) {
    app.popups.showAt(at) { close ->
        MenuRow("New playlist", { close(); newPlaylist(app) }, SoulColdIcons.Playlists)
        // On a server that keeps the listener's playlist folders.
        if (app.playlistFoldersOffered) MenuRow(PlaylistFolderWords.NEW_FOLDER, { close(); newFolder(app, null) }, SoulColdIcons.PlaylistFolder)
        MenuRow("New live list", { close(); newLiveList(app) }, SoulColdIcons.Filter)
    }
}

// Opens the editor on a live list made from a page's filters: `page` is the
// page's own rule (a genre, Favourites), `order` the page's order.
fun saveAsLiveList(app: AppState, page: List<QueryRule>, filters: LibraryQuery, order: SortOrder?) {
    app.navigator.go(Page.NewLiveList(liveListQueryFrom(page, filters, order)))
}
