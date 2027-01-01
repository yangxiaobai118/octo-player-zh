package app.soulcold.discovery

import app.soulcold.catalog.ArtworkRef
import app.soulcold.subsonic.Playlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MadeForYouTest {
    // Only the lists SoulCold marks, in kind order, each with its cover and how
    // many songs it holds.
    @Test
    fun theListsComeInKindOrderWithTheirSongCounts() {
        val playlists = listOf(
            Playlist("mine", "Road trip", songCount = 12),
            Playlist("og-deep", "Deep Cuts", songCount = 30, readonly = true, soulcoldList = "deepCuts"),
            Playlist("og-new", "New Releases", songCount = 24, coverArt = "og-new-cover", readonly = true, soulcoldList = "newReleases"),
            Playlist("og-re", "Rediscover", songCount = 50, readonly = true, soulcoldList = "rediscover"),
        )
        val lists = madeForYouLists(playlists, "src1")
        assertEquals(listOf("og-new", "og-re", "og-deep"), lists.map { it.id })
        assertEquals(listOf(24, 50, 30), lists.map { it.songCount })
        assertEquals(ArtworkRef.Server("src1", "og-new-cover").encode(), lists[0].artwork)
        assertEquals("a list without a cover is drawn from its id", ArtworkRef.Server("src1", "og-re").encode(), lists[1].artwork)
    }

    @Test
    fun likedSongsComesFirst() {
        val playlists = listOf(
            Playlist("og-new", "New Releases", readonly = true, soulcoldList = "newReleases"),
            Playlist("og-liked", "Liked Songs", readonly = true, soulcoldList = "liked"),
        )
        assertEquals(listOf("og-liked", "og-new"), madeForYouLists(playlists, "src1").map { it.id })
    }

    @Test
    fun aServerWithoutTheListsHasNone() {
        assertTrue(madeForYouLists(listOf(Playlist("a"), Playlist("b", readonly = true)), "src1").isEmpty())
    }
}
