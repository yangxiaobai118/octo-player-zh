package app.soulcold.playback

import android.content.Context
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import app.soulcold.catalog.CatalogDatabase
import app.soulcold.catalog.PlaylistSets
import app.soulcold.catalog.TrackEntity
import app.soulcold.catalog.WorkOwners
import app.soulcold.data.Drains
import app.soulcold.discovery.ListServer
import app.soulcold.discovery.SERVER_SOURCE
import app.soulcold.discovery.asTrack
import app.soulcold.discovery.serverFolders
import app.soulcold.discovery.serverReads
import app.soulcold.listening.PlayTotals
import app.soulcold.livelists.LivePicks
import app.soulcold.output.OutputSwitch
import app.soulcold.output.QueueState
import app.soulcold.output.RemotePlayer
import app.soulcold.subsonic.Song
import app.soulcold.testing.openTestCatalog
import app.soulcold.testing.testMerge
import app.soulcold.ui.library.health.HealthBuild
import app.soulcold.ui.paging.ListLoaders
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf
import java.nio.file.Files

// The queue as the service holds it, playing lists a fake server answers
// for: the window over Room, its builders and first reads, the server's
// lists and folder levels read into their owners' rows, with small window
// sizes and build pages, and the words the window says kept. A rig made
// over another's database and server is that service come back.
@OptIn(UnstableApi::class)
internal class NetworkQueueRig(
    songs: Map<String, Song>,
    page: Int = 100,
    readPage: Int = 50,
    val db: CatalogDatabase = openTestCatalog(),
    val server: ListServer = ListServer(songs),
) : AutoCloseable {
    private val context: Context = ApplicationProvider.getApplicationContext()
    val scope = MainScope()
    val merge = db.testMerge(SERVER_SOURCE)
    val owners = WorkOwners()
    // Finds a start plays before their rows are written.
    val finds = FindMap(db.onlineDao(), RealLengths(), scope)
    private val totals = PlayTotals(db, merge, { Long.MAX_VALUE }, MutableStateFlow("home"), {}, 500)
    val folders = db.serverFolders(server, owners, page = readPage)
    val reads = db.serverReads(server, page = readPage, merge = merge, owners = owners, levels = folders)
    private val live = LivePicks(db, merge, totals, owners, { Long.MAX_VALUE }, { System.currentTimeMillis() }, 500)
    private val health = HealthBuild(db, merge, owners, { Long.MAX_VALUE }, 500, 100)
    private val loaders = ListLoaders(
        db, merge, { Long.MAX_VALUE }, PlaylistSets(db), owners, Drains(Files.createTempDirectory("drain").toFile()), totals, { null },
        { error("no downloads") }, { error("no sorted library") }, { health }, { live }, server = { SERVER_SOURCE }, servers = { reads },
    )
    val store = QueueStore(db)
    val builds = QueueBuilds(store, { loaders }, { live }, { health }, merge, totals, { Long.MAX_VALUE }, owners, { error("no radio") })
        .also { it.pageSize = page }
    private val starts = QueueStarts(db, { loaders }, { live }, { health }, owners, { reads })
    private val local = SoulColdPlayer(context, ExoPlayer.Builder(context).build(), ExoPlayer.Builder(context).build())
    private val remote = RemotePlayer(QuietDevice(), AnyMedia(), scope) {}
    lateinit var window: QueueWindow
    val player = OutputSwitch(local) { if (::window.isInitialized) window else null }
    val words = ArrayList<String>()

    init {
        remote.start(QueueState(emptyList(), 0, 0, playing = false))
        player.useRemote(remote)
        window = QueueWindow(
            player, { player.active }, store, builds, starts, ::items, { "home" }, PlayGuard({ player.replacements }, { "home" }), scope,
            WindowSizes(window = 20, ahead = 12, topUpAt = 6, behind = 4, trimAt = 8), { words += it }, finds = finds,
        )
    }

    // Songs the player can play: library songs and finds alike, a find from
    // the find map until its row is written.
    private suspend fun items(ids: List<String>): List<MediaItem?> = ids.map { id ->
        val track: TrackEntity? = db.queueDao().track(id) ?: (finds[id] ?: db.onlineDao().byIds(listOf(id)).firstOrNull())?.asTrack()
        track?.let { t ->
            MediaItem.Builder().setMediaId(t.id).setUri("http://server/${t.id}")
                .setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setDurationMs(t.durationMs).build()).build()
        }
    }

    fun settle() = repeat(4) {
        shadowOf(Looper.getMainLooper()).idle()
        runBlocking { store.inTurn { } }
        shadowOf(Looper.getMainLooper()).idle()
    }

    // Waits on the work, settling the main looper and the worker, until
    // `done`; fails after a few seconds.
    fun until(what: String, done: () -> Boolean) {
        val end = System.nanoTime() + 15_000_000_000L
        while (!done()) {
            settle()
            if (System.nanoTime() > end) throw AssertionError("never: $what")
            Thread.sleep(5)
        }
    }

    fun play(request: PlayRequest): PlayAnswer {
        var answer: PlayAnswer? = null
        val job = scope.launch { answer = window.play(request) }
        until("the play answers") { answer != null || job.isCompleted }
        return answer!!
    }

    fun current(): String? = player.currentMediaItem?.mediaId

    // Every list of the queue in use joined.
    fun joined() = until("every list joined") {
        runBlocking { store.inTurn { store.dao.listsOf(window.queueId) } }.all { it.fillState == QueueBuilds.JOINED } && window.building.value.isEmpty()
    }

    // The whole queue's songs in play order.
    fun songs(): List<String> = runBlocking { store.inTurn { store.page(window.queueId, QueueOrder.Play, null, true, Int.MAX_VALUE, Floors.NONE) } }.map { it.trackId }

    fun count(sql: String, vararg args: Any?): Int = db.query(sql, args).use { it.moveToFirst(); it.getInt(0) }

    override fun close() {
        window.release()
        player.release()
        scope.cancel()
        store.scope.cancel()
        shadowOf(Looper.getMainLooper()).idle()
        server.close()
        db.close()
    }
}
