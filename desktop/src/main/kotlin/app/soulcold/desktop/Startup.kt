package app.soulcold.desktop

import app.soulcold.desktop.audio.AudioEngine
import app.soulcold.desktop.audio.NativeAudioEngine
import app.soulcold.desktop.secrets.SecretStore
import app.soulcold.desktop.secrets.secretsForRun
import app.soulcold.desktop.server.Accounts
import app.soulcold.desktop.server.Connection
import app.soulcold.desktop.server.ServerSecurity
import app.soulcold.desktop.server.certificateAccountFor
import app.soulcold.desktop.server.desktopUserAgent
import app.soulcold.desktop.server.userAgentOf
import app.soulcold.desktop.settings.AppPlaces
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.settings.separateProfile
import app.soulcold.desktop.settings.systemReducesMotion
import app.soulcold.desktop.settings.systemTextScale
import app.soulcold.desktop.update.DesktopUpdates
import app.soulcold.i18n.AppLanguage
import app.soulcold.i18n.SoulColdStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

// What the app is made from once its window is up (see Startup).
class StartupParts(
    val http: OkHttpClient,
    val accounts: Accounts,
    // The saved server, read from the password store.
    val restored: Connection?,
    val updates: DesktopUpdates,
    // The system's "Animation effects" and text size.
    val systemCalm: Boolean,
    val systemText: Float,
    // The audio engine, or why it could not start.
    val engine: Result<AudioEngine>,
)

// The slow part of starting, on threads of its own beside the window
// rather than before it: the HTTP client (its certificates take a while),
// the saved sign-in from the password store (which can wait on the
// listener, a locked keyring asking to be unlocked), the updater, the
// system's motion and text settings, and the audio engine's library. The
// window shows the page colour meanwhile, and the app is made once these
// are in (Main.kt).
class Startup(
    settings: SettingsStore,
    places: AppPlaces,
    os: DesktopOs,
    // Opens the password store; the tests give a pretend one. It comes
    // before openEngine, so a call that gives the engine as a trailing
    // lambda still opens the engine.
    openSecrets: () -> SecretStore = { SecretStore.forSystem(os) },
    // Opens the engine; the tests give a pretend one.
    openEngine: () -> AudioEngine = { NativeAudioEngine.open() },
) {
    init {
        SoulColdStrings.setLanguage(AppLanguage.fromCode(settings.current.appearance.language))
    }

    private val engine = CompletableFuture.supplyAsync({ runCatching(openEngine) }, thread("soulcold-start-engine"))

    private val rest = CompletableFuture.supplyAsync({
        CompletableFuture.runAsync({ app.soulcold.desktop.server.systemTrust }, thread("soulcold-trust"))
        val secretsFuture = CompletableFuture.supplyAsync({ secretsForRun(settings, openSecrets()) }, thread("soulcold-secrets"))
        val updatesFuture = CompletableFuture.supplyAsync({ DesktopUpdates.forThisApp(settings, places.cache, os) }, thread("soulcold-updates"))
        val motionFuture = CompletableFuture.supplyAsync({ systemReducesMotion(os) to systemTextScale(os) }, thread("soulcold-display"))
        val security = ServerSecurity(settings)
        val userAgent = desktopUserAgent(os = os)
        val base = {
            OkHttpClient.Builder().addInterceptor(userAgentOf(userAgent))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
        }
        val http = security.install(base()).build()
        val deviceFuture = CompletableFuture.runAsync({ security.deviceHeaders() }, thread("soulcold-device"))
        val accounts = Accounts(
            settings,
            secretsFuture.getUnwrapped(),
            http,
            security,
            base,
            certificateAccount = certificateAccountFor(if (separateProfile()) places.config else null, os),
        )
        val restored = accounts.restore()
        deviceFuture.getUnwrapped()
        val (calm, text) = motionFuture.getUnwrapped()
        Rest(http, accounts, restored, updatesFuture.getUnwrapped(), calm, text)
    }, thread("soulcold-start"))

    private class Rest(val http: OkHttpClient, val accounts: Accounts, val restored: Connection?, val updates: DesktopUpdates, val calm: Boolean, val text: Float)

    // Everything, when it is ready.
    suspend fun parts(): StartupParts = withContext(Dispatchers.IO) { now() }

    // The same, waiting here.
    fun now(): StartupParts {
        val made = rest.getUnwrapped()
        return StartupParts(made.http, made.accounts, made.restored, made.updates, made.calm, made.text, engine.getUnwrapped())
    }

    private fun <T> CompletableFuture<T>.getUnwrapped(): T = try {
        get()
    } catch (e: ExecutionException) {
        throw e.cause ?: e
    }

    private companion object {
        fun thread(name: String) = Executor { work -> Thread(work, name).apply { isDaemon = true }.start() }
    }
}
