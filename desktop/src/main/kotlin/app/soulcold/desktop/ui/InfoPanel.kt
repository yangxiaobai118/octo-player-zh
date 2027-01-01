package app.soulcold.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.soulcold.design.ControlHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import app.soulcold.design.motionScale
import app.soulcold.design.scrollbar
import app.soulcold.design.Corner
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.IconSize
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Separator
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.desktop.AppState
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.library.songFacts
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.player.outputSentence
import app.soulcold.desktop.player.songFormatWords
import app.soulcold.desktop.search.FetchPhase
import app.soulcold.desktop.songfix.ADMIN_ACTION_EDIT_TAGS
import app.soulcold.desktop.songfix.ADMIN_ACTION_FIX_COVER
import app.soulcold.desktop.songfix.ADMIN_ACTION_MOVE_TO_TRASH
import app.soulcold.desktop.songfix.fixSongCover
import app.soulcold.desktop.songfix.listsSongFix
import app.soulcold.desktop.songfix.offersSoulColdAdminLibraryActions
import app.soulcold.desktop.songfix.offersSongFixFor
import app.soulcold.songfix.SongFixWords
import app.soulcold.versions.StreamVersionWords
import app.soulcold.subsonic.Song
import kotlinx.coroutines.flow.MutableStateFlow

// The song's details: the one playing, or one picked with Song details,
// with a way back to the one playing. Its cover and names (as links), how
// it is playing now, then everything the server says about it, in the
// phone's words. The words can be selected and copied.
@Composable
fun InfoPanel(app: AppState, modifier: Modifier = Modifier) {
    val state by app.player.state.collectAsState()
    val playing = state.current?.song
    val picked = app.infoSong?.takeIf { it.id != playing?.id }
    val song = picked ?: playing
    if (song == null) {
        Txt("Nothing is playing. Right-click any song and pick Song details to see it here.", DesktopType.body, SoulColdColors.TextMuted, modifier.padding(Space.Xl), maxLines = 4)
        return
    }
    val server = app.connection?.server?.let { saved ->
        saved.serverType?.replaceFirstChar { it.uppercase() }?.let { "Your server ($it)" } ?: "Your server"
    }
    // A song found online is not on the server: its facts say how it
    // streams, and the head offers to add it to the library.
    val outside = isOutside(app, song)
    val facts = songFacts(song, server, outside = outside, opened = state.format?.song?.takeIf { picked == null })
    val list = rememberLazyListState()
    LazyColumn(modifier.scrollbar(list), list, contentPadding = PaddingValues(start = Space.L, end = Space.L, top = Space.M, bottom = Space.Xl)) {
        if (picked != null) {
            item(key = "back") {
                Row(Modifier.fillMaxWidth().padding(bottom = Space.M), verticalAlignment = Alignment.CenterVertically) {
                    Txt("Not the song playing", DesktopType.meta, SoulColdColors.TextMuted, Modifier.weight(1f))
                    if (playing != null) TextAction("Show the song playing", { app.infoSong = null })
                }
            }
        }
        item(key = "head") { Head(app, song, outside) }
        if (picked == null) {
            item(key = "now") {
                Column(Modifier.padding(vertical = Space.M), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
                    songFormatWords(state.format)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 2) }
                    outputSentence(state.format, state.playingOn?.name)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 3) }
                }
                Separator()
            }
        }
        val canFix = app.offersSongFixFor(song, outsideHint = outside)
        val canAdmin = app.offersSoulColdAdminLibraryActions(song, outsideHint = outside)
        if (canFix || canAdmin) {
            item(key = "actions") {
                Column(Modifier.fillMaxWidth().padding(vertical = Space.S), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
                    if (canFix) {
                        val fixLabel = if (app.listsSongFix) SongFixWords.MENU_ROW else StreamVersionWords.MENU_ROW
                        val fixIcon = if (app.listsSongFix) SoulColdIcons.Wrench else SoulColdIcons.LeftRight
                        val fixEntryId = if (picked == null) state.current?.key?.toString() else null
                        TextAction(
                            fixLabel,
                            { showSongFix(app, song, entryId = fixEntryId, outsideHint = outside) },
                            icon = fixIcon,
                        )
                    }
                    if (canAdmin) {
                        if (canFix) Separator(Modifier.padding(vertical = Space.Xs))
                        Txt("Library", DesktopType.label, SoulColdColors.TextMuted, Modifier.padding(horizontal = Space.L, vertical = Space.Xxs))
                        TextAction(ADMIN_ACTION_EDIT_TAGS, { showEditTagsDialog(app, song) }, icon = SoulColdIcons.Rename)
                        TextAction(ADMIN_ACTION_FIX_COVER, { app.fixSongCover(song) }, icon = SoulColdIcons.Album)
                        TextAction(
                            ADMIN_ACTION_MOVE_TO_TRASH,
                            { askToMoveToTrash(app, listOf(song)) },
                            icon = SoulColdIcons.Delete,
                            tint = SoulColdColors.Destructive,
                        )
                    }
                }
                Separator()
            }
        }
        items(facts, key = { it.label }) { fact ->
            Row(Modifier.fillMaxWidth().padding(vertical = Space.S), horizontalArrangement = Arrangement.spacedBy(Space.L)) {
                Txt(fact.label, DesktopType.meta, SoulColdColors.TextMuted, Modifier.width(FactLabelWidth))
                SelectionContainer(Modifier.weight(1f)) {
                    Txt(fact.value, DesktopType.table, SoulColdColors.TextPrimary, maxLines = 6)
                }
            }
        }
    }
}

private val FactLabelWidth = Space.Wide * 2 + Space.Xl

// The cover and the names, each name opening its page. A song found online
// says it is not in the library, beside the "+" that adds it.
@Composable
private fun Head(app: AppState, song: Song, outside: Boolean) {
    Row(Modifier.fillMaxWidth().padding(bottom = Space.M), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
        Cover(song.coverArt, Modifier.size(FrameSize.PlayerCover + Space.Section), shape = Corner.ArtMShape, placeholder = SoulColdIcons.Songs, retry = true, side = FrameSize.PlayerCover + Space.Section)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            MarkedTitle(song, DesktopType.emphasis) { Txt(song.title, DesktopType.emphasis, modifier = it, maxLines = 2) }
            LinkText(song.displayArtist ?: song.artist.orEmpty(), song.artistId) { app.navigator.go(Page.Artist(it, song.artist.orEmpty())) }
            LinkText(song.album.orEmpty(), song.albumId) { app.navigator.go(Page.Album(it)) }
            val phases by remember(app.fetches) { app.fetches?.phases ?: MutableStateFlow(emptyMap()) }.collectAsState()
            val face = rememberSlotFace(song.id, phases[song.id] ?: FetchPhase.None, landed = true)
            // A library song has no such line, so once in, it fades out after the check.
            AnimatedVisibility(outside && face != SlotFace.Settled, exit = if (motionScale().still) ExitTransition.None else fadeOut(tween(300))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
                    Txt("Not in your library", DesktopType.meta, SoulColdColors.TextMuted)
                    FetchButton(app, song, ControlHeight.S, IconSize.Table, tint = SoulColdColors.TextSecondary)
                }
            }
        }
    }
}
