package app.soulcold

import app.soulcold.subsonic.parseFamilyLink
import app.soulcold.family.ClipReads
import app.soulcold.family.FamilyOpen
import app.soulcold.family.FamilyNotifier
import app.soulcold.family.FamilyHub
import app.soulcold.i18n.LanguageStore
import app.soulcold.theme.AppLook
import app.soulcold.theme.LAUNCH_PAGE
import app.soulcold.theme.ThemeApplier
import app.soulcold.theme.ThemeRoot
import app.soulcold.theme.ThemeStore
import app.soulcold.theme.activeTheme
import app.soulcold.theme.barStyleFor
import app.soulcold.theme.base
import app.soulcold.theme.materialPageColor
import app.soulcold.ui.imports.ImportInbox
import app.soulcold.ui.imports.fromHistory
import app.soulcold.ui.imports.sharedImport
import android.app.SearchManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.OneShotPreDrawListener
import androidx.lifecycle.lifecycleScope
import app.soulcold.catalog.UpgradeGuard
import app.soulcold.catalog.UpgradeState
import app.soulcold.diagnostics.DiagnosticsLog
import app.soulcold.diagnostics.PHASE_ACTIVE
import app.soulcold.diagnostics.PHASE_FIRST_FRAME
import app.soulcold.listening.PlayTotals
import app.soulcold.ui.common.UpgradeSpaceScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.soulcold.ui.common.Feedback
import app.soulcold.update.AppUpdates
import app.soulcold.device.DeviceLibrary
import app.soulcold.playback.PlaybackConnection
import app.soulcold.server.QueueSync
import app.soulcold.system.SystemEntries
import app.soulcold.system.publishShortcuts
import app.soulcold.ui.common.ProvideAdoptedFinds
import app.soulcold.ui.common.ProvideLearnedLengths
import app.soulcold.ui.common.ProvideOfflineMarks
import app.soulcold.ui.nav.MainShell
import app.soulcold.widget.EXTRA_OPEN_PLAYER
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var library: DeviceLibrary
    @Inject lateinit var playback: PlaybackConnection
    @Inject lateinit var queueSync: QueueSync
    @Inject lateinit var feedback: Feedback
    // Launcher shortcuts and "Open with SoulCold".
    @Inject lateinit var systemEntries: SystemEntries
    @Inject lateinit var updates: AppUpdates
    // Family links and family notices.
    @Inject lateinit var family: FamilyHub
    // The server's extensions, read again on coming back (Outside music).
    @Inject lateinit var sessions: app.soulcold.data.SessionRepository
    // Lists shared to SoulCold, for Import.
    @Inject lateinit var imports: ImportInbox
    // The theme showing, kept where the first frame can read it.
    @Inject lateinit var themes: ThemeStore
    // The app language, kept synchronously so the first frame renders in the chosen language.
    @Inject lateinit var languages: LanguageStore
    // Whether the library can open, and the space an upgrade still needs.
    @Inject lateinit var upgradeGuard: UpgradeGuard
    // Play counts that could not be brought up to date try again on return.
    @Inject lateinit var totals: PlayTotals
    // Songs found online whose version changed on the server, read on return.
    @Inject lateinit var versionFeed: app.soulcold.playback.StreamVersionFeed
    @Inject lateinit var connect: app.soulcold.connect.AndroidConnect

    // Counts up each time a home screen widget asks for the full player.
    private var openPlayer by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SoulColdApp
        val firstScreen = !app.screenCreated
        app.screenCreated = true
        val settings = themes.settings.value
        val look = themes.look.value
        // The window behind the first frame is the page of the theme or
        // wallpaper look showing, so nothing flashes before the first frame.
        val deviceDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val theme = activeTheme(settings, deviceDark)
        val material = look == AppLook.Material && AppLook.materialOffered
        val page = if (material) {
            materialPageColor(this, themes.materialColor.value, themes.seen.art, deviceDark)
        } else {
            theme.base.page
        }
        val light = if (material) !deviceDark else theme.light
        window.setBackgroundDrawable(ColorDrawable(page))
        // The bars match that page from the first frame too; the root keeps
        // them in step from then on.
        val (status, navigation) = barStyleFor(light, light)
        enableEdgeToEdge(status, navigation)
        ThemeApplier.applySplash(this, settings, look)
        lifecycleScope.launch {
            combine(themes.settings, themes.look, ::Pair).collect { (nextSettings, nextLook) ->
                ThemeApplier.applySplash(this@MainActivity, nextSettings, nextLook)
            }
        }
        // Android 12 shows its own launch screen; when the theme's page is not
        // SoulCold's it fades out over the page instead of cutting to it.
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.S until Build.VERSION_CODES.TIRAMISU && page != LAUNCH_PAGE) {
            splashScreen.setOnExitAnimationListener { view ->
                view.animate().alpha(0f).setDuration(250).withEndAction { view.remove() }.start()
            }
        }
        // The app opens on the library; servers are an optional add-on.
        setContent {
            ThemeRoot(themes, launchFade = firstScreen || savedInstanceState == null, languages = languages) {
                when (val state = upgradeGuard.state.collectAsState().value) {
                    is UpgradeState.NeedsSpace -> {
                        var checking by remember { mutableStateOf(false) }
                        UpgradeSpaceScreen(state.bytes, checking) {
                            checking = true
                            lifecycleScope.launch {
                                val clear = withContext(Dispatchers.IO) { upgradeGuard.retry() }
                                checking = false
                                if (clear) {
                                    (application as SoulColdApp).startAll()
                                    recreate()
                                }
                            }
                        }
                    }
                    UpgradeState.Clear -> {
                        ProvideOfflineMarks { ProvideAdoptedFinds { ProvideLearnedLengths { MainShell(library, playback, feedback, openPlayer) } } }
                    }
                    UpgradeState.Checking -> Unit
                }
            }
        }
        // The launch's first frame, for the memory log.
        OneShotPreDrawListener.add(window.decorView) { DiagnosticsLog.mark(PHASE_FIRST_FRAME) }
        publishShortcuts(this)
        // Opened by a voice request or a widget; not again when the screen turns.
        if (savedInstanceState == null) {
            playIfAsked(intent)
            openPlayerIfAsked(intent)
            familyIfAsked(intent)
            importIfShared(intent)
            systemEntries.handle(this, intent) { openPlayer++ }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        playIfAsked(intent)
        openPlayerIfAsked(intent)
        familyIfAsked(intent)
        importIfShared(intent)
        systemEntries.handle(this, intent) { openPlayer++ }
    }

    // A list shared to SoulCold opens Import, which sends it.
    private fun importIfShared(intent: Intent) {
        if (intent.fromHistory()) return
        intent.sharedImport()?.let(imports::offer)
    }

    // Coming to the front: a family link on the clipboard is offered once.
    // Android lets only the app in front read the clipboard, and says so on
    // every read, so only a new text clip is read (ClipReads).
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        val clipboard = getSystemService(android.content.ClipboardManager::class.java) ?: return
        val about = runCatching { clipboard.primaryClipDescription }.getOrNull() ?: return
        if (!clipReads.due(about.timestamp, about.hasMimeType("text/*"))) return
        val clip = runCatching { clipboard.primaryClip?.getItemAt(0)?.text?.toString() }.getOrNull()
        family.offerClipboard(clip)
    }

    private val clipReads by lazy { ClipReads(getSharedPreferences("clipboard", MODE_PRIVATE)) }

    // A family link (an invite, or a sign-in from another device, from a QR
    // code the camera read or a link tapped) opens the sign-in form filled
    // in; a family notice opens Family.
    private fun familyIfAsked(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        when {
            intent.action == FamilyNotifier.OPEN_FAMILY -> family.open(FamilyOpen.Family)
            intent.action == Intent.ACTION_VIEW ->
                parseFamilyLink(intent.dataString.orEmpty())?.let { family.open(FamilyOpen.Join(it)) }
        }
    }

    // A widget's artwork or title opens the player. Coming back from recents
    // hands over the old intent again, which is not a new tap.
    private fun openPlayerIfAsked(intent: Intent) {
        if (!intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        openPlayer++
    }

    // "Play Drake on SoulCold": the assistant sends what was said.
    private fun playIfAsked(intent: Intent) {
        if (intent.action != MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) return
        playback.playFromSearch(intent.getStringExtra(SearchManager.QUERY).orEmpty(), intent.extras)
    }

    // While casting, the volume buttons turn the TV or speaker up and down.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isVolumeKey(keyCode) && remoteTakesVolume()) {
            connect.volumeKey(up = keyCode == KeyEvent.KEYCODE_VOLUME_UP)
            return true
        }
        if (isVolumeKey(keyCode) && playback.stepDeviceVolume(up = keyCode == KeyEvent.KEYCODE_VOLUME_UP)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isVolumeKey(keyCode) && (remoteTakesVolume() || playback.now.value.casting)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun isVolumeKey(keyCode: Int) = keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

    private fun remoteTakesVolume(): Boolean {
        val calm = getSystemService(android.media.AudioManager::class.java)?.mode == android.media.AudioManager.MODE_NORMAL
        return calm && connect.routesControls && connect.takesVolumeKeys()
    }

    override fun onStart() {
        super.onStart()
        playback.connect()
        connect.foreground(true)
        // A queue left on another device may be waiting on the server.
        queueSync.check()
        sessions.refreshExtensions()
        totals.foreground()
        versionFeed.foreground()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        languages.onConfigurationChanged(newConfig)
    }

    // The first time SoulCold is in front in this process, for the memory log.
    override fun onResume() {
        super.onResume()
        languages.syncFromPlatformLocale()
        DiagnosticsLog.mark(PHASE_ACTIVE)
    }

    // Letting go lets the service stop itself when nothing is playing.
    override fun onStop() {
        // Leaving SoulCold is when "When I leave SoulCold" puts a ready update in,
        // unless music is playing.
        if (!isChangingConfigurations) updates.leaving(playing = playback.now.value.isPlaying)
        playback.release()
        connect.foreground(false)
        super.onStop()
    }
}
