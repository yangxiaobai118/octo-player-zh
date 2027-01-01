package app.soulcold.playback

import app.soulcold.catalog.CatalogDatabase
import app.soulcold.catalog.CatalogMerge
import app.soulcold.catalog.LikedTrackEntity
import app.soulcold.catalog.TrackEntity
import app.soulcold.listening.NOW
import app.soulcold.listening.TotalsRig
import app.soulcold.player.PlayerPrefs
import app.soulcold.testing.testMerge
import kotlinx.coroutines.flow.flowOf

// A radio over a test library, its plays counted by a real totals rig.
internal class RadioRig(
    val db: CatalogDatabase,
    val merge: CatalogMerge = db.testMerge(null),
    page: Int = RADIO_PAGE,
    prefs: PlayerPrefs = PlayerPrefs(),
    owned: () -> Set<String> = { emptySet() },
) {
    val totals = TotalsRig(db, merge)
    var suggestions: List<TrackEntity> = emptyList()
    val radio = LibraryRadio(db, totals.totals, { _, _, _ -> suggestions }, flowOf(prefs), page, owned) { NOW }

    suspend fun started(): RadioRig = apply { totals.started() }
}

// A library song as the radio reads it.
internal fun radioTrack(
    id: String,
    sortKey: String = id,
    artist: String = "Artist",
    artistId: String = "ar",
    genre: String = "Rock",
    albumId: String = "al",
    year: Int? = 1995,
    rating: Int = 0,
    durationMs: Long = 200_000,
    title: String = "Title $id",
) = TrackEntity(
    id = id, sourceId = "device", nativeId = id, title = title, searchKey = sortKey, sortKey = sortKey,
    artist = artist, artistId = artistId, album = "Album $albumId", albumId = albumId, trackNo = null, discNo = null, year = year,
    durationMs = durationMs, addedAt = 0, mimeType = null, sizeBytes = null, artwork = null, uri = null,
    genre = genre, rating = rating,
)

internal suspend fun CatalogDatabase.putTracks(tracks: List<TrackEntity>) = tracks.chunked(500).forEach { dao().insertTracks(it) }

internal suspend fun CatalogDatabase.likeAll(ids: List<String>, at: Long = NOW) =
    ids.forEach { userDao().like(LikedTrackEntity(it, "", at)) }
