package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.soulcold.desktop.AppState
import app.soulcold.desktop.home.AlbumShelf
import app.soulcold.desktop.home.albumsOn
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.ui.PageLoadingLine
import app.soulcold.desktop.ui.LocalBottomRoom
import app.soulcold.desktop.ui.PageTitle
import app.soulcold.desktop.ui.ShelfCardWidth
import app.soulcold.desktop.ui.pagePadding
import app.soulcold.desktop.ui.rememberGridState
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.scrollbar
import androidx.compose.ui.Modifier
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Space
import app.soulcold.subsonic.Album
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Every album on one of Home's shelves, as a grid that fills the width,
// worked out from the library away from the window's thread.
@Composable
fun ShelfPage(app: AppState, visit: Visit, shelf: AlbumShelf) {
    val grid = rememberGridState(app.navigator, visit)
    WithLibrary(app) { index ->
        val albums by produceState<List<Album>?>(null, index, shelf) {
            value = withContext(Dispatchers.Default) { albumsOn(shelf, index, System.currentTimeMillis()) }
        }
        val shown = albums ?: return@WithLibrary PageLoadingLine()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = gridCardSide(maxWidth, ShelfCardWidth)
            LazyVerticalGrid(GridCells.Adaptive(ShelfCardWidth), Modifier.scrollbar(grid, LocalBottomRoom.current), state = grid, contentPadding = pagePadding(LocalBottomRoom.current)) {
                header { PageTitle(shelf.title, detail = if (shown.isEmpty()) null else "${if (shown.size == 1) "1 album" else "${shown.size} albums"}, ${shelf.detail}") }
                if (shown.isEmpty()) {
                    header {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.M)) {
                            NothingHere(shelf.emptyTitle, shelf.emptyDetail)
                            GlazeCapsule(SoulColdIcons.Album, "Browse albums", { app.navigator.go(Page.Albums) })
                        }
                    }
                }
                items(shown, key = { it.id }) { AlbumCard(app, it, pictureSide = side) }
            }
        }
    }
}
