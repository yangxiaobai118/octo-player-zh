package app.soulcold.ui.menu

import app.soulcold.ui.menu.SongAction.AddToPlaylist
import app.soulcold.ui.menu.SongAction.AddToQueue
import app.soulcold.ui.menu.SongAction.Cast
import app.soulcold.ui.menu.SongAction.DeleteFromDisk
import app.soulcold.ui.menu.SongAction.DeleteFromPhone
import app.soulcold.ui.menu.SongAction.Download
import app.soulcold.ui.menu.SongAction.FindFlac
import app.soulcold.ui.menu.SongAction.GoToAlbum
import app.soulcold.ui.menu.SongAction.GoToArtist
import app.soulcold.ui.menu.SongAction.Info
import app.soulcold.ui.menu.SongAction.KeepOffline
import app.soulcold.ui.menu.SongAction.Like
import app.soulcold.ui.menu.SongAction.PlayNext
import app.soulcold.ui.menu.SongAction.Rate
import app.soulcold.ui.menu.SongAction.RemoveFromPlaylist
import app.soulcold.ui.menu.SongAction.Select
import app.soulcold.ui.menu.SongAction.SetAsSound
import app.soulcold.ui.menu.SongAction.Share
import app.soulcold.ui.menu.SongAction.ShareFile
import app.soulcold.ui.menu.SongAction.Sound
import app.soulcold.ui.menu.SongAction.StartRadio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuGroupsTest {
    @Test
    fun aLibrarySongGroupsPlayingKeepingGoingAndLooking() {
        assertEquals(
            listOf(
                listOf(PlayNext, AddToQueue, StartRadio),
                listOf(AddToPlaylist, Like, Rate),
                listOf(GoToAlbum, GoToArtist),
                listOf(Info),
            ),
            songMenuGroups(songActions(find = false, radio = true)),
        )
    }

    @Test
    fun whatTakesASongAwayComesLast() {
        val actions = songActions(
            find = false,
            radio = false,
            share = true,
            offline = true,
            place = MenuPlace(inPlaylist = true, selectable = true),
            phone = true,
        )
        assertEquals(
            listOf(
                listOf(PlayNext, AddToQueue),
                listOf(AddToPlaylist, Like, Rate, KeepOffline),
                listOf(GoToAlbum, GoToArtist),
                listOf(Share, ShareFile, SetAsSound, Info, Select),
                listOf(RemoveFromPlaylist, DeleteFromPhone),
            ),
            songMenuGroups(actions),
        )
    }

    @Test
    fun castAndSoundAreTheirOwnGroupAfterEverythingElse() {
        val groups = songMenuGroups(songActions(find = false, radio = false, phone = true, disk = true, place = MenuPlace(inPlayer = true)))
        assertEquals(listOf(Cast, Sound), groups.last())
        assertEquals(listOf(DeleteFromPhone, DeleteFromDisk), groups[groups.size - 2])
        // A found song's menu in the player ends the same way.
        assertEquals(
            listOf(listOf(PlayNext, AddToQueue), listOf(Download), listOf(Info), listOf(Cast, Sound)),
            songMenuGroups(songActions(find = true, radio = false, place = MenuPlace(inPlayer = true))),
        )
    }

    @Test
    fun aFoundSongHasNoEmptyGroups() {
        assertEquals(
            listOf(listOf(PlayNext, AddToQueue, StartRadio), listOf(Download), listOf(Info)),
            songMenuGroups(songActions(find = true, radio = true)),
        )
    }

    @Test
    fun tryAnotherVersionLooksIntoTheSongInThePlayer() {
        assertEquals(
            listOf(listOf(PlayNext, AddToQueue), listOf(Download), listOf(Info, SongAction.TryAnotherVersion), listOf(Cast, Sound)),
            songMenuGroups(songActions(find = true, radio = false, place = MenuPlace(inPlayer = true), streamVersions = true)),
        )
    }

    @Test
    fun everySongActionHasAGroupAndOnlyOne() {
        val all = SongAction.entries.toList()
        val grouped = songMenuGroups(all).flatten()
        assertEquals(all.size, grouped.size)
        assertEquals(all.toSet(), grouped.toSet())
    }

    @Test
    fun groupingKeepsOnlyWhatIsOffered() {
        assertEquals(listOf(listOf(Info)), songMenuGroups(listOf(Info)))
        assertTrue(songMenuGroups(emptyList()).isEmpty())
    }

    @Test
    fun aCollectionGroupsPlayingKeepingHomeAndGoing() {
        assertEquals(
            listOf(
                listOf(CollectionAction.Play, CollectionAction.Shuffle, CollectionAction.PlayNext, CollectionAction.AddToQueue),
                listOf(CollectionAction.AddToPlaylist, CollectionAction.AddToFavourites, CollectionAction.Download),
                listOf(CollectionAction.PinToHome),
                listOf(CollectionAction.GoToArtist),
            ),
            collectionMenuGroups(albumActions(canDownload = true)),
        )
    }

    @Test
    fun findInFlacIsAWayToKeepASong() {
        assertEquals(
            listOf(
                listOf(PlayNext, AddToQueue),
                listOf(AddToPlaylist, Like, Rate, KeepOffline, FindFlac),
                listOf(GoToAlbum, GoToArtist),
                listOf(Info),
            ),
            songMenuGroups(songActions(find = false, radio = false, offline = true, upgrade = true)),
        )
        // And an album's, after its download.
        assertEquals(
            listOf(CollectionAction.AddToPlaylist, CollectionAction.AddToFavourites, CollectionAction.Download, CollectionAction.FindFlac),
            collectionMenuGroups(albumActions(canDownload = true, lossy = 4))[1],
        )
    }

    @Test
    fun aPlaylistPutsRenameAndDeleteLast() {
        assertEquals(
            listOf(
                listOf(CollectionAction.Unpin),
                listOf(CollectionAction.Rename, CollectionAction.Duplicate, CollectionAction.Delete),
            ),
            collectionMenuGroups(playlistActions(empty = true, pin = PinSpot.First)),
        )
        assertEquals(
            listOf(CollectionAction.PinToHome, CollectionAction.Rename, CollectionAction.Duplicate, CollectionAction.MakePublic, CollectionAction.Delete),
            playlistActions(empty = true, isPublic = false),
        )
        assertEquals(
            listOf(CollectionAction.PinToHome, CollectionAction.Rename, CollectionAction.Duplicate, CollectionAction.MakePrivate, CollectionAction.Delete),
            playlistActions(empty = true, isPublic = true),
        )
    }

    @Test
    fun everyCollectionActionHasAGroupAndOnlyOne() {
        val all = CollectionAction.entries.toList()
        val grouped = collectionMenuGroups(all).flatten()
        assertEquals(all.size, grouped.size)
        assertEquals(all.toSet(), grouped.toSet())
    }
}
