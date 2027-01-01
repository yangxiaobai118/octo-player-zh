// SoulCold Connect on the desktop: the shared engine (stream, steering another device, reporting this
// one, the strip's offer) built around the desktop player and the signed-in server, kept on for as
// long as the app is open (the tray too), signed off on sign-out, exit and account switch, and the
// one place every control asks whether it acts here or on the device being controlled. Each play
// the person starts here passes [personPlayed], which lets go of a start or a take-here still on
// its way, and each pause passes [personPaused], which cancels a start still on its way.
package app.soulcold.desktop.connect

import app.soulcold.connect.ConnectChoice
import app.soulcold.connect.ConnectController
import app.soulcold.connect.ConnectOfferFiles
import app.soulcold.connect.ConnectOffers
import app.soulcold.connect.ConnectOffer
import app.soulcold.connect.ConnectPublisher
import app.soulcold.connect.ConnectRemote
import app.soulcold.connect.ConnectResult
import app.soulcold.connect.ConnectStatus
import app.soulcold.connect.ConnectStopReason
import app.soulcold.connect.ConnectView
import app.soulcold.connect.DeviceAbout
import app.soulcold.connect.LocalPlayback
import app.soulcold.connect.LocalQueueItem
import app.soulcold.connect.OfferNotice
import app.soulcold.connect.RemoteChange
import app.soulcold.connect.RemoteFailure
import app.soulcold.connect.RemotePlayback
import app.soulcold.connect.SavedQueueOffer
import app.soulcold.connect.StartWait
import app.soulcold.desktop.player.DesktopPlayer
import app.soulcold.desktop.player.PlayerState
import app.soulcold.desktop.player.SleepTimer
import app.soulcold.desktop.player.VolumeLevel
import app.soulcold.desktop.queue.ServerQueueSync
import app.soulcold.desktop.server.Connection
import app.soulcold.desktop.settings.ConnectPrefs
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.system.isOpenedFile
import app.soulcold.discovery.listedLengthMs
import app.soulcold.i18n.SoulColdCatalog
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.playback.SleepState
import app.soulcold.playback.isRadio
import app.soulcold.playback.radioDetailsOf
import app.soulcold.playback.radioOf
import app.soulcold.subsonic.CONNECT_EXTENSION
import app.soulcold.subsonic.CONNECT_PLACES_VERSION
import app.soulcold.subsonic.CONNECT_VERSION
import app.soulcold.subsonic.ConnectCapabilities
import app.soulcold.subsonic.ConnectNowPlaying
import app.soulcold.subsonic.ConnectPlace
import app.soulcold.subsonic.ConnectSleepTimer
import app.soulcold.subsonic.ConnectTrackKind
import app.soulcold.subsonic.ConnectTransport
import app.soulcold.subsonic.RadioStation
import app.soulcold.subsonic.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** One line for the person, with an optional button. */
data class ConnectNotice(val line: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

/** Whether the server lists SoulCold Connect at any version this computer speaks. */
fun Connection.listsConnect(): Boolean = supports(CONNECT_EXTENSION, CONNECT_VERSION) || supports(CONNECT_EXTENSION, CONNECT_PLACES_VERSION)

/** Whether the server keeps each install's place and answers take-here (octoConnect 2). */
fun Connection.keepsPlaces(): Boolean = supports(CONNECT_EXTENSION, CONNECT_PLACES_VERSION)

private val timingLog: System.Logger = System.getLogger("soulcold.connect")

class DesktopConnect(
    private val player: DesktopPlayer,
    private val settings: SettingsStore,
    private val queueSync: ServerQueueSync,
    private val sleep: SleepTimer,
    private val scope: CoroutineScope,
    private val transportFor: (Connection) -> ConnectTransport,
    private val station: suspend (stationId: String?, stationUuid: String?) -> Song?,
    private val serverStations: suspend (Connection) -> List<RadioStation> = { it.client.radioStations() },
    private val canPlayOutside: () -> Boolean = { true },
    private val computerName: () -> String,
    private val appVersion: String = System.getProperty("soulcold.version")?.trim()?.takeIf { it.isNotEmpty() } ?: "dev",
    private val renamed: () -> Unit = {},
    private val monoNow: () -> Long = { System.nanoTime() / 1_000_000 },
    private val offerFolder: (Connection) -> File? = { null },
    private val timing: (String) -> Unit = { timingLog.log(System.Logger.Level.INFO, it) },
    startWaitMs: Long = ConnectExecutor.COMMAND_WAIT_MS,
    soundWaitMs: Long = ConnectExecutor.START_WAIT_MS,
) {
    var notices: (ConnectNotice) -> Unit = {}
    var strings: () -> SoulColdCatalog = { SoulColdStrings.current }

    /** Whether the strip cannot be seen now (the full player covers it), so a lost device is said in a notice. */
    var stripHidden: () -> Boolean = { false }

    @Volatile private var connection: Connection? = null
    private var accountKey: String? = null
    private val following = Mutex()
    private var stationIds: Map<String, String> = emptyMap()
    private var stationIdsFor: String? = null
    private var viewMono = 0L
    @Volatile private var movedFromHereUntil = 0L
    @Volatile private var moveInFlight = false
    private var ticker: Job? = null

    private val _remoteNow = MutableStateFlow<RemotePlayback?>(null)
    val remoteNow: StateFlow<RemotePlayback?> = _remoteNow.asStateFlow()

    private val _moving = MutableStateFlow<String?>(null)
    val moving: StateFlow<String?> = _moving.asStateFlow()

    private val _supported = MutableStateFlow(false)
    val supported: StateFlow<Boolean> = _supported.asStateFlow()

    val prefs: ConnectPrefs get() = settings.current.playback.connect

    lateinit var executor: ConnectExecutor
        private set

    val controller = ConnectController(
        scope = scope,
        transport = { connection?.takeIf { wanted(it) }?.let(transportFor) },
        onCommand = { executor.run(it) },
        monoNow = monoNow,
    )

    val publisher = ConnectPublisher(
        controller = controller,
        scope = scope,
        snapshot = ::snapshot,
        about = { DeviceAbout(deviceName(), PLATFORM, appVersion) },
        capabilities = ::capabilities,
        enabled = { prefs.enabled },
        pauseWhenElsewhere = { prefs.pauseWhenElsewhere },
        onPausedElsewhere = { by -> executor.playingElsewhere(by) },
        heartbeatMs = ConnectPublisher.HEARTBEAT_DESKTOP_MS,
    )

    val remote = ConnectRemote(controller, scope, monoNow, ::remoteChanged, ::remoteFailed)

    /** What the strip offers, the take-here in flight, and the places not live for the Earlier group. */
    val offers = ConnectOffers(
        controller = controller,
        scope = scope,
        capabilities = ::capabilities,
        startLocal = { load -> executor.startLocal(load) },
        takeSaved = ::takeSaved,
        abandonStart = { executor.abandon() },
        cancelStartHere = { executor.cancel() },
    )

    val offer: StateFlow<ConnectOffer> get() = offers.offer
    val offerNotice: StateFlow<OfferNotice?> get() = offers.notice
    val earlier: StateFlow<List<ConnectPlace>> get() = offers.earlier

    val status: StateFlow<ConnectStatus> get() = controller.status
    val view: StateFlow<ConnectView> get() = controller.view
    val target: StateFlow<String?> get() = remote.target

    /** While another device is being controlled, every control acts there and none plays here. */
    val routesControls: Boolean get() = remote.targetId != null

    init {
        executor = ConnectExecutor(
            player = player,
            queueSync = queueSync,
            sleep = sleep,
            scope = scope,
            song = { id -> connection?.client?.let { c -> runCatching { c.song(id) }.getOrNull() } },
            station = station,
            queueRevision = { publisher.currentQueueRevision },
            markRemoteStart = publisher::markRemoteStart,
            clearRemoteStart = publisher::clearRemoteStart,
            claimPlayback = publisher::claimPlayback,
            enabled = { prefs.enabled },
            pauseWhenElsewhere = { prefs.pauseWhenElsewhere },
            serverNow = ::serverNow,
            pausedBy = { by, because ->
                val ownMove = because == PausedBecause.MovedThere && monoNow() < movedFromHereUntil
                if (!ownMove) say(ConnectWords.pausedBy(strings(), by.ifEmpty { otherDevice() }, because))
            },
            songsStayed = { count, from -> say(strings().plural("connect.songs_stayed", count, "device" to from.ifEmpty { otherDevice() })) },
            sounded = { offers.soundStarted() },
            startWaitMs = startWaitMs,
            soundWaitMs = soundWaitMs,
            strings = { strings() },
            progress = controller::progress,
            startBegan = offers::startBegan,
            startEnded = offers::startEnded,
        )
        player.personStarts.listener = ::personPlayed
        player.personStarts.pauseListener = ::personPaused
        controller.addViewListener { viewMono = monoNow() }
        queueSync.serverNow = ::serverNow
        queueSync.connectOnline = { controller.isOnline }
    }

    /** Starts following the player, the settings and the stream; called once with the app. */
    fun start() {
        scope.launch { player.state.collect { publisher.changed(snapshot(it)) } }
        scope.launch {
            player.state.map { it.moves }.distinctUntilChanged().drop(1).collect { publisher.ticked() }
        }
        scope.launch {
            player.state.map { it.playing }.distinctUntilChanged().collect { playing ->
                offers.setSelfPlaying(playing)
                ticker?.cancel()
                ticker = if (!playing) null else scope.launch {
                    while (isActive) {
                        delay(TICK_MS)
                        publisher.ticked()
                    }
                }
            }
        }
        scope.launch {
            player.state.map { it.soundPlaying }.distinctUntilChanged().drop(1).collect { sounding ->
                logTiming(if (sounding) "sound-start" else "sound-stop", player.state.value.current?.song?.id, player.positionMs())
            }
        }
        scope.launch {
            offers.offer.map { it::class.simpleName.orEmpty() }.distinctUntilChanged().collect { kind ->
                if (kind != ConnectOffer.None::class.simpleName) logTiming("strip-shown ${kind.lowercase()}", null, null)
            }
        }
        scope.launch { remote.target.collect { offers.setControlling(it != null) } }
        scope.launch { queueSync.saved.collect { offers.setSaved(it?.offer) } }
        scope.launch {
            controller.status.collect { now ->
                if (now == ConnectStatus.Online) {
                    publisher.connected()
                    scope.launch { queueSync.retryOwed() }
                }
                refreshRemote()
            }
        }
        scope.launch {
            settings.state.map { it.playback.connect.enabled }.distinctUntilChanged().drop(1).collect { on ->
                if (!on) remote.release()
                following.withLock {
                    tellOffers()
                    sync()
                }
            }
        }
        scope.launch {
            settings.state.map { it.playback.connect.pauseWhenElsewhere }.distinctUntilChanged().drop(1).collect { pause ->
                if (!pause) remote.release()
            }
        }
        scope.launch {
            settings.state.map { it.playback.connect.deviceName.trim() }.distinctUntilChanged().drop(1).collectLatest {
                delay(RENAME_SETTLE_MS)
                renamed()
                if (controller.isOnline) publisher.connected()
            }
        }
    }

    /** The signed-in server changed (or none is): a different account signs this computer off its last one first. */
    fun follow(next: Connection?) {
        val key = next?.let { "${it.server.id}|${it.server.username}|${it.server.address}" }
        scope.launch {
            following.withLock {
                val switched = key != accountKey
                if (switched && accountKey != null) {
                    remote.release()
                    controller.switchAccount()
                }
                accountKey = key
                connection = next
                _supported.value = next?.listsConnect() == true
                if (switched) offers.setAccount(next?.let { c -> offerFolder(c)?.let { ConnectOfferFiles(it, c.server.address, c.server.username) } })
                tellOffers()
                sync()
            }
        }
    }

    private fun tellOffers() {
        val c = connection
        offers.setConnect(on = c != null && wanted(c), hasPlaces = c?.keepsPlaces() == true)
    }

    /**
     * Signs this computer off now (sign-out, exit), so the others stop showing it at once: its
     * playback as it is now is reported and answered first, and a save of the queue still owed
     * goes alongside.
     */
    suspend fun leave() = coroutineScope {
        remote.release()
        launch { queueSync.leaving() }
        publisher.finalReport()
        controller.leave()
    }

    /** The network came back or the computer woke: the stream is opened again at once. */
    fun reconnect() {
        if (connection?.let(::wanted) == true) controller.reconnect()
    }

    /** The window came back to the front: a stream that dropped meanwhile is tried again. */
    fun cameBack() {
        remote.setAway(false)
        if (connection?.let(::wanted) == true) controller.resume()
    }

    fun wentAway() = remote.setAway(true)

    fun turnOn() = settings.update { it.copy(playback = it.playback.copy(connect = it.playback.connect.copy(enabled = true))) }

    /**
     * The person started a play here (a list, a song, the Play button, a key): a start another
     * device asked for and a take-here still on their way are let go, and a lost device is closed.
     * [newList] says a new list began, which starts a new listening session.
     */
    fun personPlayed(newList: Boolean) {
        executor.supersede()
        offers.personPlayed()
        if (newList) publisher.listStarted()
    }

    /**
     * The person paused the music here (the Pause button, a key, the tray): a start still on its
     * way is cancelled, answered as superseded with no words, its queue dropped, and the music
     * stays where it was.
     */
    fun personPaused() {
        executor.cancel()
        publisher.clearRemoteStart()
    }

    private suspend fun takeSaved(offer: SavedQueueOffer) {
        val saved = queueSync.saved.value?.takeIf { it.offer.changedMs == offer.changedMs } ?: return
        personPlayed(newList = true)
        queueSync.take(saved)
    }

    private fun wanted(c: Connection): Boolean = prefs.enabled && c.listsConnect()

    private suspend fun sync() {
        val c = connection
        if (c != null && wanted(c)) {
            if (controller.status.value != ConnectStatus.Online && controller.status.value != ConnectStatus.Connecting) controller.start()
        } else if (controller.status.value != ConnectStatus.Off) {
            if (c != null && !prefs.enabled) controller.leave(via = transportFor(c)) else controller.stop(ConnectStopReason.TurnedOff)
        }
    }

    fun deviceName(): String = prefs.deviceName.trim().ifEmpty { computerName() }

    private fun capabilities() = ConnectCapabilities(
        canReceivePlayback = true,
        canControlVolume = true,
        canPlayOutside = canPlayOutside(),
        canPlayRadio = true,
        autoplayRestricted = false,
    )

    fun serverNow(): Long {
        val v = controller.view.value
        if (v.serverNowMs <= 0L) return System.currentTimeMillis()
        return v.serverNowMs + (monoNow() - viewMono)
    }

    private fun logTiming(event: String, trackId: String?, positionMs: Long?) {
        timing("connect-timing $event ${serverNow()} ${trackId ?: "-"} ${positionMs ?: "-"}")
    }

    private fun snapshot(): LocalPlayback = snapshot(player.state.value)

    private fun snapshot(state: PlayerState): LocalPlayback {
        val current = state.current?.song
        val radio = current != null && isRadio(current.id)
        val order = state.played + listOfNotNull(state.current) + state.upcoming
        val currentKey = state.current?.key
        val playingMs = state.durationMs.takeIf { it > 0 }
        return LocalPlayback(
            playing = state.playing,
            buffering = state.buffering || (state.playing && !state.soundPlaying),
            positionMs = if (radio) 0 else player.positionMs(),
            playbackRate = state.speed.takeIf { it > 0f } ?: 1f,
            volume = state.volume,
            muted = state.muted,
            shuffle = state.shuffle,
            repeat = ConnectExecutor.wireRepeat(state.repeat),
            sleepTimer = sleepTimer(),
            current = current?.let { if (radio) stationNow(it) else nowPlaying(it, playingMs) },
            queue = if (radio) emptyList() else order.map { entry -> item(entry.song, if (entry.key == currentKey) playingMs else null) },
            index = if (radio) -1 else state.played.size.takeIf { state.current != null } ?: -1,
            radio = radio,
        )
    }

    private fun kindOf(song: Song): String = when {
        isOpenedFile(song.id) -> ConnectTrackKind.LOCAL
        isRadio(song.id) -> ConnectTrackKind.RADIO
        song.isExternal -> ConnectTrackKind.OUTSIDE
        else -> ConnectTrackKind.LIBRARY
    }

    private fun lengthMs(song: Song, playingMs: Long?): Long =
        playingMs ?: player.lengths.lengthMs(song.id, listedLengthMs(song))

    private fun item(song: Song, playingMs: Long?) = LocalQueueItem(
        id = song.id,
        title = song.title,
        artist = song.displayArtist ?: song.artist.orEmpty(),
        album = song.album.orEmpty(),
        coverArtId = song.coverArt,
        durationMs = lengthMs(song, playingMs),
        kind = kindOf(song),
    )

    private fun nowPlaying(song: Song, playingMs: Long?): ConnectNowPlaying {
        val kind = kindOf(song)
        return ConnectNowPlaying(
            trackId = song.id,
            title = song.title,
            artist = song.displayArtist ?: song.artist.orEmpty(),
            album = song.album.orEmpty(),
            coverArtId = song.coverArt,
            durationMs = lengthMs(song, playingMs),
            kind = kind,
            playableRemotely = kind != ConnectTrackKind.LOCAL,
        )
    }

    private fun stationNow(song: Song): ConnectNowPlaying {
        val stream = radioOf(song.id)?.first?.trim().orEmpty()
        val uuid = radioDetailsOf(song.id).uuid.takeIf { it.isNotBlank() }
        val id = stationIds[stream]
        if (id == null) learnStationIds()
        return ConnectNowPlaying(
            title = song.title,
            coverArtId = song.coverArt,
            kind = ConnectTrackKind.RADIO,
            playableRemotely = id != null || uuid != null,
            stationId = id,
            stationUuid = uuid,
            stationName = song.title,
        )
    }

    private fun learnStationIds() {
        val c = connection ?: return
        val key = accountKey ?: return
        if (stationIdsFor == key) return
        stationIdsFor = key
        scope.launch {
            val found = runCatching { serverStations(c) }.getOrNull() ?: run {
                stationIdsFor = null
                return@launch
            }
            stationIds = found.filter { it.streamUrl.isNotBlank() }.associate { it.streamUrl.trim() to it.id }
            publisher.connected()
        }
    }

    private fun sleepTimer(): ConnectSleepTimer? = when (val s = sleep.state.value) {
        is SleepState.Counting -> ConnectSleepTimer(ConnectSleepTimer.TIME, endsAtServerMs = serverNow() + s.remainingMs)
        SleepState.EndOfSong -> ConnectSleepTimer(ConnectSleepTimer.END_OF_TRACK)
        is SleepState.Songs -> ConnectSleepTimer(ConnectSleepTimer.AFTER_SONGS, remainingSongs = s.left)
        else -> null
    }

    fun refreshRemote() {
        _remoteNow.value = remote.snapshot()
    }

    private fun remoteChanged(change: RemoteChange) {
        refreshRemote()
        when (change) {
            is RemoteChange.Lost -> {
                offers.lost(change)
                logTiming("lost", change.trackId, change.positionMs)
                if (stripHidden()) say(strings()["connect.went_offline", "device" to change.name.ifEmpty { otherDevice() }])
            }
            is RemoteChange.HandedBack -> say(strings()["connect.handed_back", "device" to change.name.ifEmpty { otherDevice() }])
            else -> Unit
        }
    }

    private fun remoteFailed(failure: RemoteFailure) {
        if (ConnectWords.quiet(failure.result.errorCode)) return
        val words = ConnectWords.commandFailed(strings(), failure.result.errorCode, failure.device.name.ifEmpty { otherDevice() })
        val retry = failure.retry
        if (retry == null) say(words) else say(words, strings()["connect.retry"]) { scope.launch { retry() } }
    }

    private fun otherDevice(): String = strings()["connect.devices"]

    private fun say(line: String, actionLabel: String? = null, action: (() -> Unit)? = null) = notices(ConnectNotice(line, actionLabel, action))

    private fun send(block: suspend ConnectRemote.() -> ConnectResult) {
        scope.launch { remote.block() }
    }

    fun control(deviceId: String) {
        if (player.state.value.let { it.playing || it.buffering }) {
            queueSync.skipNextPauseSave()
            player.personStarts.unprompted { player.pause() }
        }
        remote.control(deviceId)
        refreshRemote()
    }

    fun stopControlling() {
        remote.release()
        refreshRemote()
    }

    /** Moves the music to [toId], from the device it plays on now; on success, steers it there. */
    fun moveTo(toId: String, fromId: String? = null) {
        if (moveInFlight) return
        val v = controller.view.value
        val s = player.state.value
        val from = ConnectChoice.moveSource(v, remote.targetId, s.playing, s.current != null, fromId)
        val to = v.device(toId)?.name?.ifEmpty { null } ?: otherDevice()
        val fromName = v.device(from)?.name?.ifEmpty { null } ?: otherDevice()
        val here = toId == v.selfDeviceId
        moveInFlight = true
        _moving.value = to.takeUnless { here }
        if (!here) offers.movingTo(to)
        if (from == v.selfDeviceId) movedFromHereUntil = monoNow() + OWN_MOVE_QUIET_MS
        scope.launch {
            val slow = scope.launch {
                delay(SLOW_MOVE_MS)
                say(strings()["connect.moving_to", "device" to to])
                delay(StartWait.STARTING_WORDS_MS - SLOW_MOVE_MS)
                if (stripHidden()) say(ConnectWords.stillStarting(strings(), to.takeUnless { here }))
            }
            val result = try {
                controller.transfer(toId, from)
            } finally {
                slow.cancel()
                _moving.value = null
                moveInFlight = false
                if (!here) offers.movingTo(null)
            }
            if (!result.ok) {
                if (ConnectWords.quiet(result.errorCode)) return@launch
                val words = ConnectWords.moveFailed(strings(), result.errorCode, to, fromName, here = here, message = result.message)
                if (ConnectWords.moveRetries(result.errorCode)) say(words, strings()["connect.retry"]) { moveTo(toId, from) } else say(words)
                return@launch
            }
            say(ConnectWords.moved(strings(), result, to, fromName, here = here))
            if (here) remote.release() else remote.control(toId)
            refreshRemote()
        }
    }

    fun moveHere() {
        val v = controller.view.value
        val self = v.selfDeviceId.takeIf { it.isNotEmpty() } ?: return
        val from = remote.targetId
            ?: v.activeDeviceId?.takeIf { it != self }
            ?: v.others.firstOrNull { it.online && it.playing }?.deviceId
            ?: return
        moveTo(self, fromId = from)
    }

    fun togglePlay() = send { togglePlay() }
    fun play() = send { play() }
    fun pause() = send { pause() }
    fun next() = send { next() }
    fun previous() = send { previous() }
    fun stop() = send { stop() }
    fun setShuffle(on: Boolean) = send { setShuffle(on) }
    fun cycleRepeat() = send { cycleRepeat() }
    fun jumpTo(row: Int) = send { jumpTo(row) }
    fun removeRow(row: Int) = send { removeRow(row) }
    fun clearUpcoming() = send { clearUpcoming() }

    fun seekTo(positionMs: Long) = remote.seek(positionMs)

    fun seekBy(deltaMs: Long): Boolean {
        val now = remote.snapshot() ?: return false
        if (now.device.current?.kind == ConnectTrackKind.RADIO) return false
        remote.seek((now.positionMs + deltaMs).coerceAtLeast(0))
        return true
    }

    fun remoteVolume(volume: Float) = remote.setVolume(volume)

    fun remoteMute(muted: Boolean) {
        val d = remote.snapshot()?.device ?: return
        if (d.muted != muted) send { toggleMute() }
    }

    fun remoteStepVolume(delta: Float) {
        val d = remote.snapshot()?.device ?: return
        val now = VolumeLevel(d.volume ?: VolumeLevel.DEFAULT_LEVEL, d.muted)
        val next = now.step(delta)
        if (next == now) return
        remote.setVolume(if (next.muted) 0f else next.level)
    }

    /** Songs picked here while steering another device play there, with a way to bring them back. */
    fun playTracks(songs: List<Song>, start: Int, shuffle: Boolean) {
        val tapped = songs.getOrNull(start)?.id
        if (tapped != null && isRadio(tapped)) return playStationThere(tapped)
        val ids = songs.map { it.id }
        val playable = ids.withIndex().filter { (_, id) -> !isOpenedFile(id) && !isRadio(id) }
        if (playable.isEmpty()) return say(strings()["connect.err_local_only", "from" to deviceName(), "device" to remoteName()])
        val at = playable.indexOfFirst { it.index >= start }.coerceAtLeast(0)
        scope.launch {
            val result = remote.playTracks(playable.map { it.value }, at, shuffle = shuffle.takeIf { it })
            if (result.ok) say(strings()["connect.playing_on", "device" to remoteName()], strings()["connect.move_here"]) { moveHere() }
        }
    }

    private fun playStationThere(radioSongId: String) {
        val stream = radioOf(radioSongId)?.first?.trim().orEmpty()
        val uuid = radioDetailsOf(radioSongId).uuid.takeIf { it.isNotBlank() }
        val id = stationIds[stream]
        if (id == null && uuid == null) return say(strings()["connect.err_radio", "device" to remoteName()])
        scope.launch {
            val result = remote.playRadio(id, uuid)
            if (result.ok) say(strings()["connect.playing_on", "device" to remoteName()], strings()["connect.move_here"]) { moveHere() }
        }
    }

    fun playNext(songs: List<Song>) = queueThere(songs, next = true)

    fun addToQueue(songs: List<Song>) = queueThere(songs, next = false)

    private fun queueThere(songs: List<Song>, next: Boolean) {
        val ids = songs.map { it.id }.filter { !isOpenedFile(it) && !isRadio(it) }
        if (ids.isEmpty()) return say(strings()["connect.err_local_only", "from" to deviceName(), "device" to remoteName()])
        scope.launch {
            val result = if (next) remote.playNext(ids) else remote.addToQueue(ids)
            if (result.ok) say(strings()[if (next) "connect.playing_next_on" else "connect.added_on", "device" to remoteName()])
        }
    }

    fun remoteName(): String = remote.snapshot()?.device?.name?.ifEmpty { null } ?: otherDevice()

    companion object {
        const val PLATFORM = "desktop"
        const val TICK_MS = 1_000L
        const val SLOW_MOVE_MS = 700L
        const val OWN_MOVE_QUIET_MS = 5_000L
        const val RENAME_SETTLE_MS = 600L
    }
}
