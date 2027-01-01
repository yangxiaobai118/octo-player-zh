package app.soulcold.ambient

import androidx.navigation3.runtime.NavKey
import app.soulcold.ui.nav.AlbumRoute
import app.soulcold.ui.nav.AlbumsRoute
import app.soulcold.ui.nav.ArtistRoute
import app.soulcold.ui.nav.ArtistsRoute
import app.soulcold.ui.nav.ChartsRoute
import app.soulcold.ui.nav.DownloadsRoute
import app.soulcold.ui.nav.FamilyJoinRoute
import app.soulcold.ui.nav.FamilyRoute
import app.soulcold.ui.nav.EditConnectionRoute
import app.soulcold.ui.nav.FavouritesRoute
import app.soulcold.ui.nav.FoldersRoute
import app.soulcold.ui.nav.GenreRoute
import app.soulcold.ui.nav.GenresRoute
import app.soulcold.ui.nav.HomeRoute
import app.soulcold.ui.nav.HomeSectionsRoute
import app.soulcold.ui.nav.LibraryRoute
import app.soulcold.ui.nav.LikedRoute
import app.soulcold.ui.nav.SoulColdAdminRoute
import app.soulcold.ui.nav.ImportRoute
import app.soulcold.ui.nav.OnlineAlbumRoute
import app.soulcold.ui.nav.ServerListRoute
import app.soulcold.ui.nav.OnlineArtistRoute
import app.soulcold.ui.nav.PlaylistRoute
import app.soulcold.ui.nav.PlaylistsRoute
import app.soulcold.ui.nav.RadioStationsRoute
import app.soulcold.ui.nav.SearchRoute
import app.soulcold.ui.nav.SettingsPageRoute
import app.soulcold.ui.nav.SettingsRoute
import app.soulcold.ui.nav.SharesRoute
import app.soulcold.ui.nav.ServerFormRoute
import app.soulcold.ui.nav.SignInRoute
import app.soulcold.ui.nav.SongsRoute
import app.soulcold.ui.nav.CrashReportsRoute
import app.soulcold.ui.nav.SoundRoute

// Which colours a page glows with.
sealed interface AmbientSource {
    // None: the plain background.
    data object None : AmbientSource

    // The artwork of the song on now.
    data class Playing(val artwork: String?) : AmbientSource

    // The artwork of the album or artist the page shows.
    data class Page(val artwork: String) : AmbientSource
}

// The part of the app a page belongs to. Album, artist, playlist and genre
// pages are library pages wherever they were opened from. A page not listed
// here gets no glow, so a new page is plain until it is given an area.
fun areaOf(route: NavKey?): AmbientArea? = when (route) {
    HomeRoute, ChartsRoute, is ServerListRoute -> AmbientArea.Home
    SearchRoute -> AmbientArea.Search
    LibraryRoute, AlbumsRoute, ArtistsRoute, SongsRoute, GenresRoute, FoldersRoute,
    PlaylistsRoute, LikedRoute, DownloadsRoute, is FavouritesRoute,
    is AlbumRoute, is ArtistRoute, is OnlineAlbumRoute, is OnlineArtistRoute,
    is GenreRoute, is PlaylistRoute,
    -> AmbientArea.Library
    SettingsRoute, SoundRoute, SignInRoute, EditConnectionRoute, is ServerFormRoute, SoulColdAdminRoute, ImportRoute, FamilyRoute, is FamilyJoinRoute,
    SharesRoute, RadioStationsRoute, is SettingsPageRoute, HomeSectionsRoute, CrashReportsRoute,
    -> AmbientArea.Settings
    else -> null
}

// Pages that show one album or artist, and so have artwork of their own.
fun hasOwnArtwork(route: NavKey?): Boolean =
    route is AlbumRoute || route is ArtistRoute || route is OnlineAlbumRoute || route is OnlineArtistRoute

// What the page on top glows with. Settings not read yet count as off, so a
// glow the user turned off never flashes up at launch.
fun ambientSource(
    prefs: AmbientPrefs?,
    route: NavKey?,
    pageArtwork: String?,
    hasTrack: Boolean,
    playingArtwork: String?,
): AmbientSource {
    if (prefs == null) return AmbientSource.None
    val area = areaOf(route) ?: return AmbientSource.None
    if (!prefs.shows(area)) return AmbientSource.None
    if (prefs.pageArtwork && hasOwnArtwork(route) && pageArtwork != null) return AmbientSource.Page(pageArtwork)
    return if (hasTrack) AmbientSource.Playing(playingArtwork) else AmbientSource.None
}
