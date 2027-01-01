package app.soulcold

import app.soulcold.catalog.CatalogDao
import app.soulcold.catalog.PlaylistSets
import app.soulcold.catalog.UserDao
import app.soulcold.playback.CarLibrary
import app.soulcold.playback.PlaylistStore
import app.soulcold.sort.SortSettings
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// What the car's tests on an emulator reach in the debug app: the catalog
// and the listener's lists, to fill a library of their own. Debug builds
// only.
@EntryPoint
@InstallIn(SingletonComponent::class)
interface CarTestEntry {
    fun catalog(): CatalogDao
    fun user(): UserDao
    fun car(): CarLibrary
    fun playlists(): PlaylistStore
    fun playlistSets(): PlaylistSets
    fun sorting(): SortSettings
}
