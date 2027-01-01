package app.soulcold.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.soulcold.design.DesktopType
import app.soulcold.design.GlazeCapsule
import app.soulcold.desktop.pages.SheetTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.PopupPadding
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.desktop.AppState
import app.soulcold.desktop.deleteFromDisk
import app.soulcold.desktop.library.isOutsideSong
import app.soulcold.desktop.system.isOpenedFile
import app.soulcold.health.countText
import app.soulcold.health.deleteBody
import app.soulcold.health.deleteTitle
import app.soulcold.subsonic.Song

// Deleting songs from the server's disk, from any song menu: only songs
// the library holds on an SoulCold server that lets this user do it, and
// always asked first, in the middle of the window.

// Whether every picked song can be taken off the server's disk: none of
// them found online or opened from this computer.
fun canDeleteFromDisk(app: AppState, songs: List<Song>): Boolean =
    app.health.canDelete && songs.isNotEmpty() &&
        songs.none { isOpenedFile(it.id) || isOutsideSong(it, app.library?.index, canFetch = app.fetches != null) }

// Asks before songs leave the server's disk, then deletes them.
fun askToDelete(app: AppState, songs: List<Song>) {
    if (songs.isEmpty()) return
    val names = songs.singleOrNull()?.title ?: countText(songs.size, "song", "songs")
    val keepDays = app.health.actions?.keepDays ?: 0
    app.popups.showCentred { close ->
        SheetTitle(deleteTitle(songs.size))
        PopupPadding {
            Txt(deleteBody(names, keepDays), DesktopType.body, SoulColdColors.TextPrimary, maxLines = 8)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, "Cancel", close)
                GlazeCapsule(SoulColdIcons.Delete, "Delete", {
                    close()
                    app.deleteFromDisk(songs)
                }, lit = true)
            }
        }
    }
}
