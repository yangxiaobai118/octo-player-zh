package app.soulcold.ui.imports

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.soulcold.connection.Said
import app.soulcold.connection.failureSaid
import app.soulcold.connection.said
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.server.OutsideMusic
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.IMPORT_FILE_MAX_BYTES
import app.soulcold.subsonic.ImportActions
import app.soulcold.subsonic.ImportAnswer
import app.soulcold.subsonic.ImportListDetail
import app.soulcold.subsonic.ImportOverview
import app.soulcold.subsonic.ImportServiceLink
import app.soulcold.subsonic.ImportServices
import app.soulcold.subsonic.SOULCOLD_IMPORTS
import app.soulcold.subsonic.SOULCOLD_IMPORTS_FILES
import app.soulcold.subsonic.SOULCOLD_IMPORTS_KEEP
import app.soulcold.subsonic.SubsonicClient
import app.soulcold.subsonic.SubsonicException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// The Bring your music view's state, for the server in use, on the phone
// and the desktop alike: the server's overview, the services to get music
// from and where a visit stands, the list opened, and the last thing the
// server said. The server does the work; this asks it, every few seconds
// while the view is open and something moves. A service tile opens the
// heads-up sheet (ImportStep.HeadsUp) first; only its Open button opens the
// export page, exactly as the server sent its address.
@Stable
class ImportModel(
    private val client: () -> SubsonicClient?,
    private val scope: CoroutineScope,
    private val openUrl: (String) -> Unit = {},
    private val busyPollMs: Long = IMPORTS_BUSY_POLL_MS,
    private val idlePollMs: Long = IMPORTS_IDLE_POLL_MS,
) {
    var overview by mutableStateOf<ImportOverview?>(null)
        private set

    // The services to get music from, on a server that lists them (octoImports
    // version 2); null on an older one, which shows the link and the lists alone.
    var services by mutableStateOf<ImportServices?>(null)
        private set

    // Where a "Bring your music" visit stands.
    var step by mutableStateOf<ImportStep>(ImportStep.Choose)
        private set

    // Whether the server lists octoImports version 2, or null until it said.
    private var filesKnown: Boolean? = null

    private var keepKnown by mutableStateOf<Boolean?>(null)

    private var pendingWaiting: String? = null

    private var problemSaid by mutableStateOf<Said?>(null)

    // Why the server could not be read, or that it has no imports.
    val problem: String? get() = problemSaid?.text()

    var openId by mutableStateOf<String?>(null)
        private set
    var detail by mutableStateOf<ImportListDetail?>(null)
        private set

    private var heard by mutableStateOf<Said?>(null)

    // What the server said about the last thing asked, in its own words when
    // they are in the app's language.
    val said: String? get() = heard?.text()

    var working by mutableStateOf(false)
        private set

    val keeps: Boolean get() = keepKnown == true && overview?.totals != null

    fun keepCard(mode: OutsideMusic, me: FamilyMe?): KeepCard? = overview?.takeIf { keeps }?.let { keepCard(it, mode, me) }

    fun approvalNotice(mode: OutsideMusic, me: FamilyMe?): String? = overview?.takeIf { keeps }?.let { approvalNotice(it, mode, me) }

    fun resultCard(mode: OutsideMusic, me: FamilyMe?): ResultCard? {
        val sent = step as? ImportStep.Sent ?: return null
        return if (keeps) resultCard(sent, overview, mode, me) else null
    }

    private var watching: Job? = null

    // While the page shows: read now, then again soon while anything moves.
    fun watch() {
        if (watching?.isActive == true) return
        watching = scope.launch {
            while (isActive) {
                refresh()
                delay(if (overview?.moving() == true) busyPollMs else idlePollMs)
            }
        }
    }

    fun stop() {
        watching?.cancel()
        watching = null
    }

    // Another server: nothing of this one's stays.
    fun forget() {
        stop()
        overview = null
        services = null
        filesKnown = null
        keepKnown = null
        pendingWaiting = null
        step = ImportStep.Choose
        problemSaid = null
        openId = null
        detail = null
        heard = null
    }

    suspend fun refresh() {
        val client = client() ?: return
        try {
            overview = client.imports()
            problemSaid = null
            readServices(client)
        } catch (e: SubsonicException) {
            // An SoulCold from before imports passes the call on to Navidrome, which does not know it.
            problemSaid = if (overview == null && e !is SubsonicException.Unreachable) {
                said { SoulColdStrings.t("imports.no_imports") }
            } else {
                failureSaid(e, { SoulColdStrings.t("imports.unreachable") }) { SoulColdStrings.t("imports.not_read") }
            }
        }
        val id = openId ?: return
        runCatching { client.importList(id) }.onSuccess { if (openId == id) detail = it }
    }

    // The services, once the server says it has them, and whether it keeps
    // copies (version 3). Asked once a server; a server that could not say is
    // asked again next time.
    private suspend fun readServices(client: SubsonicClient) {
        if (filesKnown == null) filesKnown = client.supportsIfKnown(SOULCOLD_IMPORTS, SOULCOLD_IMPORTS_FILES)
        if (keepKnown == null) keepKnown = client.supportsIfKnown(SOULCOLD_IMPORTS, SOULCOLD_IMPORTS_KEEP)
        if (filesKnown == true && services == null) {
            try {
                services = client.importServices()
            } catch (e: SubsonicException) {
                // Asked again on the next read.
            }
        }
        resolvePendingWaiting()
    }

    // A service's tile tapped: its heads-up sheet, over the step it came
    // from. A service whose export page is not on TuneMyMusic is refused at
    // the tap.
    fun choose(service: ImportServiceLink) {
        val now = step
        if (now is ImportStep.Sending) return
        if (tuneMyMusicUrl(service.exportUrl) == null) {
            heard = said { NOT_TUNEMYMUSIC }
            return
        }
        heard = null
        val from = when (now) {
            is ImportStep.HeadsUp -> now.from
            is ImportStep.Returnable -> now
            is ImportStep.Sending -> return
        }
        step = ImportStep.HeadsUp(service, from)
    }

    fun confirmOpen() {
        val now = step as? ImportStep.HeadsUp ?: return
        openExport(now.service)
    }

    fun dismissHeadsUp() {
        val now = step as? ImportStep.HeadsUp ?: return
        step = now.from
    }

    fun showSteps() {
        val now = step as? ImportStep.Waiting ?: return
        val service = now.service ?: return
        step = ImportStep.HeadsUp(service, now)
    }

    // Opens the service's export page on TuneMyMusic in the browser, as the
    // server sent its address, and waits for the file. Any other address is
    // refused.
    fun openExport(service: ImportServiceLink) {
        if (tuneMyMusicUrl(service.exportUrl) == null) {
            heard = said { NOT_TUNEMYMUSIC }
            step = ImportStep.Choose
            return
        }
        openUrl(service.exportUrl)
        step = ImportStep.Waiting(service)
    }

    fun restoreWaiting(serviceId: String) {
        pendingWaiting = serviceId
        resolvePendingWaiting()
    }

    private fun resolvePendingWaiting() {
        val id = pendingWaiting ?: return
        if (step != ImportStep.Choose) {
            pendingWaiting = null
            return
        }
        val service = services?.services?.firstOrNull { it.id == id } ?: return
        pendingWaiting = null
        step = ImportStep.Waiting(service)
    }

    // Waits for a file with no service picked: one saved earlier.
    fun useAFile() {
        if (step is ImportStep.Sending) return
        heard = null
        step = ImportStep.Waiting(null)
    }

    // Back to the grid.
    fun backToServices() {
        if (step is ImportStep.Sending) return
        step = ImportStep.Choose
    }

    // Sends a list file to the server. The server's words show either way;
    // a refused file leaves the wait open to try another.
    fun sendFile(name: String, bytes: ByteArray) {
        val refused: Said? = when {
            !isImportFileName(name) -> said { NOT_A_LIST_FILE }
            bytes.isEmpty() -> said { FILE_EMPTY }
            bytes.size > IMPORT_FILE_MAX_BYTES -> said { FILE_TOO_BIG }
            else -> null
        }
        if (refused != null) {
            heard = refused
            return
        }
        send(name) { it.importFile(name, bytes) }
    }

    // Sends a typed or pasted list to the server.
    fun sendText(text: String, name: String = PASTED_LIST_NAME) {
        if (text.isBlank()) return
        val called = name.ifBlank { PASTED_LIST_NAME }
        send(called) { it.importText(called, text) }
    }

    fun fileUnreadable(name: String? = null) {
        heard = said { name?.let { SoulColdStrings.t("imports.file_unreadable_named", "file" to it) } ?: FILE_UNREADABLE }
    }

    fun tell(words: () -> String) {
        heard = said(words)
    }

    private fun send(name: String, call: suspend (SubsonicClient) -> ImportAnswer) {
        val client = client() ?: return
        if (step is ImportStep.Sending) return
        val waiting = step.service
        step = ImportStep.Sending(waiting, name)
        heard = null
        scope.launch {
            try {
                val answer = call(client)
                if (answer.ok) {
                    refresh()
                    step = ImportStep.Sent(answer.message, answer.listIds.ifEmpty { listOfNotNull(answer.listId) })
                    return@launch
                } else {
                    heard = Said(answer.message) { SoulColdStrings.t("imports.not_read_file") }
                    step = ImportStep.Waiting(waiting)
                }
            } catch (e: SubsonicException) {
                heard = failureSaid(e, { SoulColdStrings.t("imports.unreachable") }) { SoulColdStrings.t("imports.not_read_file") }
                step = ImportStep.Waiting(waiting)
            }
            refresh()
        }
    }

    fun keepPlaylist(id: String, on: Boolean) = act(ImportActions.PLAYLIST, mapOf("id" to id, "on" to on.toString()))
    fun getMissing(id: String, on: Boolean) = act(ImportActions.FETCH, mapOf("id" to id, "on" to on.toString()))
    fun stream(id: String, on: Boolean) = act(ImportActions.STREAM, mapOf("id" to id, "on" to on.toString()))
    fun streamAll() = act(ImportActions.STREAM_ALL)
    fun keepAll() = act(ImportActions.FETCH_ALL, mapOf("on" to "true"))
    fun stopKeeping() = act(ImportActions.FETCH_ALL, mapOf("on" to "false"))
    fun getSongs(id: String, keys: List<String>) = act(ImportActions.SONGS, mapOf("id" to id), keys)
    fun readList(id: String) = act(ImportActions.REFRESH, mapOf("id" to id))
    fun pause() = act(ImportActions.PAUSE)
    fun resume() = act(ImportActions.RESUME)
    fun retry(keys: List<String> = emptyList()) = act(ImportActions.RETRY, keys = keys)
    fun skip(key: String) = act(ImportActions.SKIP, keys = listOf(key))
    fun clearFinished() = act(ImportActions.CLEAR)

    fun remove(id: String) {
        if (openId == id) close()
        act(ImportActions.REMOVE, mapOf("id" to id))
    }

    // A public playlist or album by its link; the new list opens.
    fun addLink(url: String) = act(ImportActions.ADD_LINK, mapOf("url" to url.trim())) { answer -> answer.listId?.let(::open) }

    fun open(id: String) {
        if (openId != id) detail = null
        openId = id
        scope.launch { refresh() }
    }

    fun close() {
        openId = null
        detail = null
    }

    private fun act(
        action: String,
        params: Map<String, String> = emptyMap(),
        keys: List<String> = emptyList(),
        then: (ImportAnswer) -> Unit = {},
    ) {
        val client = client() ?: return
        scope.launch {
            working = true
            try {
                val answer = client.importAction(action, params, keys)
                heard = Said(answer.message) {
                    if (answer.ok) SoulColdStrings.t("imports.done") else SoulColdStrings.t("imports.refused")
                }
                if (answer.ok) then(answer)
            } catch (e: SubsonicException) {
                heard = failureSaid(e, { SoulColdStrings.t("imports.unreachable") }) { SoulColdStrings.t("imports.refused") }
            } finally {
                working = false
            }
            refresh()
        }
    }
}
