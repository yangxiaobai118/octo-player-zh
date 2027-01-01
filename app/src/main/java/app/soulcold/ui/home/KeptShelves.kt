package app.soulcold.ui.home

import android.content.Context
import app.soulcold.catalog.TrackEntity
import app.soulcold.discovery.Station
import app.soulcold.home.HomeShelfStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

// Home's server shelves as a server last gave them: its stations, the
// lists it made for the listener, the first songs of its chart and its
// mixes by group (SoulColdListGroup's name).
@Serializable
data class KeptShelves(
    val stations: List<Station> = emptyList(),
    val madeForYou: List<Station> = emptyList(),
    val charts: List<TrackEntity> = emptyList(),
    val mixes: Map<String, List<Station>> = emptyMap(),
)

// Where they are kept: one file per kept server, in the app's cache.
@Singleton
class KeptShelvesFiles @Inject constructor(@ApplicationContext context: Context) {
    val store = HomeShelfStore(File(context.cacheDir, "home"), KeptShelves.serializer())
}
