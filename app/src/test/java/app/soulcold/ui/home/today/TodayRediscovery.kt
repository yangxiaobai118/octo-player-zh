package app.soulcold.ui.home.today

import app.soulcold.catalog.AlbumEntity
import app.soulcold.catalog.PlayedTrack
import app.soulcold.home.AlbumListening
import app.soulcold.home.Rediscovery
import app.soulcold.home.rediscovery

// A labeled pin: today's Home rediscovery shelves, as ui/home/Rediscovery.kt
// had them at c2208eaa, over the shared shelf rules the desktop also uses,
// frozen as the measure. Never edited to follow the app.

// How many albums each rediscovery shelf holds.
private const val REDISCOVERY_SHELF = 20

// Each album's listening, for the shared rediscovery shelves, from the
// songs played here and on the server together.
fun albumListening(albums: List<AlbumEntity>, played: List<PlayedTrack>): (AlbumEntity) -> AlbumListening {
    val byAlbum = played.groupBy { it.track.albumId }
    val listening = albums.associate { album ->
        val songs = byAlbum[album.id].orEmpty().distinctBy { it.track.id }
        album.id to AlbumListening(
            id = album.id,
            songs = album.songCount,
            playedSongs = songs.count { it.plays > 0 },
            plays = songs.sumOf { it.plays.toLong() },
            lastPlayed = songs.maxOfOrNull { it.lastPlayedAt }?.takeIf { it > 0 },
            added = album.addedAt.takeIf { it > 0 },
        )
    }
    return { album -> listening.getValue(album.id) }
}

// Home's rediscovery shelves: not played in six months, never finished,
// never played. Worked out from the whole library, so run off the main thread.
fun homeRediscovery(albums: List<AlbumEntity>, played: List<PlayedTrack>, now: Long): Rediscovery<AlbumEntity> =
    rediscovery(albums, albumListening(albums, played), now, REDISCOVERY_SHELF)
