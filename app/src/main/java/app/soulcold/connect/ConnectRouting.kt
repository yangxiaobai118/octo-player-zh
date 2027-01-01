// Songs, albums and playlists tapped while another device is controlled: read as the queue would
// read them, turned into the server's song ids, and sent to that device to play or queue. Songs
// that are only on this phone stay here and are counted; a station goes by its server id.
package app.soulcold.connect

import app.soulcold.catalog.SourceDao
import app.soulcold.data.SessionRepository
import app.soulcold.data.SessionState
import app.soulcold.playback.ListSpec
import app.soulcold.playback.ListStart
import app.soulcold.playback.QueueStarts
import app.soulcold.playback.StartRead
import app.soulcold.playback.isRadio
import app.soulcold.playback.radioDetailsOf
import app.soulcold.playback.radioOf
import app.soulcold.server.serverIdsOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectRouting @Inject constructor(
    private val connect: AndroidConnect,
    private val starts: QueueStarts,
    private val sources: SourceDao,
    private val sessions: SessionRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Whether taps go to the controlled device now. */
    val routes: Boolean get() = connect.routesControls

    fun playList(spec: ListSpec, start: ListStart?, shuffle: Boolean) {
        scope.launch {
            val (ids, at) = idsOf(spec, start, shuffle) ?: return@launch
            val tapped = ids.getOrNull(at)
            if (tapped != null && isRadio(tapped)) {
                val stream = radioOf(tapped)?.first.orEmpty()
                connect.playStationThere(connect.stationIdOf(stream), radioDetailsOf(tapped).uuid.takeIf { it.isNotBlank() })
                return@launch
            }
            val (server, skipped) = serverIds(ids)
            val kept = server.withIndex().filter { it.value != null }
            val from = kept.indexOfFirst { it.index >= at }.coerceAtLeast(0)
            connect.playThere(kept.map { it.value!! }, from, shuffle, skipped)
        }
    }

    fun addList(spec: ListSpec, next: Boolean) {
        scope.launch {
            val (ids, _) = idsOf(spec, null, false) ?: return@launch
            connect.queueThere(serverIds(ids).first.filterNotNull(), next)
        }
    }

    private suspend fun idsOf(spec: ListSpec, start: ListStart?, shuffle: Boolean): Pair<List<String>, Int>? = withContext(Dispatchers.IO) {
        if (spec is ListSpec.Ids) return@withContext spec.ids to ((start as? ListStart.At)?.index ?: 0)
        when (val read = runCatching { starts.read(spec, start, shuffle, shownOverWindow = false, pageOwner = null) }.getOrNull()) {
            is StartRead.Whole -> read.ids to read.start
            is StartRead.Big -> listOf(read.trackId) to 0
            else -> null
        }
    }

    private suspend fun serverIds(ids: List<String>): Pair<List<String?>, Int> = withContext(Dispatchers.IO) {
        val session = (sessions.state.value as? SessionState.SignedIn)?.session ?: return@withContext ids.map { null } to ids.size
        val found = sources.serverIdsOf(session.sourceId, ids)
        val mapped = ids.map { id -> if (isRadio(id)) null else found[id] }
        mapped to mapped.count { it == null }
    }
}
