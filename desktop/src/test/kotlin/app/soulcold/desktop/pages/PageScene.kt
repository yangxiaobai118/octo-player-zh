// A real page of the app in a test window, with the window's dialog layer over it, against a
// pretend SoulCold server: an AppState signed in to it with the server saved and in use, the window's
// pop-up host given to the page as the window's shell gives it, a scene to render, and the
// semantics to find and press things by test tag or words. The Bring your music and Family flow
// tests share it.
package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.soulcold.design.LocalPopups
import app.soulcold.design.PopupLayer
import app.soulcold.design.ProvideWindowLook
import app.soulcold.desktop.AppState
import app.soulcold.desktop.FakeServer
import app.soulcold.desktop.player.SilentPlayer
import app.soulcold.desktop.secrets.SessionOnlySecrets
import app.soulcold.desktop.server.Accounts
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.lyrics.OnlineLyrics
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import java.io.File
import javax.swing.SwingUtilities

@OptIn(ExperimentalComposeUiApi::class)
class PageScene(folder: File, val server: FakeServer, extensions: List<String>) : AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val opened = mutableListOf<String>()
    val settings = SettingsStore(File(folder, "settings.json"), 0)
    private val http = OkHttpClient()
    private val restored = server.connection(extensions).also { connection ->
        settings.update { it.copy(servers = listOf(connection.server), activeServer = connection.server.id) }
    }
    val app = AppState(
        settings,
        Accounts(settings, SessionOnlySecrets(), http),
        http,
        scope,
        DesktopOs.Windows,
        SilentPlayer(),
        OnlineLyrics(http, server.address.toHttpUrl()),
        restored = restored,
        browse = { opened += it },
    )
    private var scene: ImageComposeScene? = null
    private val begin = System.nanoTime()

    fun show(width: Int = 1200, height: Int = 900, page: @Composable (AppState) -> Unit) {
        SwingUtilities.invokeAndWait {
            scene = ImageComposeScene(width, height, Density(1f)) {
                ProvideWindowLook(reduceMotion = true) {
                    CompositionLocalProvider(LocalPopups provides app.popups) {
                        Box(Modifier.fillMaxSize()) {
                            page(app)
                            PopupLayer(app.popups, rememberHazeState())
                        }
                    }
                }
            }
        }
        settle()
    }

    fun settle(frames: Int = 4) = repeat(frames) {
        SwingUtilities.invokeAndWait { scene!!.render(System.nanoTime() - begin).close() }
        Thread.sleep(25)
    }

    fun waitFor(why: String, what: () -> Boolean) {
        val until = System.currentTimeMillis() + 8_000
        while (!what() && System.currentTimeMillis() < until) settle(1)
        assertTrue(why, what())
    }

    fun nodes(): List<SemanticsNode> {
        val all = mutableListOf<SemanticsNode>()
        fun walk(node: SemanticsNode) {
            all += node
            node.children.forEach(::walk)
        }
        SwingUtilities.invokeAndWait { scene!!.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode) } }
        return all
    }

    private fun SemanticsNode.words(): String =
        (config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString(" ")

    fun has(words: String) = nodes().any { it.words().contains(words) }

    fun tagged(tag: String): SemanticsNode? = nodes().firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == tag }

    fun press(node: SemanticsNode) {
        val clickable = generateSequence(node) { it.parent }.first { it.config.getOrNull(SemanticsActions.OnClick) != null }
        SwingUtilities.invokeAndWait { clickable.config[SemanticsActions.OnClick].action!!.invoke() }
        settle()
    }

    fun pressTag(tag: String) = press(tagged(tag) ?: error("nothing tagged $tag"))

    fun pressWords(words: String) {
        fun SemanticsNode.holds(): Boolean = words() == words || children.any { it.holds() }
        val node = nodes().lastOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null && it.holds() } ?: error("nothing says $words")
        press(node)
    }

    override fun close() {
        SwingUtilities.invokeAndWait { scene?.close() }
        scope.cancel()
    }
}
