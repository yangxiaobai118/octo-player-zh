// Playing what Bring your music brought in: an imported list is a playlist on the server (its
// streaming playlist, where songs not on this server play from the web, else the playlist kept of
// it), read and played from a row's song, or opened as a playlist page. The account's family plan
// decides what a list offers, so the page reads it from here.
package app.soulcold.desktop.pages

import app.soulcold.desktop.AppState
import app.soulcold.desktop.addOutside
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.playlistSongs
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.ImportListSummary
import app.soulcold.subsonic.Song
import app.soulcold.subsonic.SubsonicException
import kotlinx.coroutines.launch

val AppState.importsMe: FamilyMe? get() = family.me.takeIf { connection?.family == true }

val ImportListSummary.playlistToPlay: String? get() = streamingPlaylistId ?: playlistId

fun List<ImportListSummary>.playableBiggest(): ImportListSummary? =
    filter { !it.gone && it.playlistToPlay != null }.maxByOrNull { it.total }

fun startOf(songs: List<Song>, songId: String?): Int =
    songId?.let { wanted -> songs.indexOfFirst { it.id == wanted } }?.takeIf { it >= 0 } ?: 0

fun AppState.playImportList(list: ImportListSummary, songId: String?) {
    val id = list.playlistToPlay ?: return
    scope.launch {
        val songs = try {
            playlistSongs(id)
        } catch (e: SubsonicException) {
            emptyList()
        }
        if (songs.isEmpty()) {
            passingNotice(SoulColdStrings.t("imports.desktop.nothing_to_play", "list" to list.name))
            return@launch
        }
        play(songs, startOf(songs, songId), source = list.name)
    }
}

fun AppState.openImportList(list: ImportListSummary) {
    val id = list.playlistToPlay ?: return
    navigator.go(Page.Playlist(id))
}

fun AppState.keepFromImport(list: ImportListSummary, songId: String, title: String, ask: Boolean) {
    val id = list.playlistToPlay ?: return
    scope.launch {
        val song = try {
            playlistSongs(id).firstOrNull { it.id == songId }
        } catch (e: SubsonicException) {
            null
        }
        when {
            song == null -> passingNotice(SoulColdStrings.t("imports.desktop.keep_unknown", "title" to title))
            ask -> askForCopy(popups, this@keepFromImport, song.id, song.title)
            else -> addOutside(song)
        }
    }
}
