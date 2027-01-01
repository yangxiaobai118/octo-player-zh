package app.soulcold.livelists.today

import app.soulcold.catalog.PlayedTrack
import app.soulcold.catalog.TrackEntity
import app.soulcold.query.LibraryQuery
import app.soulcold.query.select
import app.soulcold.sort.TrackFields
import app.soulcold.sort.songListening

// A labeled pin: what livelists/LiveListSongs.kt picked at c2208eaa, given
// what it read whole (every song in library order, the liked ids and the
// played songs), frozen as the measure the walked lists must match. Never
// edited to follow the app.
fun pick(library: List<TrackEntity>, liked: List<String>, played: List<PlayedTrack>, query: LibraryQuery, now: Long): List<TrackEntity> =
    query.select(library, now, TrackFields(liked.toHashSet(), songListening(played)))
