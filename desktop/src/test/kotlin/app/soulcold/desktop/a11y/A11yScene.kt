package app.soulcold.desktop.a11y

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.soulcold.design.ArrowKeys
import app.soulcold.design.FocusVisibility
import app.soulcold.design.LocalTyping
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.design.ProvideWindowLook
import app.soulcold.design.TypingState
import app.soulcold.desktop.AppState
import app.soulcold.desktop.FakeServer
import app.soulcold.desktop.hotkeys.FakeHotkeys
import app.soulcold.desktop.settings.AppPlaces
import app.soulcold.desktop.system.LocalSystem
import app.soulcold.desktop.system.SystemIntegration
import app.soulcold.desktop.player.DesktopPlayer
import app.soulcold.desktop.player.SilentPlayer
import app.soulcold.desktop.player.wash.LocalWashProbe
import app.soulcold.desktop.secrets.SessionOnlySecrets
import app.soulcold.desktop.server.Accounts
import app.soulcold.desktop.server.Connection
import app.soulcold.subsonic.ConnectApi
import app.soulcold.subsonic.ConnectTransport
import app.soulcold.desktop.server.SignInOutcome
import app.soulcold.desktop.server.readCapped
import app.soulcold.desktop.settings.AppSettings
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.songJson
import app.soulcold.desktop.ui.AmbienceProbe
import app.soulcold.desktop.ui.Shell
import app.soulcold.desktop.update.DesktopUpdates
import app.soulcold.i18n.AppLanguage
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.lyrics.OnlineLyrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.File
import java.nio.file.Path
import javax.swing.SwingUtilities

// The whole window, signed in to a pretend server with a small library, on
// the silent player, drawn off screen at one pixel a dp, for reading what a
// screen reader and the keyboard get.
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class A11yScene(
    folder: File,
    reduceMotion: Boolean = false,
    val width: Int = 1440,
    val height: Int = 900,
    // A picture every song shares as its cover, or none.
    cover: ByteArray? = null,
    // Its id: covers are kept by server name and id for the whole run, so
    // each picture needs its own.
    coverId: String = "c1",
    look: (AppSettings) -> AppSettings = { it },
    // How much bigger the words are, as the text size setting makes them.
    textScale: Float = 1f,
    // The extensions the pretend server lists, like "songLyrics:2".
    extensions: List<String> = listOf(),
    // What plays: the silent player unless a test brings its own.
    player: DesktopPlayer = SilentPlayer(),
    // Around the window, for a test that sets something for all of it.
    wrap: @Composable (@Composable () -> Unit) -> Unit = { it() },
    // The system the app runs on.
    os: DesktopOs = DesktopOs.Windows,
    // Ties to the system (its tray, notifications, mini player, keys from
    // any app, and Discord in a build with it), made with the app when
    // asked for; keys are claimed from a pretend system.
    withSystem: Boolean = false,
    // Those ties made for a window host of the system's own (the opt-in
    // Wayland build), as it makes them.
    nativeHost: Boolean = false,
    // More answers for the pretend server, given after the usual ones (so
    // they can replace them) and before the app starts.
    serve: (FakeServer) -> Unit = {},
    // The updater, made with the window's settings, when a test wants one.
    updates: ((SettingsStore) -> DesktopUpdates)? = null,
    // Signed in the usual way, so the server is kept in Settings' list and
    // its checks are asked of it, rather than handed to the app as it is.
    saved: Boolean = false,
    // The settings the window runs on, when a test brings its own (a
    // session that saves nothing, say); else a file in `folder`.
    store: SettingsStore? = null,
    // No server: the window shows the sign-in page.
    signedOut: Boolean = false,
    // How certificate files are read: from the disk, unless a test holds
    // its reads.
    readCertificate: (Path) -> ByteArray = ::readCapped,
    // How SoulCold Connect reaches the server, for a test that pretends to be it.
    private val connectTransport: ((Connection) -> ConnectTransport)? = null,
) : AutoCloseable {
    val server = FakeServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val player = player
    val keyboard = FocusVisibility(keyboard = true)
    val arrows = ArrowKeys()
    lateinit var app: AppState
    var system: SystemIntegration? = null
        private set
    // What the washes drawn here tell (see WashFrames).
    internal val wash = WashFrames()
    val scene: ImageComposeScene

    init {
        val songs = listOf(
            songJson("s1", "Airbag", artist = "Radiohead", album = "OK Computer", albumId = "a1", duration = 284),
            songJson("s2", "Paranoid Android", artist = "Radiohead", album = "OK Computer", albumId = "a1", duration = 387),
            songJson("s3", "Karma Police", artist = "Radiohead", album = "OK Computer", albumId = "a1", duration = 261),
            songJson("s4", "Roads", artist = "Portishead", album = "Dummy", albumId = "a3", duration = 305),
            songJson("s5", "Teardrop", artist = "Massive Attack", album = "Mezzanine", albumId = "a5", duration = 330),
        ).map { if (cover != null) it.dropLast(1) + ""","coverArt":"$coverId"}""" else it }.joinToString(",")
        if (cover != null) server.file("getCoverArt", cover)
        server.answer("getAlbumList2", """"albumList2":{"album":[{"id":"a1","name":"OK Computer","artist":"Radiohead","year":1997,"songCount":3},{"id":"a3","name":"Dummy","artist":"Portishead","year":1994,"songCount":1}]}""")
        server.answer("getArtists", """"artists":{"index":[{"name":"R","artist":[{"id":"r1","name":"Radiohead","albumCount":1}]}]}""")
        server.answer("getPlaylists", """"playlists":{"playlist":[{"id":"p1","name":"Late night","songCount":2}]}""")
        server.answer("search3", """"searchResult3":{"song":[$songs]}""")
        server.answer("getStarred2", """"starred2":{}""")
        if (saved) {
            server.answer("ping")
            server.answer("getOpenSubsonicExtensions", """"openSubsonicExtensions":[${extensions.joinToString(",") { """{"name":"${it.substringBefore(':')}","versions":[${it.substringAfter(':')}]}""" }}]""")
        }
        serve(server)
        val settings = store ?: SettingsStore(File(folder, "settings.json"), 0)
        settings.update { look(it.copy(lyrics = it.lyrics.copy(online = false))) }
        val http = OkHttpClient()
        val updater = updates?.invoke(settings)
        val accounts = Accounts(settings, SessionOnlySecrets(), http, readCertificateBytes = readCertificate)
        val restored = when {
            signedOut -> null
            saved -> (runBlocking { accounts.signIn(server.address, "winters", "pw") } as SignInOutcome.Done).connection
            else -> server.connection(extensions)
        }
        SwingUtilities.invokeAndWait {
            app = AppState(
                settings,
                accounts,
                http,
                scope,
                os,
                player,
                OnlineLyrics(http, server.address.toHttpUrl()),
                restored = restored,
                listeningRoot = File(folder, "listening"),
                updates = updater,
                connectTransport = { connection -> connectTransport?.invoke(connection) ?: ConnectApi(connection.client) },
            )
            if (withSystem) {
                system = SystemIntegration(app, AppPlaces(File(folder, "config").apply { mkdirs() }, File(folder, "cache").apply { mkdirs() }), os, null, hotkeys = FakeHotkeys(), nativeHost = nativeHost)
            }
        }
        if (!signedOut) waitFor { app.library?.index != null }
        scene = ImageComposeScene(width, height, Density(1f)) {
            val palette by app.palette.collectAsState()
            ProvideSoulColdTheme(palette) {
                ProvideWindowLook(reduceMotion = reduceMotion, focus = keyboard, arrows = arrows) {
                    CompositionLocalProvider(
                        LocalSoulColdStrings provides SoulColdStrings.current,
                        LocalTyping provides TypingState(),
                        LocalDensity provides Density(1f, textScale),
                        LocalSystem provides system,
                        LocalWashProbe provides wash,
                    ) { wrap { Shell(app, null) {} } }
                }
            }
        }
        render(4)
    }

    fun waitFor(what: () -> Boolean) {
        val until = System.currentTimeMillis() + 10_000
        while (!what() && System.currentTimeMillis() < until) Thread.sleep(20)
        check(what()) { "waited too long" }
    }

    // Draws a few frames on the window's thread, letting effects run.
    fun render(frames: Int = 3) {
        repeat(frames) {
            SwingUtilities.invokeAndWait { scene.render() }
            Thread.sleep(15)
        }
    }

    fun onUi(block: () -> Unit) = SwingUtilities.invokeAndWait(block)

    // Draws for a while in real time, so covers load and fades finish, and
    // gives the last frame, which is drawn `ms` or more in: a slow PC draws
    // fewer frames, never an earlier last one.
    fun settle(ms: Long = 1_500): org.jetbrains.skia.Image {
        val begin = System.nanoTime()
        while (true) {
            val now = System.nanoTime()
            val image = frameAt(now)
            if (now - begin >= ms * 1_000_000) return image
            image.close()
            Thread.sleep(30)
        }
    }

    // Draws in real time for at least `ms`, then on until nothing has been
    // left to redraw (no fade still running) for `quiet` ms in a row, or
    // until `most` has passed, and gives the last frame.
    fun settleStill(ms: Long, quiet: Long, most: Long = 6_000): org.jetbrains.skia.Image {
        val begin = System.nanoTime()
        var stillSince: Long? = null
        var image: org.jetbrains.skia.Image? = null
        while (true) {
            image?.close()
            val now = System.nanoTime()
            image = frameAt(now)
            var busy = true
            SwingUtilities.invokeAndWait { busy = scene.hasInvalidations() }
            stillSince = if (busy) null else stillSince ?: now
            val elapsed = (now - begin) / 1_000_000
            val still = stillSince?.let { (now - it) / 1_000_000 >= quiet } ?: false
            if ((elapsed >= ms && still) || elapsed >= most) return image
            Thread.sleep(30)
        }
    }

    // Draws in real time for at least `ms`, then on until a frame drawn once
    // every wash on screen was last drawn at its full strength, and gives
    // that frame: for a moving wash, which always has more to draw. One
    // that never gets there within `most` fails, with the alpha it reached.
    fun settleWash(ms: Long, most: Long = 15_000): org.jetbrains.skia.Image {
        val begin = System.nanoTime()
        while (true) {
            val image = frameAt(System.nanoTime())
            val elapsed = (System.nanoTime() - begin) / 1_000_000
            if (elapsed >= ms && wash.full) return image
            image.close()
            check(elapsed < most) { "the wash never showed in full: last drawn at alpha ${wash.alpha}" }
            Thread.sleep(30)
        }
    }

    // Draws in real time for at least `ms`, then on until a frame that is
    // done: nothing left to redraw (no fade, reveal or scroll still
    // running), none of SoulCold's wash covers being made, and every wash on
    // screen last drawn at its full strength. Gives that frame; one never
    // done within `most` fails, saying what it still waited on.
    fun settleDone(ms: Long, most: Long = 20_000): org.jetbrains.skia.Image {
        val begin = System.nanoTime()
        while (true) {
            val image = frameAt(System.nanoTime())
            var busy = true
            SwingUtilities.invokeAndWait { busy = scene.hasInvalidations() }
            val making = AmbienceProbe.preparing.get()
            val elapsed = (System.nanoTime() - begin) / 1_000_000
            if (elapsed >= ms && !busy && making == 0 && wash.full) return image
            image.close()
            check(elapsed < most) { "the frame was never done: redraws waiting $busy, covers being made $making, washes ${wash.count} in full ${wash.full} (last alpha ${wash.alpha})" }
            Thread.sleep(30)
        }
    }

    // One frame drawn at a given moment of the scene's clock.
    fun frameAt(nanos: Long): org.jetbrains.skia.Image {
        lateinit var image: org.jetbrains.skia.Image
        SwingUtilities.invokeAndWait { image = scene.render(nanos) }
        return image
    }

    fun press(key: Key, shift: Boolean = false) {
        SwingUtilities.invokeAndWait {
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown, isShiftPressed = shift))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp, isShiftPressed = shift))
        }
        render(2)
    }

    // Every node, depth first, in the unmerged tree. What is made but put
    // away unplaced (the sidebar and the page under Settings) is left out
    // with all under it, as it is not on screen.
    fun nodes(merged: Boolean = false): List<SemanticsNode> {
        val all = mutableListOf<SemanticsNode>()
        fun walk(node: SemanticsNode) {
            if (!node.layoutInfo.isPlaced) return
            all += node
            node.children.forEach(::walk)
        }
        scene.semanticsOwners.forEach { walk(if (merged) it.rootSemanticsNode else it.unmergedRootSemanticsNode) }
        return all
    }

    // Tabs until the keyboard is on the control with this name, if it can.
    fun tabTo(name: String, presses: Int = 120): Boolean {
        repeat(presses) {
            if (focused()?.name() == name) return true
            press(Key.Tab)
        }
        return focused()?.name() == name
    }

    // Saves a frame for looking at, with SOULCOLD_SHOTS=1.
    fun shot(name: String, ms: Long = 1_200) {
        val image = settle(ms)
        if (System.getenv("SOULCOLD_SHOTS") != "1") return
        File("build/shots").mkdirs()
        File("build/shots/$name.png").writeBytes(image.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes)
    }

    // The deepest node holding the keyboard.
    fun focused(): SemanticsNode? = nodes(merged = true).lastOrNull { it.config.getOrNull(SemanticsProperties.Focused) == true }

    override fun close() {
        runCatching { SwingUtilities.invokeAndWait { scene.close() } }
        system?.let { runCatching { it.shortcuts.close() } }
        scope.cancel()
        server.close()
    }
}

// What a screen reader calls a node: its description, or its words.
fun SemanticsNode.name(): String =
    config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf(String::isNotBlank)
        ?: config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.takeIf(String::isNotBlank)
        ?: config.getOrNull(SemanticsProperties.EditableText)?.text?.takeIf(String::isNotBlank)
        ?: ""

val SemanticsNode.clickable: Boolean get() = config.getOrNull(SemanticsActions.OnClick) != null
