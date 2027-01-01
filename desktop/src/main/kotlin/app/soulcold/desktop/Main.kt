package app.soulcold.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.soulcold.design.ArrowKeys
import app.soulcold.design.WarmCrispIcons
import app.soulcold.design.FocusVisibility
import app.soulcold.design.LocalTyping
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.design.ProvideWindowLook
import app.soulcold.design.TypingState
import app.soulcold.desktop.audio.CHECK_PLAY
import app.soulcold.desktop.audio.EnginePlayer
import app.soulcold.desktop.audio.checkSound
import app.soulcold.desktop.library.coverLoader
import app.soulcold.desktop.library.followCoversAhead
import app.soulcold.desktop.nav.KeyPress
import app.soulcold.desktop.nav.shortcutFor
import app.soulcold.desktop.ui.collectSlice
import app.soulcold.desktop.server.Accounts
import app.soulcold.desktop.settings.AppPlaces
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.SettingsOpen
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.ui.waitForSettings
import app.soulcold.server.NEW_MUSIC_LOOK_MS
import kotlin.system.exitProcess
import app.soulcold.desktop.settings.WindowSpot
import app.soulcold.desktop.settings.currentOs
import app.soulcold.desktop.settings.systemReducesMotion
import app.soulcold.desktop.settings.systemTextScale
import app.soulcold.desktop.settings.textScale
import app.soulcold.desktop.system.AudioDropZone
import app.soulcold.desktop.system.DeviceMode
import app.soulcold.desktop.window.LocalAwtWindow
import app.soulcold.desktop.window.isMacFullScreenKey
import app.soulcold.desktop.window.toggleMacFullScreen
import app.soulcold.desktop.system.LocalSystem
import app.soulcold.desktop.system.PortalWatcher
import app.soulcold.desktop.system.MemoryLog
import app.soulcold.desktop.system.logFolder
import app.soulcold.desktop.system.memoryLineMinutes
import app.soulcold.desktop.system.LineContext
import app.soulcold.desktop.system.LineSources
import app.soulcold.desktop.system.MemoryEvents
import app.soulcold.desktop.system.RenderApis
import app.soulcold.desktop.system.isSoftwareApi
import app.soulcold.desktop.system.lookFields
import app.soulcold.desktop.system.readOnWindowThread
import app.soulcold.desktop.system.screenText
import app.soulcold.desktop.system.windowFacts
import app.soulcold.desktop.audio.SoundTarget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import app.soulcold.desktop.system.SOAK_RUN
import app.soulcold.desktop.system.SingleInstance
import app.soulcold.desktop.system.SystemIntegration
import app.soulcold.desktop.system.endProcessOnFailure
import app.soulcold.desktop.system.letRunningSoulColdComeForward
import app.soulcold.desktop.system.preloadStartClasses
import app.soulcold.desktop.system.rendererText
import app.soulcold.desktop.system.startMemoryLog
import app.soulcold.desktop.ui.GpuCacheTrim
import app.soulcold.desktop.system.soakRun
import app.soulcold.desktop.system.startsInTray
import app.soulcold.desktop.system.useAppNatives
import app.soulcold.audio.crashTestPanic
import app.soulcold.desktop.audio.EnginePanic
import app.soulcold.desktop.server.osName
import app.soulcold.desktop.system.CrashHooks
import app.soulcold.desktop.system.CrashNeedles
import app.soulcold.desktop.system.CrashNote
import app.soulcold.desktop.system.CrashTrigger
import app.soulcold.desktop.system.CrashWindowRoot
import app.soulcold.desktop.system.NoteKind
import app.soulcold.desktop.system.TriggerContext
import app.soulcold.desktop.system.desktopCrashRuntime
import app.soulcold.desktop.ui.FollowLateCloses
import app.soulcold.desktop.ui.ListFocus
import app.soulcold.desktop.ui.LocalListFocus
import app.soulcold.desktop.ui.LocalSoftwareDrawing
import app.soulcold.desktop.ui.LocalWindowShown
import app.soulcold.desktop.ui.Opening
import app.soulcold.desktop.ui.Shell
import app.soulcold.desktop.ui.chromeDark
import app.soulcold.desktop.ui.paletteFor
import app.soulcold.desktop.update.DesktopUpdates
import app.soulcold.desktop.window.Frame
import app.soulcold.desktop.window.darkTitleBar
import app.soulcold.desktop.window.gtkVariant
import app.soulcold.desktop.window.macAppearance
import app.soulcold.theme.ResolvedPalette
import kotlinx.coroutines.flow.MutableStateFlow
import app.soulcold.desktop.window.MIN_HEIGHT
import app.soulcold.desktop.window.MIN_WIDTH
import app.soulcold.desktop.window.keepsSpot
import app.soulcold.desktop.window.placeWindow
import app.soulcold.desktop.window.setWindowsFrameMaximized
import app.soulcold.desktop.window.appTextPixels
import app.soulcold.desktop.window.systemTextPixels
import app.soulcold.desktop.window.useTextPixels
import app.soulcold.design.TextLook
import app.soulcold.desktop.window.screenAreas
import app.soulcold.desktop.window.seeThroughMacTitleBar
import app.soulcold.i18n.AppLanguage
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.SoulColdStrings
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.awt.Dimension
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.io.File
import javax.swing.SwingUtilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import app.soulcold.desktop.system.SnowflakeArt
import app.soulcold.desktop.system.SnowflakePainter
import java.awt.image.BufferedImage
import java.util.concurrent.CompletableFuture
import kotlinx.coroutines.withContext

// The window's icons, one drawn from the vector for each size Windows may
// ask for, made beside the start so they are ready when the window shows.
private fun windowIconsAhead(): CompletableFuture<List<BufferedImage>> =
    CompletableFuture.supplyAsync { runCatching { SnowflakeArt.windowIcons() }.getOrDefault(emptyList()) }

// What the window runs once the app is made.
private class Opened(val app: AppState, val system: SystemIntegration, val updates: DesktopUpdates)

// How long the window waits for its first frame before the app is made in
// any case (a window starting in the tray draws none).
private const val FIRST_FRAME_WAIT_MS = 500L

// The most the app waits for the opening's snowflake to come in before it is
// made in any case (it lands in about 0.4 s).
private const val OPENING_WAIT_MS = 700L

// The app's image loader: covers through the app's client, and a sign-in
// page answering in a cover's place refused by the accounts' security.
fun appCoverLoader(context: PlatformContext, http: OkHttpClient, cacheDir: File, accounts: Accounts): ImageLoader =
    coverLoader(context, http, cacheDir, accounts.security.refuseHtml())

@OptIn(FlowPreview::class)
fun main(args: Array<String>) {
    // Before anything touches JNA.
    useAppNatives()
    // A headless crash test, before the instance claim, so a running SoulCold never takes the arguments.
    if (args.firstOrNull() == "--crash-test") {
        exitProcess(runHeadlessCrashTest(args.toList()))
    }
    // The start's classes, read ahead beside everything below.
    preloadStartClasses()
    val places = AppPlaces.forSystem()
    // Crash notes: the recorder, the engine's panic folder and the default
    // handler for every other thread.
    val logs = logFolder(currentOs(), places)
    val processStartMs = ProcessHandle.current().info().startInstant().map { it.toEpochMilli() }.orElse(System.currentTimeMillis())
    CrashNote.install(File(logs, CrashNote.FOLDER), processStartMs = processStartMs, onNote = { CrashHooks.runtime?.noteArrived() })
    Thread.setDefaultUncaughtExceptionHandler(CrashNote.chain(Thread.getDefaultUncaughtExceptionHandler(), NoteKind.Error))
    EnginePanic.config = EnginePanic.Config(
        File(logs, CrashNote.FOLDER), System.getProperty("soulcold.version") ?: "unknown", System.getProperty("soulcold.build") ?: "0",
        osName(currentOs()), processStartMs, java.time.ZoneId.systemDefault().id,
    )
    // One SoulCold at a time: launching it again hands the files and links to
    // the running one, which comes forward, and ends here.
    val claim = SingleInstance.claim(places.config, args.toList(), beforeHandover = ::letRunningSoulColdComeForward)
    if (claim is SingleInstance.Claim.HandedOver) return
    val instance = (claim as? SingleInstance.Claim.First)?.instance
    // The settings, or, while another program holds their file, a small
    // window of its own that waits for it: SoulCold never opens on its defaults
    // while the file is there. Closing that window quits.
    val settings = when (val opening = SettingsStore.open(File(places.config, SettingsStore.FILE_NAME), SettingsStore.APP_WRITE_DELAY_MS)) {
        is SettingsOpen.Opened -> opening.store
        is SettingsOpen.Held -> waitForSettings(opening) ?: exitProcess(0)
    }
    val os = currentOs()
    val trigger = if (instance != null) CrashTrigger.read(logs) else null
    // Text smoothed as the system smooths its own, decided before any text
    // style is first read.
    appTextPixels = systemTextPixels(os)
    TextLook.colour = appTextPixels != null
    // The slow part (the HTTP client, the password store, the audio engine
    // and the rest) starts now on threads of its own; the window shows
    // while it runs, and the app is made once it is in.
    val startup = Startup(settings, places, os)
    // Whether the computer is in dark mode, known before any window so the
    // first frame is already in the right theme. Linux asks the desktop
    // portal, and the launch waits for its answer only with Match on.
    val portal = if (os == DesktopOs.Linux) PortalWatcher().also { it.start() } else null
    val deviceDark = MutableStateFlow(DeviceMode.seed(os, portal, waitForPortal = settings.current.appearance.themeMatch))
    // The system's own "Animation effects" (or Reduce motion), read again
    // whenever the window comes forward, so a change applies without a restart.
    var systemCalm by mutableStateOf(false)
    // The system's text size, read the same way.
    var systemText by mutableStateOf(1f)
    val icons = windowIconsAhead()
    val snowflake = SnowflakePainter()
    val inTray = startsInTray(args.toList())
    // The opening comes in quietly when the listener asked for calm motion.
    val calmStart = settings.current.appearance.calmMotion
    // A failure that ends the window ends SoulCold, so the next launch starts
    // afresh instead of handing over to an SoulCold with no window.
    endProcessOnFailure(Thread.currentThread())

    application {
      CrashWindowRoot {
        if (CrashProbe.main) error("crash test: application composition")
        LaunchedEffect(trigger) {
            if (trigger != null) {
                kotlinx.coroutines.delay(1500)
                CrashTrigger.fire(trigger, crashTriggerContext())
            }
        }
        // The app, once made; until then the window shows its first frame.
        var opened by remember { mutableStateOf<Opened?>(null) }
        val ready = opened
        // The opening's snowflake is far enough in, and later gone.
        var entered by remember { mutableStateOf(false) }
        var openingGone by remember { mutableStateOf(false) }
        val spot = remember { placeWindow(settings.current.window, screenAreas()) }
        // Windows and Linux get the app's own glass frame unless the
        // listener asked for the system's; macOS keeps its own lights.
        val custom = remember { os != DesktopOs.Mac && !settings.current.systemTitleBar }
        val windowState = rememberWindowState(
            placement = if (spot.maximized && !custom) WindowPlacement.Maximized else WindowPlacement.Floating,
            position = WindowPosition(spot.x.dp, spot.y.dp),
            size = DpSize(spot.width.dp, spot.height.dp),
        )
        val typing = remember { TypingState() }
        val lists = remember { ListFocus() }
        // Whether the keyboard is moving about (rings show), and whether a
        // focused control holds the arrow keys (a slider).
        val keyboard = remember { FocusVisibility() }
        val arrows = remember { ArrowKeys() }
        var frame by remember { mutableStateOf<Frame?>(null) }
        // The system window, once made, for the keys that act on it.
        var awtWindow by remember { mutableStateOf<java.awt.Window?>(null) }
        // Where the window last was at its own size, for the next run.
        var floating by remember { mutableStateOf(spot.copy(maximized = false)) }
        fun maximizedNow() = frame?.maximized ?: (windowState.placement == WindowPlacement.Maximized)
        fun keepPlace() = settings.update { it.copy(window = floating.copy(maximized = maximizedNow())) }
        fun close() {
            keepPlace()
            val made = opened
            made?.app?.beforeQuit()
            settings.flush()
            if (made != null) {
                // A ready update goes in now when the listener chose that.
                made.updates.onQuit()
                made.system.close()
                made.app.player.close()
            }
            exitApplication()
        }
        // Closing the window quits, or with the setting on, leaves SoulCold
        // playing in the tray.
        fun closeWindow() {
            val system = opened?.system
            if (system == null || !system.closesToTray) return close()
            keepPlace()
            system.hideWindow()
        }
        // Makes the app from what Startup got ready, on the window's thread.
        fun open(parts: StartupParts): Opened {
            systemCalm = parts.systemCalm
            systemText = parts.systemText
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
            val app = makeApp(settings, places, os, parts, scope, deviceDark, portal)
            val crash = desktopCrashRuntime(settings, app.accounts, os, scope, logs)
            app.crash = crash
            CrashHooks.runtime = crash
            app.accounts.onNeedlesRemoved = { CrashNeedles.record(logs, it, System.currentTimeMillis()) }
            crash.start()
            crash.startWatchdog()
            val system = SystemIntegration(app, places, os, instance, inTray).also { app.toggleMiniPlayer = it::toggleMiniPlayer }
            return Opened(app, system, parts.updates)
        }
        if (ready != null) {
            System.getProperty(CHECK_PLAY)?.let { path ->
                LaunchedEffect(ready) {
                    checkSound(ready.app, File(path)) {
                        ready.system.close()
                        ready.app.player.close()
                        exitApplication()
                    }
                }
            }
            System.getProperty(SOAK_RUN)?.let { path ->
                LaunchedEffect(ready) { soakRun(ready.app, File(path)) }
            }
            LaunchedEffect(ready) {
                // The covers of the song on and the next ones, ready ahead.
                launch { followCoversAhead(ready.app.player, { ready.app.connection?.client }, { SingletonImageLoader.get(PlatformContext.INSTANCE) }) }
                ready.system.quit = ::close
                ready.system.start(args.toList())
                ready.updates.start(ready.app.scope)
            }
        }
        // Covers load only once the app is made, so the client is ready.
        setSingletonImageLoaderFactory { context -> appCoverLoader(context, startup.now().http, places.cache, startup.now().accounts) }

        Window(
            onCloseRequest = ::closeWindow,
            state = windowState,
            // Before the app is made: shown, unless it starts in the tray.
            visible = ready?.system?.windowVisible ?: !inTray,
            title = "SoulCold",
            undecorated = custom,
            // Windows still sees the app's own maximized window as floating.
            resizable = os != DesktopOs.Windows || frame?.maximized != true,
            onPreviewKeyEvent = { event ->
                val made = opened ?: return@Window false
                val app = made.app
                val system = made.system
                if (event.type != KeyEventType.KeyDown) return@Window false
                // Tab, the Menu key, and the arrows in a list, a menu or a
                // slider are the keyboard finding its way: rings show.
                val finding = event.key == Key.Tab || event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed) ||
                    (event.key in WalkKeys && (lists.active || arrows.claimed || app.popups.open))
                if (finding) keyboard.keyboard = true
                // New keys for a global shortcut, being pressed in Settings.
                if (system.shortcuts.recording != null) {
                    return@Window system.shortcuts.pressed((event.nativeKeyEvent as? java.awt.event.KeyEvent)?.keyCode ?: 0, event.isCtrlPressed, event.isAltPressed, event.isShiftPressed, event.isMetaPressed)
                }
                // Control-Command-F in or out of full screen, as every Mac app does.
                if (app.mac && isMacFullScreenKey(event.key, event.isCtrlPressed, event.isMetaPressed, event.isAltPressed, event.isShiftPressed)) {
                    awtWindow?.let(::toggleMacFullScreen)
                    return@Window true
                }
                dispatchWindowKey(
                    app = app,
                    typing = typing.active,
                    list = lists.active,
                    arrows = arrows.claimed,
                    menuSettings = system.macSettingsMenu,
                    key = event.key,
                    ctrl = event.isCtrlPressed,
                    alt = event.isAltPressed,
                    shift = event.isShiftPressed,
                    meta = event.isMetaPressed,
                    utf16CodePoint = event.utf16CodePoint,
                )
            },
        ) {
            if (CrashProbe.window) error("crash test: window composition")
            // Before the window first draws, so its surfaces know their pixels.
            remember { useTextPixels(window, appTextPixels) }
            remember(window) { awtWindow = window }
            // What the drawing let go of closes as this window draws.
            FollowLateCloses()
            WarmCrispIcons()
            LaunchedEffect(Unit) {
                val drawn = withContext(Dispatchers.IO) { icons.get() }
                if (drawn.isNotEmpty()) window.iconImages = drawn
            }
            val own = remember { if (custom) Frame(window, windowState) else null }
            if (own != null && os == DesktopOs.Windows) {
                val maximized = own.maximized
                DisposableEffect(window, maximized) {
                    fun updateFrame() {
                        if (window.isDisplayable) setWindowsFrameMaximized(window, maximized)
                    }
                    val onPeerChanged = HierarchyListener { event ->
                        if (event.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong() != 0L) updateFrame()
                    }
                    window.addHierarchyListener(onPeerChanged)
                    updateFrame()
                    onDispose { window.removeHierarchyListener(onPeerChanged) }
                }
            }
            LaunchedEffect(Unit) {
                frame = own
                window.minimumSize = Dimension(MIN_WIDTH.toInt(), MIN_HEIGHT.toInt())
                if (os == DesktopOs.Mac) seeThroughMacTitleBar(window)
                if (own != null && spot.maximized) own.maximize()
                // The first frame on screen, then the app: making it and
                // drawing it keep this thread busy a while.
                withTimeoutOrNull(FIRST_FRAME_WAIT_MS) {
                    withFrameNanos { }
                    withFrameNanos { }
                }
                val parts = startup.parts()
                // The snowflake comes in while that work runs. Making the app
                // holds this thread, so it waits for the snowflake to land
                // rather than freeze it part way; a tray start draws nothing
                // and never waits.
                if (!inTray) withTimeoutOrNull(OPENING_WAIT_MS) { snapshotFlow { entered }.first { it } }
                opened = open(parts)
            }
            if (ready != null) {
                LaunchedEffect(ready) {
                    val app = ready.app
                    val system = ready.system
                    system.watch(window)
                    // A line every 10 minutes on the app's memory, for bug reports.
                    val logs = logFolder(os)
                    startMemoryLog(
                        scope = app.scope,
                        log = MemoryLog(logs),
                        renderer = { rendererText(window) },
                        state = {
                            val where = when {
                                system.miniPlayerOpen -> "mini"
                                !system.windowVisible -> "tray"
                                windowState.isMinimized -> "minimized"
                                else -> "shown"
                            }
                            // What the window shows, read on its own thread; a busy
                            // thread leaves it unread and the line is still written.
                            LineContext(where, app.player.state.value.playing, readOnWindowThread { windowFacts(app) })
                        },
                        sources = LineSources(queued = { (app.player as? EnginePlayer)?.engine?.queued() }),
                        reopens = { (app.player as? EnginePlayer)?.engine?.deviceReopens() },
                        everyMinutes = memoryLineMinutes(System.getProperty(SOAK_RUN) != null),
                    )
                    GpuCacheTrim.start(app.scope)
                    // The sound's output changing, as an event line; the first
                    // device opened is not a change.
                    launch {
                        (app.player as? SoundTarget)?.deviceKey?.filterNotNull()?.collect { id ->
                            MemoryEvents.app.noteChange("output", "main", "changed", value = id)
                        }
                    }
                    // The settings that shape the look, as a look line when they change.
                    launch {
                        app.settings.state.map { lookFields(it) }.distinctUntilChanged().debounce(2_000).collect { MemoryEvents.app.look(it) }
                    }
                    // Music the server took in is looked for now and then
                    // while SoulCold runs, and on coming back to it; the library
                    // decides whether a look is due.
                    launch {
                        while (true) {
                            delay(NEW_MUSIC_LOOK_MS)
                            app.library?.look()
                        }
                    }
                    // Coming back to SoulCold is when a queue from the phone is worth a look.
                    window.addWindowFocusListener(object : WindowAdapter() {
                        override fun windowGainedFocus(e: WindowEvent?) {
                            app.queueSync.check()
                            app.library?.look()
                            app.refreshOnReturn()
                            Thread {
                                val calm = systemReducesMotion(os)
                                val text = systemTextScale(os)
                                SwingUtilities.invokeLater {
                                    systemCalm = calm
                                    systemText = text
                                }
                            }.apply { isDaemon = true }.start()
                        }
                    })
                    system.focusWindow = {
                        windowState.isMinimized = false
                        window.isVisible = true
                        window.toFront()
                        window.requestFocus()
                    }
                }
            }
            // Remembers the window's own size and place as it changes, and
            // saves it once it settles, so a crash does not lose it.
            LaunchedEffect(Unit) {
                var wasMinimized = false
                snapshotFlow { Triple(windowState.position, windowState.size, maximizedNow() || windowState.placement != WindowPlacement.Floating) to windowState.isMinimized }
                    .debounce(700)
                    .collect { (where, minimized) ->
                        // A window just minimized has its graphics card cache emptied soon.
                        if (minimized && !wasMinimized) GpuCacheTrim.soon()
                        wasMinimized = minimized
                        val (position, size, filled) = where
                        if (position is WindowPosition.Absolute && keepsSpot(minimized, filled, position.x.value, position.y.value)) {
                            floating = WindowSpot(position.x.value, position.y.value, size.width.value, size.height.value)
                        }
                        keepPlace()
                    }
            }
            // Whether the window fell back to drawing without the graphics
            // card: from its callback, and from the memory log's read of the
            // window on each line, which also logs the change.
            var software by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                RenderApis.app.register(RenderApis.Which.Main, window, { it.renderApi.name }) { api -> software = isSoftwareApi(api) }
                fun check() = RenderApis.app.seen(RenderApis.Which.Main, window.renderApi.name)
                check()
                window.onRenderApiChanged(::check)
                // The screen the window is on, for the memory log; the first is not a change.
                fun screen() {
                    screenText(window)?.let { MemoryEvents.app.noteChange("screen", "main", "main $it") }
                }
                screen()
                window.addPropertyChangeListener("graphicsConfiguration") { screen() }
            }
            // The theme this window is drawn in: the app's once it is made,
            // the one the settings name until then.
            val startPalette = remember { paletteFor(settings.current, deviceDark.value) }
            remember { SoulColdStrings.setLanguage(AppLanguage.fromCode(settings.current.appearance.language)) }
            val palette = ready?.app?.palette?.collectAsState()?.value ?: startPalette
            KeepDeviceMode(os, deviceDark, portal)
            CompositionLocalProvider(LocalWindowShown provides ((ready?.system?.windowVisible ?: !inTray) && !windowState.isMinimized)) {
                KeepChrome(window, os, custom, palette, ready?.app)
            }
            ProvideSoulColdTheme(palette) {
            Box(Modifier.fillMaxSize()) {
            if (ready != null) {
                val app = ready.app
                val system = ready.system
                val look by app.settings.collectSlice("windowLook") { Triple(it.appearance.textSize, it.appearance.calmMotion, it.appearance.language) }
                LaunchedEffect(look.third) { SoulColdStrings.setLanguage(AppLanguage.fromCode(look.third)) }
                // Every word grows with the text size; nothing else does.
                val density = LocalDensity.current
                val words = textScale(look.first, systemText)
                ProvideWindowLook(reduceMotion = look.second || systemCalm, focus = keyboard, arrows = arrows) {
                    CompositionLocalProvider(
                        LocalSoulColdStrings provides SoulColdStrings.current,
                        LocalDensity provides Density(density.density, density.fontScale * words),
                        LocalTyping provides typing,
                        LocalSystem provides system,
                        LocalListFocus provides lists,
                        LocalWindowShown provides (system.windowVisible && !windowState.isMinimized),
                        LocalSoftwareDrawing provides software,
                        LocalAwtWindow provides window,
                    ) {
                        AudioDropZone(system::openFiles) { Shell(app, own, ::closeWindow) }
                    }
                }
            }
            // Over the app until it has drawn, then fading away.
            if (!openingGone) {
                Opening(snowflake, calm = calmStart, leaving = ready != null, onEntered = { entered = true }, onGone = { openingGone = true })
            }
            }
            }
        }
        if (ready != null) with(ready.system) { Surfaces(null) }
      }
    }
}

// Keeps the app's idea of the computer's dark or light mode current: the
// window system's on Windows and macOS, the desktop portal's on Linux.
// Placed in the main window, which stays composed while it is hidden.
@Composable
fun KeepDeviceMode(os: DesktopOs, deviceDark: MutableStateFlow<Boolean>, portal: PortalWatcher?) {
    if (os == DesktopOs.Linux) {
        LaunchedEffect(portal) { portal?.dark?.collect { deviceDark.value = it } }
    } else {
        val dark = isSystemInDarkTheme()
        LaunchedEffect(dark) { deviceDark.value = dark }
    }
}

// Draws the window's own frame (the system title bar, the traffic lights,
// the GTK title bar) dark or light to match what is under it, again each
// time the window shows.
@Composable
private fun KeepChrome(window: ComposeWindow, os: DesktopOs, ownFrame: Boolean, palette: ResolvedPalette, app: AppState?) {
    val dark = chromeDark(palette, app != null && app.fullPlayer && app.connection != null)
    val shown = LocalWindowShown.current
    LaunchedEffect(dark, shown) {
        when (os) {
            DesktopOs.Windows -> if (!ownFrame) darkTitleBar(window, dark)
            DesktopOs.Mac -> macAppearance(window, dark)
            DesktopOs.Linux -> if (!ownFrame) gtkVariant(window, dark)
        }
    }
}

// The keys that walk a list or a menu.
private val WalkKeys = setOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight, Key.PageUp, Key.PageDown, Key.MoveHome, Key.MoveEnd)

internal fun dispatchWindowKey(
    app: AppState,
    typing: Boolean,
    list: Boolean,
    arrows: Boolean,
    menuSettings: Boolean,
    key: Key,
    ctrl: Boolean,
    alt: Boolean,
    shift: Boolean,
    meta: Boolean,
    utf16CodePoint: Int,
): Boolean {
    val press = KeyPress(key, ctrl, alt, shift, meta)
    val effectivelyTyping = typing || (app.omnibox.open && app.pendingSearchFocus)
    val shortcut = shortcutFor(press, app.mac, effectivelyTyping, list, arrows = arrows || app.popups.open, menuSettings = menuSettings)
    if (shortcut != null) return app.perform(shortcut, effectivelyTyping)
    if (!typing && app.omnibox.open && app.pendingSearchFocus) {
        return bufferPendingOmniboxKey(app, key, utf16CodePoint, ctrl, alt, meta)
    }
    return false
}

internal fun bufferPendingOmniboxKey(
    app: AppState,
    key: Key,
    utf16CodePoint: Int,
    ctrl: Boolean,
    alt: Boolean,
    meta: Boolean,
): Boolean {
    if (ctrl || alt || meta) return false
    if (key == Key.Backspace) {
        val current = app.pendingSearchText
        if (current.isNotEmpty()) {
            val end = current.offsetByCodePoints(current.length, -1)
            app.pendingSearchText = current.substring(0, end)
        }
        return true
    }
    val valid = utf16CodePoint >= 0x20 &&
        utf16CodePoint != 0x7F &&
        utf16CodePoint != 0xFFFF &&
        !Character.isISOControl(utf16CodePoint) &&
        (utf16CodePoint < 0xF700 || utf16CodePoint > 0xF8FF) &&
        Character.getType(utf16CodePoint) != Character.PRIVATE_USE.toInt()
    if (!valid) return false
    app.pendingSearchText += String(Character.toChars(utf16CodePoint))
    return true
}

// What a crash test flips, read by the compositions above.
object CrashProbe {
    var main by mutableStateOf(false)
    var window by mutableStateOf(false)
}

private fun crashTriggerContext() = TriggerContext(
    window = { CrashProbe.window = true },
    main = { CrashProbe.main = true },
    engine = { crashTestPanic() },
    freeze = { javax.swing.SwingUtilities.invokeLater { Thread.sleep(8_000) } },
    error = { Thread({ error("crash test: background thread") }, "crash-test").start() },
    native = { com.sun.jna.Pointer(0).setInt(0, 1) },
)

// `--crash-test engine-panic`: loads the engine, sets the note folder, panics
// on purpose inside it, prints `note=<path>` and ends. It opens no window and
// starts no audio. Returns the exit code.
internal fun runHeadlessCrashTest(args: List<String>, out: (String) -> Unit = ::println): Int {
    if (args.getOrNull(1) != "engine-panic") {
        out("unknown crash test")
        return 2
    }
    val os = currentOs()
    val folder = File(logFolder(os), CrashNote.FOLDER)
    folder.mkdirs()
    EnginePanic.config = EnginePanic.Config(
        folder, System.getProperty("soulcold.version") ?: "unknown", System.getProperty("soulcold.build") ?: "0",
        osName(os), System.currentTimeMillis(), java.time.ZoneId.systemDefault().id,
    )
    EnginePanic.setup()
    try {
        crashTestPanic()
    } catch (_: app.soulcold.audio.InternalException) {
    }
    val note = folder.listFiles { f -> f.name.startsWith("engine-panic-") && f.name.endsWith(".txt") }.orEmpty().maxByOrNull { it.lastModified() }
    if (note == null) {
        out("no note was written")
        return 1
    }
    out("note=${note.absolutePath}")
    return 0
}
