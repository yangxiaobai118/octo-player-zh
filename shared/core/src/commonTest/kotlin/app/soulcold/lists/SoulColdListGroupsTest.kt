package app.soulcold.lists

import app.soulcold.home.HomeSection
import app.soulcold.home.MixShelves
import app.soulcold.home.mixGroup
import app.soulcold.subsonic.Playlist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SoulColdListGroupsTest {
    private val me = "ana"

    private fun soulcold(id: String, name: String, group: String? = null, list: String? = null, owner: String = me) =
        Playlist(id, name, owner = owner, readonly = true, octoGroup = group, soulcoldList = list)

    // 22 characters, as SoulCold's ids are.
    private fun id(prefix: String, n: Int) = prefix + n.toString().padStart(20, '0')

    @Test
    fun theServerSaysWhichKindEachListIs() {
        val lists = listOf(
            soulcold(id("og", 1), "Pop Mix", "genre"),
            soulcold(id("og", 2), "1990s Mix", "decade"),
            soulcold(id("og", 3), "1994 Mix", "year"),
            soulcold(id("og", 4), "Spain Mix", "country"),
            soulcold(id("og", 5), "Drake Mix", "artist"),
            soulcold(id("og", 6), "Top Pop", "chart"),
            soulcold(id("og", 7), "New Releases", "forYou", "newReleases"),
            soulcold(id("or", 8), "Your Radio", "station"),
            soulcold(id("og", 9), "Something new", "lyrics"),
        )
        assertEquals(
            listOf(
                SoulColdListGroup.Genres, SoulColdListGroup.Years, SoulColdListGroup.Years, SoulColdListGroup.Countries, SoulColdListGroup.Artists,
                SoulColdListGroup.Charts, SoulColdListGroup.ForYou, SoulColdListGroup.Stations, SoulColdListGroup.More,
            ),
            lists.map { soulcoldListGroup(it, me) },
        )
    }

    @Test
    fun likedSongsHasAPlaceOfItsOwn() {
        assertNull(soulcoldListGroup(soulcold(id("og", 1), "Liked Songs", "liked", "liked"), me))
        assertNull(soulcoldListGroup(soulcold(id("og", 1), "Liked Songs", list = "liked"), me))
    }

    @Test
    fun anOlderServerIsReadFromWhatItSends() {
        assertEquals(SoulColdListGroup.ForYou, soulcoldListGroup(soulcold(id("og", 1), "Deep Cuts", list = "deepCuts"), me))
        assertEquals(SoulColdListGroup.Stations, soulcoldListGroup(soulcold(id("or", 2), "Your Radio"), me))
        assertEquals(SoulColdListGroup.Years, soulcoldListGroup(soulcold(id("og", 3), "2010s Mix"), me))
        assertEquals(SoulColdListGroup.More, soulcoldListGroup(soulcold(id("og", 4), "Spain Mix"), me))
    }

    @Test
    fun otherPeoplesListsAndSmartPlaylistsAreNotSoulColds() {
        // Navidrome marks both read-only too.
        assertNull(soulcoldListGroup(soulcold(id("og", 1), "Pop Mix", "genre", owner = "ben"), me))
        assertNull(soulcoldListGroup(Playlist("5f3c-smart", "Top rated", owner = me, readonly = true), me))
        assertNull(soulcoldListGroup(Playlist(id("og", 7), "Deep Cuts Smart", owner = me, readonly = true, soulcoldSmart = true), me))
        assertNull(soulcoldListGroup(Playlist("5f3c-mine", "Road trip", owner = me), me))
        assertNull(soulcoldListGroup(soulcold("og-short", "Pop Mix"), me))
    }

    @Test
    fun aListWithNoOwnerCountsAsTheListeners() {
        assertEquals(SoulColdListGroup.Genres, soulcoldListGroup(soulcold(id("og", 1), "Pop Mix", "genre", owner = ""), me))
    }

    @Test
    fun theListenersOwnPlaylistIsNeverTakenForSoulColdsByItsId() {
        // Navidrome's own ids can have the shape of SoulCold's.
        val mine = Playlist(id("og", 7), "Road trip", owner = me)
        assertNull(soulcoldListGroup(mine, me))
        // A server that marks its lists is never guessed at.
        val unmarked = soulcold(id("og", 8), "Rock Mix")
        val marked = soulcold(id("og", 9), "Pop Mix", "genre")
        assertEquals(listOf(SoulColdListGroup.Genres), soulcoldListGroups(listOf(marked, unmarked, mine), me).map { it.first })
        assertEquals(listOf("Pop Mix"), soulcoldListGroups(listOf(marked, unmarked, mine), me).single().second.map { it.name })
    }

    @Test
    fun groupsComeInTheirOrderAndYearsRunNewestFirst() {
        val lists = listOf(
            soulcold(id("og", 1), "Rock Mix", "genre"),
            soulcold(id("og", 2), "1994 Mix", "year"),
            soulcold(id("og", 3), "2010s Mix", "decade"),
            soulcold(id("og", 4), "Funk Mix", "genre"),
            soulcold(id("og", 5), "2019 Mix", "year"),
            soulcold(id("og", 6), "1990s Mix", "decade"),
        )
        val groups = soulcoldListGroups(lists, me)
        assertEquals(listOf(SoulColdListGroup.Years, SoulColdListGroup.Genres), groups.map { it.first })
        assertEquals(listOf("2010s Mix", "1990s Mix", "2019 Mix", "1994 Mix"), groups[0].second.map { it.name })
        assertEquals(listOf("Funk Mix", "Rock Mix"), groups[1].second.map { it.name })
    }

    @Test
    fun eachShelfOfMixesShowsItsGroup() {
        assertEquals(
            listOf(HomeSection.YearMixes, HomeSection.GenreMixes, HomeSection.ArtistMixes, HomeSection.CountryMixes),
            MixShelves,
        )
        assertEquals(SoulColdListGroup.Countries, HomeSection.CountryMixes.mixGroup)
        assertNull(HomeSection.Stations.mixGroup)
    }
}
