package app.soulcold.proof

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Reads that answer a whole table, a whole source or every song of a kind
// as one list. A declaration of one (`fun likedTracks()`) is not a call.
private val WHOLE_TABLE_CALLS = listOf(
    Regex("""\bcatalog\.(tracks|albums|artists|allTrackIds|trackPlaces)\(\)"""),
    Regex("""\bdao\(\)\.(tracks|albums|artists|allTrackIds|trackPlaces)\(\)"""),
    Regex("""\.likedIds\(\)"""),
    Regex("""\buser\.ratings\(\)"""),
    Regex("""\bsources\.(tracks|albums|artists)\("""),
    Regex("""\.starred\(\)"""),
    Regex("""\breadLibrary\("""),
    // Round 1b: plays, likes, playlists, downloads and the phone's tags.
    Regex("""(?<!fun )\bplayedTracks\(\)"""),
    Regex("""(?<!fun )\bserverPlayedTracks\(\)"""),
    Regex("""(?<!fun )\bplayedAlbums\(\)"""),
    Regex("""(?<!fun )\bserverPlayedAlbums\(\)"""),
    Regex("""\beveryTrack\b"""),
    Regex("""\beveryAlbum\b"""),
    Regex("""(?<!fun )\blikedTracks\(\)"""),
    Regex("""(?<!fun )\bplaylistEntries\(\)"""),
    Regex("""(?<!fun )\ballFlow\(\)"""),
    Regex("""\bdao\.all\(\)"""),
    Regex("""(?<!fun )\bfileTags\(\)"""),
    Regex("""(?<!fun )\breplaceSource\("""),
    Regex("""(?<!fun )\bplaylistItems\("""),
    Regex("""(?<!fun )\bplaylistTrackIds\("""),
    Regex("""\b(catalog|dao)\.albums\(\)"""),
    Regex("""\.byTrack\b"""),
    Regex("""\.done\.value\b"""),
    // Every downloaded song and every liked song, each as one set.
    Regex("""\b(downloads|offline)\.done\b"""),
    Regex("""\blikes\.liked\b"""),
    Regex("""\b(store|listening)\.sent\b"""),
    // A server playlist read whole.
    Regex("""\bclient(\(\))?\.playlist\("""),
    // Every played song or album, every sorted song and every download row,
    // each as one list.
    Regex("""\bhistory\.(tracks|albums)\b"""),
    Regex("""\bsorted\.songs\("""),
    Regex("""\boffline\.rows\b"""),
    // A live list's songs, or the server's saved queue, taken whole.
    Regex("""\bliveSongs\.now\("""),
    Regex("""\bserverQueue\.take\("""),
    // A server folder's level decoded whole.
    Regex("""\.indexes\(\)"""),
    Regex("""\.musicDirectory\("""),
)

// Song reads of one album, one artist or one playlist: song-sized when one
// album holds the library ("Unknown album"). A file may call one only where
// GUARDED_CALLS lists it, inside a function that compares the album's size
// against WHOLE_ALBUM_MAX; anywhere else it is a whole read.
private val PER_LIST_CALLS = listOf(
    Regex("""(?<!fun )\balbumTracks\("""),
    Regex("""(?<!fun )\balbumTrackIds\("""),
    Regex("""(?<!fun )\bartistTracks\("""),
    Regex("""(?<!fun )\bplaylistTracks\("""),
    // The server's listing of a library album, decoded whole.
    Regex("""\bdiscovery\.libraryAlbum\("""),
)

// Where a per-list read is allowed, as (file, the call), each behind its
// size check: the album page's own small path.
private val GUARDED_CALLS = listOf(
    "app/soulcold/ui/album/AlbumScreen.kt" to Regex("""(?<!fun )\balbumTracks\("""),
    "app/soulcold/ui/album/AlbumScreen.kt" to Regex("""\bdiscovery\.libraryAlbum\("""),
)

// Files round 1a made streaming: none of them may call one.
private val STREAMING = setOf(
    "app/soulcold/catalog/CatalogMerge.kt",
    "app/soulcold/catalog/CatalogMerger.kt",
    "app/soulcold/server/ServerSync.kt",
    "app/soulcold/server/StagedCopy.kt",
    "app/soulcold/listening/ListeningSync.kt",
    "app/soulcold/listening/FavouriteSync.kt",
    "app/soulcold/listening/ListeningStore.kt",
    // Round 1b, Part A: the play totals and their readers.
    "app/soulcold/catalog/StableRead.kt",
    "app/soulcold/listening/History.kt",
    "app/soulcold/listening/PlayShelves.kt",
    "app/soulcold/listening/PlayTotals.kt",
    "app/soulcold/listening/PlayTotalsDao.kt",
    "app/soulcold/listening/PlayWalk.kt",
    "app/soulcold/listening/TotalsHolds.kt",
    "app/soulcold/ui/history/HistoryScreen.kt",
    "app/soulcold/ui/home/HomeScreen.kt",
    "app/soulcold/ui/home/HomeViewModel.kt",
    // Parts B and C: likes, download marks and lookups, playlist summaries.
    "app/soulcold/favourites/PinStore.kt",
    "app/soulcold/offline/OfflineMarks.kt",
    "app/soulcold/playback/PlaylistStore.kt",
    "app/soulcold/playback/PlaylistSummaries.kt",
    "app/soulcold/player/LivePlayerViewModel.kt",
    "app/soulcold/ui/common/Items.kt",
    "app/soulcold/ui/common/Marks.kt",
    "app/soulcold/ui/menu/SongInfo.kt",
    // Part D: the rules walk, and every walk of the download table.
    "app/soulcold/offline/OfflineRules.kt",
    // Part E: the phone scan.
    "app/soulcold/device/DeviceLibrary.kt",
    "app/soulcold/device/PhoneScan.kt",
    "app/soulcold/device/PhoneScanDao.kt",
    // Part F: playlist sync and the playlists' item sets.
    "app/soulcold/catalog/PlaylistSets.kt",
    "app/soulcold/catalog/PlaylistWorkDao.kt",
    "app/soulcold/data/Drains.kt",
    "app/soulcold/playlists/PlaylistReads.kt",
    "app/soulcold/playlists/PlaylistSteps.kt",
    "app/soulcold/playlists/PlaylistSync.kt",
    "app/soulcold/playlists/PlaylistWalks.kt",
    // G2: every paged list, its loaders, selection and the album routes.
    "app/soulcold/catalog/ListsDao.kt",
    "app/soulcold/catalog/PlaylistEdits.kt",
    "app/soulcold/catalog/UserDao.kt",
    "app/soulcold/data/Upgrades.kt",
    "app/soulcold/discovery/AlbumHighlight.kt",
    "app/soulcold/server/ServerControls.kt",
    "app/soulcold/sort/SortedLibrary.kt",
    "app/soulcold/ui/album/AlbumCopies.kt",
    "app/soulcold/ui/album/AlbumDiscs.kt",
    "app/soulcold/ui/album/AlbumDownload.kt",
    "app/soulcold/ui/album/AlbumScreen.kt",
    "app/soulcold/ui/album/AlbumShare.kt",
    "app/soulcold/ui/artist/ArtistScreen.kt",
    "app/soulcold/ui/common/Selection.kt",
    "app/soulcold/ui/common/SelectionBar.kt",
    "app/soulcold/ui/favourites/FavouritesScreen.kt",
    "app/soulcold/ui/folders/FoldersScreen.kt",
    "app/soulcold/ui/folders/FoldersViewModel.kt",
    "app/soulcold/ui/genre/GenreScreen.kt",
    "app/soulcold/ui/library/LibraryScreen.kt",
    "app/soulcold/ui/library/LibraryViewModel.kt",
    "app/soulcold/ui/menu/CollectionMenuPopup.kt",
    "app/soulcold/ui/offline/DownloadsScreen.kt",
    "app/soulcold/ui/paging/AlbumLoaders.kt",
    "app/soulcold/ui/paging/ArtistLoaders.kt",
    "app/soulcold/ui/paging/DownloadsLoader.kt",
    "app/soulcold/ui/paging/FilteredLoader.kt",
    "app/soulcold/ui/paging/FolderLoaders.kt",
    "app/soulcold/ui/paging/HiddenRows.kt",
    "app/soulcold/ui/paging/LetterRanges.kt",
    "app/soulcold/ui/paging/ListHandle.kt",
    "app/soulcold/ui/paging/ListLoader.kt",
    "app/soulcold/ui/paging/ListLoaders.kt",
    "app/soulcold/ui/paging/ListPaging.kt",
    "app/soulcold/ui/paging/PagedRows.kt",
    "app/soulcold/ui/paging/Parts.kt",
    "app/soulcold/ui/paging/PlaylistLoader.kt",
    "app/soulcold/ui/paging/SearchLoader.kt",
    "app/soulcold/ui/paging/SongLoaders.kt",
    "app/soulcold/ui/paging/SortCopy.kt",
    "app/soulcold/ui/playlist/AddSources.kt",
    "app/soulcold/ui/playlist/KeepDownloaded.kt",
    "app/soulcold/ui/playlist/PlaylistScreen.kt",
    "app/soulcold/ui/playlist/PlaylistSheets.kt",
    "app/soulcold/ui/search/SearchViewModel.kt",
    // G4: the radio's pool and seeds, live lists, Library health and the
    // matching of files.
    "app/soulcold/playback/LibraryRadio.kt",
    "app/soulcold/playback/RadioSeeds.kt",
    "app/soulcold/catalog/ReaderSql.kt",
    "app/soulcold/catalog/ReaderDao.kt",
    "app/soulcold/livelists/LivePicks.kt",
    "app/soulcold/livelists/LiveLoader.kt",
    "app/soulcold/livelists/LiveOrderKey.kt",
    "app/soulcold/ui/library/health/HealthBuild.kt",
    "app/soulcold/ui/library/health/HealthLoader.kt",
    "app/soulcold/ui/library/health/HealthRecheck.kt",
    "app/soulcold/playlists/MatchJob.kt",
    // The queue: Room holds it whole and the player a window of it.
    "app/soulcold/catalog/QueueDao.kt",
    "app/soulcold/output/OutputSwitch.kt",
    "app/soulcold/playback/AlbumListLoader.kt",
    "app/soulcold/playback/SoulColdPlaybackService.kt",
    "app/soulcold/playback/PlaybackConnection.kt",
    "app/soulcold/playback/QueueBuild.kt",
    "app/soulcold/playback/QueueCommands.kt",
    "app/soulcold/playback/QueueEdits.kt",
    "app/soulcold/playback/QueueEditor.kt",
    "app/soulcold/playback/QueueFill.kt",
    "app/soulcold/playback/QueueKeys.kt",
    "app/soulcold/playback/QueueStarts.kt",
    "app/soulcold/playback/QueueStore.kt",
    "app/soulcold/playback/QueueWindow.kt",
    "app/soulcold/playback/StartingPlays.kt",
    "app/soulcold/player/PlayerViewModel.kt",
    "app/soulcold/ui/menu/CollectionMenu.kt",
    "app/soulcold/ui/menu/SongMenu.kt",
    "app/soulcold/widget/QuickPicks.kt",
    "app/soulcold/widget/WidgetRemote.kt",
    // G4's pages: Library health's and live lists' screens on the paged
    // lists, Fix all planned page by page.
    "app/soulcold/data/FixRuns.kt",
    "app/soulcold/livelists/LiveListSongs.kt",
    "app/soulcold/ui/library/health/FixAllPlans.kt",
    "app/soulcold/ui/library/health/HealthLines.kt",
    "app/soulcold/ui/library/health/HealthScreens.kt",
    "app/soulcold/ui/livelists/LiveListEditScreen.kt",
    "app/soulcold/ui/livelists/LiveListScreen.kt",
    "app/soulcold/ui/playlist/PlaylistsScreen.kt",
    // G4's server half: server lists streamed into their owners' rows, the
    // network starts, the play queue's offer and take, backups and M3U.
    "app/soulcold/backup/BackupSongs.kt",
    "app/soulcold/backup/BackupStreams.kt",
    "app/soulcold/backup/Backups.kt",
    "app/soulcold/catalog/ServerListSql.kt",
    "app/soulcold/data/Exports.kt",
    "app/soulcold/discovery/ServerLists.kt",
    "app/soulcold/playback/Stores.kt",
    "app/soulcold/playlists/PlaylistFiles.kt",
    "app/soulcold/server/QueueSync.kt",
    "app/soulcold/ui/online/OnlineAlbumScreen.kt",
    "app/soulcold/ui/online/ServerListScreen.kt",
    "app/soulcold/ui/online/ServerPages.kt",
    "app/soulcold/ui/server/RadioStationsScreen.kt",
    "app/soulcold/ui/settings/BackupPage.kt",
    // The car, Autoplay and voice: every car list a page at a time, every
    // play a list by what it is, Autoplay's picks walked into samples.
    "app/soulcold/discovery/Discovery.kt",
    "app/soulcold/listening/PlayHistory.kt",
    "app/soulcold/offline/OfflineDownloads.kt",
    "app/soulcold/playback/Autoplay.kt",
    "app/soulcold/playback/CarLibrary.kt",
    "app/soulcold/playback/CarLists.kt",
    "app/soulcold/playback/CarPaged.kt",
    "app/soulcold/playback/CarPlays.kt",
    "app/soulcold/playback/CarVoice.kt",
    // Server folder levels a page at a time, and the car's long lists
    // apart from the rest of the car.
    "app/soulcold/folders/ServerFolders.kt",
    "app/soulcold/ui/folders/ServerLevelPages.kt",
    "app/soulcold/playback/CarPages.kt",
)

// Every other file still calling one, by path under src/main/java: the
// parts of round 1b took each off this list as they made it stream, and
// the list is empty.
private val LATER_ROUNDS = setOf<String>()

// The lines of `text` a guarded call may not stand on: each match whose
// text from the nearest `fun ` line above it to the match never compares
// against WHOLE_ALBUM_MAX. Answers their line numbers.
internal fun unguarded(text: String, call: Regex): List<Int> {
    val lines = text.lines()
    return lines.indices.filter { i -> call.containsMatchIn(lines[i]) }.filterNot { i ->
        val from = (i downTo 0).firstOrNull { "fun " in lines[it] } ?: return@filterNot false
        val upToCall = lines.subList(from, i).joinToString("\n") + "\n" + lines[i].substring(0, call.find(lines[i])!!.range.first)
        "WHOLE_ALBUM_MAX" in upToCall
    }.map { it + 1 }
}

class WholeTableGateTest {
    private val root = File(System.getProperty("soulcold.mainSources")!!)
    private val sources = root.walkTopDown().filter { it.extension == "kt" }.associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

    @Test
    fun noNewCallerOfAWholeTableRead() {
        val guarded = GUARDED_CALLS.groupBy({ it.first }, { it.second })
        val callers = sources.filter { (path, text) ->
            WHOLE_TABLE_CALLS.any { it.containsMatchIn(text) } ||
                PER_LIST_CALLS.any { call -> call.containsMatchIn(text) && guarded[path].orEmpty().none { it.pattern == call.pattern } }
        }.keys
        callers.forEach { assertTrue("$it streams now and must not read a whole table", it !in STREAMING) }
        assertEquals("callers of whole-table reads beyond the list", emptySet<String>(), callers - LATER_ROUNDS)
        assertEquals("files on the list that no longer read a whole table", emptySet<String>(), LATER_ROUNDS - callers - guarded.keys)
    }

    // A listed per-list read stands only inside a function that checks the
    // album's size first; a file still on LATER_ROUNDS has yet to add it.
    @Test
    fun guardedCallsCheckTheAlbumsSize() {
        GUARDED_CALLS.filter { (path, _) -> path !in LATER_ROUNDS }.forEach { (path, call) ->
            val text = sources[path] ?: return@forEach
            assertEquals("$path reads a whole album without WHOLE_ALBUM_MAX on lines", emptyList<Int>(), unguarded(text, call))
        }
    }

    // The rule itself: a call after the size check in its function passes;
    // one with no check, or a check in another function, does not; a
    // declaration is no call.
    @Test
    fun theGuardRuleReadsTheEnclosingFunction() {
        val call = GUARDED_CALLS.first().second
        val text = """
            fun small(id: String, count: Int) = if (count <= WHOLE_ALBUM_MAX) dao.albumTracks(id) else paged(id)
            fun big(id: String) {
                val all = dao.albumTracks(id)
            }
            fun checked(count: Int) = count <= WHOLE_ALBUM_MAX
            fun after(id: String) = dao.albumTracks(id)
            suspend fun albumTracks(id: String): List<String>
        """.trimIndent()
        assertEquals(listOf(3, 6), unguarded(text, call))
        assertTrue(WHOLE_TABLE_CALLS.none { it.containsMatchIn("    suspend fun likedTracks(): Flow<List<TrackEntity>>") })
        assertTrue(WHOLE_TABLE_CALLS.any { it.containsMatchIn("user.likedTracks().first()") })
    }

    // The server's lists stream: the library's whole-answer reads are gone,
    // and so are a station's and an album's whole reads and the saved
    // queue's whole take, with nothing calling them.
    @Test
    fun serverListsAreReadIntoTheirOwnRows() {
        assertTrue("LibraryRepository read whole server answers", "app/soulcold/data/LibraryRepository.kt" !in sources)
        val whole = listOf(Regex("""\bdiscovery\.stationSongs\("""), Regex("""\bdiscovery\.album\("""), Regex("""\.take\(offer\)"""))
        val callers = sources.filter { (_, text) -> whole.any { it.containsMatchIn(text) } }.keys
        assertEquals("whole server lists read", emptySet<String>(), callers)
        val gone = listOf(
            "app/soulcold/discovery/Discovery.kt" to Regex("""\bfun (stationSongs\(id: String\)|album\(id: String\))"""),
            "app/soulcold/server/QueueSync.kt" to Regex("""\bfun take\(|\bclass ResumeQueue\b"""),
            "app/soulcold/livelists/LiveListSongs.kt" to Regex("""\bfun now\("""),
        )
        gone.forEach { (path, declared) -> assertTrue("$path still declares a whole read", !declared.containsMatchIn(sources.getValue(path))) }
    }

    // The car and voice name every list they play by what it is: no car
    // or voice file builds a play from a whole list of songs.
    @Test
    fun carAndVoicePlayListsByWhatTheyAre() {
        val whole = listOf(Regex("""\bCarList\(\s*[a-zA-Z_.]*\.map\b"""), Regex("""\bVoicePlay\(\s*source\."""), Regex("""\ballTrackIds\(\)"""))
        for (path in listOf("app/soulcold/playback/CarLibrary.kt", "app/soulcold/playback/CarVoice.kt", "app/soulcold/playback/CarPlays.kt")) {
            val text = sources.getValue(path)
            whole.forEach { assertTrue("$path plays a whole list: ${it.pattern}", !it.containsMatchIn(text)) }
        }
    }

    // An export's last try walks a whole playlist or file, so it is a Walk
    // hold, never a Read.
    @Test
    fun exportsHoldAWalk() {
        for (path in listOf("app/soulcold/backup/BackupSongs.kt", "app/soulcold/playlists/PlaylistFiles.kt")) {
            val text = sources.getValue(path)
            val calls = Regex("""\bstableRead\(merge, HoldKind\.(\w+)""").findAll(text).map { it.groupValues[1] }.toList()
            assertTrue("$path has no stable read", calls.isNotEmpty())
            assertEquals("$path's stable reads", calls.map { "Walk" }, calls)
        }
    }
}
