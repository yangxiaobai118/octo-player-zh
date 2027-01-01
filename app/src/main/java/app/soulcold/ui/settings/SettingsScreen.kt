package app.soulcold.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import app.soulcold.BuildConfig
import app.soulcold.catalog.CatalogDao
import app.soulcold.connection.ConnectionChooser
import app.soulcold.connection.Place
import app.soulcold.data.KeptServers
import app.soulcold.data.SessionRepository
import app.soulcold.data.SessionState
import app.soulcold.data.outsideMusic
import app.soulcold.design.GlassInput
import app.soulcold.design.LocalLookKit
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.device.DEVICE
import app.soulcold.device.DeviceLibrary
import app.soulcold.listening.ListenBrainzPrefs
import app.soulcold.listening.ListenBrainzSync
import app.soulcold.lyrics.LyricsTiming
import app.soulcold.offline.OfflinePrefs
import app.soulcold.offline.OfflineSettings
import app.soulcold.player.LiveBackgroundSupported
import app.soulcold.player.PlayerPrefs
import app.soulcold.player.PlayerSettings
import app.soulcold.player.StreamPrefs
import app.soulcold.server.CopyRunState
import app.soulcold.server.LastSync
import app.soulcold.server.ServerSync
import app.soulcold.sound.SoundEngine
import app.soulcold.sound.SoundSettings
import app.soulcold.theme.LocalActiveTheme
import app.soulcold.theme.LocalThemeStore
import app.soulcold.ui.common.ScreenTitle
import app.soulcold.ui.common.screenPadding
import app.soulcold.diagnostics.crashSwitchShown
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.ui.nav.SettingsPageRoute
import app.soulcold.ui.nav.SignInRoute
import app.soulcold.ui.nav.SoundRoute
import app.soulcold.ui.settings.rows.ActionRow
import app.soulcold.ui.settings.rows.CategoryRow
import app.soulcold.ui.settings.rows.IconRowInset
import app.soulcold.ui.settings.rows.IconTile
import app.soulcold.ui.settings.rows.NoteRow
import app.soulcold.ui.settings.rows.RowChevron
import app.soulcold.ui.settings.rows.SettingsGroup
import app.soulcold.ui.sound.SoundScreen
import app.soulcold.ui.sound.soundSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

// How often the front page's "Synced 5 min ago" is worked out again.
private const val CLOCK_MS = 30_000L

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val library: DeviceLibrary,
    dao: CatalogDao,
    player: PlayerSettings,
    soundEngine: SoundEngine,
    offline: OfflineSettings,
    lyrics: LyricsTiming,
    listenBrainz: ListenBrainzSync,
    sessions: SessionRepository,
    sync: ServerSync,
    chooser: ConnectionChooser,
) : ViewModel() {
    private fun <T> Flow<T>.held(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    // What the category lines say.
    val sound: StateFlow<SoundSettings> = soundEngine.current
    val playerPrefs: StateFlow<PlayerPrefs> = player.prefs.held(PlayerPrefs())
    val streamPrefs: StateFlow<StreamPrefs> = player.streamPrefs.held(StreamPrefs())
    val offlinePrefs: StateFlow<OfflinePrefs> = offline.prefs.held(OfflinePrefs())
    val keepScreenOn: StateFlow<Boolean> = lyrics.keepScreenOn.held(true)
    val listenBrainz: StateFlow<ListenBrainzPrefs> = listenBrainz.prefs.held(ListenBrainzPrefs())
    val songCount: StateFlow<Int> = dao.trackCount(DEVICE).held(0)

    // The server, for the account card.
    val session: StateFlow<SessionState> = sessions.state
    val servers: StateFlow<KeptServers> = sessions.servers
    val syncing: StateFlow<Boolean> = sync.syncing
    val problem: StateFlow<String?> = sync.problem
    val last: StateFlow<LastSync?> = sync.last.held(null)
    val place: StateFlow<Place> = chooser.place
    val copyRun: StateFlow<CopyRunState?> = sync.copyRun
}

// Where a setting's page is: Sound has a page of its own.
private fun routeFor(page: SettingsPage, highlight: String? = null): NavKey =
    if (page == SettingsPage.Sound) SoundRoute else SettingsPageRoute(page, highlight)

/** Settings' title line, with Devices at its end. */
@Composable
fun SettingsTitle() {
    ScreenTitle(LocalSoulColdStrings.current["settings.title"], trailing = { app.soulcold.ui.connect.DevicesButton() })
}

// Settings' front page: the account, a search across every setting, and
// the categories, each with a line on how it is set now.
@Composable
fun SettingsScreen(onOpen: (NavKey) -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    var query by rememberSaveable { mutableStateOf("") }
    val kept by vm.servers.collectAsStateWithLifecycle()
    val padding = screenPadding()

    val strings = LocalSoulColdStrings.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SettingsTitle()
        AccountCard(onOpen, vm)
        SearchField(query, onChange = { query = it })
        if (query.isNotBlank()) {
            Results(searchSettings(query, SettingsIndex.searchable(crashSwitchShown(kept), material = LocalLookKit.current != null)), onOpen)
        } else {
            Categories(onOpen, vm)
        }
    }
}

// The server signed in to and how it is doing, and the music on the phone.
@Composable
private fun AccountCard(onOpen: (NavKey) -> Unit, vm: SettingsViewModel) {
    val state by vm.session.collectAsStateWithLifecycle()
    val kept by vm.servers.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val problem by vm.problem.collectAsStateWithLifecycle()
    val last by vm.last.collectAsStateWithLifecycle()
    val place by vm.place.collectAsStateWithLifecycle()
    val copyRun by vm.copyRun.collectAsStateWithLifecycle()
    val access by vm.library.access.collectAsStateWithLifecycle()
    val songs by vm.songCount.collectAsStateWithLifecycle()
    val phoneProblem by vm.library.problem.collectAsStateWithLifecycle()
    val now by rememberClock()

    SettingsGroup(separatorInset = IconRowInset) {
        when (val current = state) {
            SessionState.Loading -> Unit
            SessionState.SignedOut -> if (kept.servers.isEmpty()) {
                AccountRow(
                    icon = SoulColdIcons.Cloud,
                    title = SoulColdStrings.t("server.connect_music"),
                    lines = listOf(SoulColdStrings.t("server.add_music_subtitle") to SoulColdColors.TextMuted),
                    onClick = { onOpen(SignInRoute) },
                )
            } else {
                // Servers are kept, none in use: the list is where to go.
                AccountRow(
                    icon = SoulColdIcons.Cloud,
                    title = SoulColdStrings.t("server.your_servers"),
                    lines = listOf(SoulColdStrings.t("server.signed_out_help") to SoulColdColors.TextMuted),
                    onClick = { onOpen(routeFor(SettingsPage.Server)) },
                )
            }
            is SessionState.SignedIn -> {
                val session = current.session
                val copy = last?.takeIf { it.sourceId == session.sourceId }
                // A copy under way says how far it is over an older problem.
                val run = copyRun?.takeIf { it.account == session.id }
                val shownProblem = problem.takeIf { run == null }
                val status = shownProblem ?: serverStatus(
                    syncing = syncing,
                    place = place.takeIf { session.connection.home != null },
                    syncedAt = copy?.at,
                    now = now,
                    run = run,
                )
                AccountRow(
                    icon = SoulColdIcons.Cloud,
                    title = session.name,
                    lines = listOf(
                        session.client.username.ifEmpty { SoulColdStrings.t("server.signed_in_key") } to SoulColdColors.TextSecondary,
                        status to if (shownProblem != null) SoulColdColors.Error else SoulColdColors.TextMuted,
                    ),
                    onClick = { onOpen(routeFor(SettingsPage.Server)) },
                )
            }
        }
        // A scan that could not be saved says why, as a copy does.
        AccountRow(
            icon = SoulColdIcons.Phone,
            title = phoneLine(access, songs),
            lines = listOfNotNull(phoneProblem?.let { it to SoulColdColors.Error }),
            onClick = { onOpen(routeFor(SettingsPage.Library)) },
        )
    }
}

// The current time, moving on every half minute, for "Synced 5 min ago".
@Composable
private fun rememberClock() = produceState(System.currentTimeMillis()) {
    while (true) {
        delay(CLOCK_MS)
        value = System.currentTimeMillis()
    }
}

@Composable
private fun AccountRow(@DrawableRes icon: Int, title: String, lines: List<Pair<String, Color>>, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = SoulColdType.body, color = SoulColdColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            lines.forEach { (text, color) ->
                Text(text, style = SoulColdType.caption, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        RowChevron()
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    GlassInput(
        value = query,
        onValueChange = onChange,
        placeholder = SoulColdStrings.t("search.settings_placeholder"),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        // The results show as you type, so Search only puts the keyboard away.
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        modifier = Modifier.padding(horizontal = 16.dp),
        trailing = {
            if (query.isEmpty()) {
                Icon(painterResource(SoulColdIcons.Search), contentDescription = null, tint = SoulColdColors.TextMuted, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    painterResource(SoulColdIcons.Close),
                    contentDescription = SoulColdStrings.t("search.clear"),
                    tint = SoulColdColors.TextMuted,
                    modifier = Modifier.size(20.dp).clickable(role = Role.Button) { onChange("") },
                )
            }
        },
    )
}

// What a search found: each setting, with the page it is on.
@Composable
private fun Results(found: List<SettingEntry>, onOpen: (NavKey) -> Unit) {
    SettingsGroup {
        if (found.isEmpty()) NoteRow(SoulColdStrings.t("search.no_settings_match"))
        found.forEach { entry ->
            ActionRow(null, title = entry.title, helper = entry.place, onClick = { onOpen(routeFor(entry.page, entry.id)) })
        }
    }
}

@Composable
private fun Categories(onOpen: (NavKey) -> Unit, vm: SettingsViewModel) {
    val player by vm.playerPrefs.collectAsStateWithLifecycle()
    val sound by vm.sound.collectAsStateWithLifecycle()
    val stream by vm.streamPrefs.collectAsStateWithLifecycle()
    val offline by vm.offlinePrefs.collectAsStateWithLifecycle()
    val keepScreenOn by vm.keepScreenOn.collectAsStateWithLifecycle()
    val listenBrainz by vm.listenBrainz.collectAsStateWithLifecycle()
    val access by vm.library.access.collectAsStateWithLifecycle()
    val songs by vm.songCount.collectAsStateWithLifecycle()
    val folders by vm.library.folders.collectAsStateWithLifecycle()
    val state by vm.session.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val last by vm.last.collectAsStateWithLifecycle()
    val copyRun by vm.copyRun.collectAsStateWithLifecycle()
    val now by rememberClock()
    val open = remember(onOpen) { { page: SettingsPage -> onOpen(routeFor(page)) } }

    val serverLine = when (val current = state) {
        SessionState.Loading -> ""
        SessionState.SignedOut -> SoulColdStrings.t("server.not_connected")
        is SessionState.SignedIn -> serverStatus(
            syncing,
            null,
            last?.takeIf { it.sourceId == current.session.sourceId }?.at,
            now,
            run = copyRun?.takeIf { it.account == current.session.id },
        )
    }

    SettingsGroup(title = SoulColdStrings.t("settings.page.listening"), separatorInset = IconRowInset) {
        CategoryRow(SoulColdIcons.Playback, SettingsPage.Playback.title, playbackSummary(player)) { open(SettingsPage.Playback) }
        CategoryRow(SoulColdIcons.Sound, SettingsPage.Sound.title, soundSummary(sound)) { open(SettingsPage.Sound) }
        CategoryRow(SoulColdIcons.Radio, SettingsPage.Radio.title, radioSummary(player, state.outsideMusic)) { open(SettingsPage.Radio) }
        CategoryRow(
            SoulColdIcons.Appearance,
            SettingsPage.Appearance.title,
            appearanceSummary(
                LocalActiveTheme.current,
                player.ambient,
                player.liveBackground && LiveBackgroundSupported,
                material = LocalLookKit.current != null,
                materialColor = LocalThemeStore.current?.materialColor?.collectAsState()?.value,
            ),
        ) { open(SettingsPage.Appearance) }
    }
    SettingsGroup(title = SoulColdStrings.t("library.your_music"), separatorInset = IconRowInset) {
        CategoryRow(SoulColdIcons.Library, SettingsPage.Library.title, librarySummary(access, songs, folders)) { open(SettingsPage.Library) }
        val updateWaits = rememberServerUpdateDot()
        CategoryRow(SoulColdIcons.Cloud, SettingsPage.Server.title, serverLine, mark = if (updateWaits) SERVER_UPDATE_MARK else null) { open(SettingsPage.Server) }
        CategoryRow(SoulColdIcons.Download, SettingsPage.Streaming.title, streamingSummary(stream, offline)) { open(SettingsPage.Streaming) }
        CategoryRow(
            SoulColdIcons.AudioQuality,
            SettingsPage.AudioQuality.title,
            SoulColdStrings.t("settings.audio_quality_summary"),
        ) { open(SettingsPage.AudioQuality) }
    }
    SettingsGroup(title = SoulColdStrings.t("settings.lyrics_and_history"), separatorInset = IconRowInset) {
        CategoryRow(SoulColdIcons.Lyrics, SettingsPage.Lyrics.title, lyricsSummary(player.lyricsOnline, keepScreenOn)) { open(SettingsPage.Lyrics) }
        CategoryRow(SoulColdIcons.Scrobbling, SettingsPage.Scrobbling.title, scrobblingSummary(listenBrainz)) { open(SettingsPage.Scrobbling) }
    }
    SettingsGroup(title = SoulColdStrings.t("settings.this_app"), separatorInset = IconRowInset) {
        CategoryRow(SoulColdIcons.Backup, SettingsPage.Backup.title, SoulColdStrings.t("backup.summary")) { open(SettingsPage.Backup) }
        // A ready update shows here, quietly, in place of the version.
        val updates = hiltViewModel<UpdatesViewModel>()
        val update by updates.state.collectAsStateWithLifecycle()
        CategoryRow(SoulColdIcons.Info, SettingsPage.About.title, aboutSummary(BuildConfig.VERSION_NAME, update.ready?.version?.toString())) { open(SettingsPage.About) }
    }
}

// A category's page, by the page it names.
@Composable
fun SettingsPageScreen(page: SettingsPage, highlight: String?, onOpen: (NavKey) -> Unit, onBack: () -> Unit) {
    when (page) {
        SettingsPage.Playback -> PlaybackPage(onBack, highlight)
        // Sound opens its own page; this stands in should a stored route name it.
        SettingsPage.Sound -> SoundScreen(onBack)
        SettingsPage.Radio -> RadioPage(onOpen, onBack, highlight)
        SettingsPage.Appearance -> AppearancePage(onOpen, onBack, highlight)
        SettingsPage.Library -> LibraryPage(onBack, highlight)
        SettingsPage.Server -> ServerPage(onOpen, onBack, highlight)
        SettingsPage.Streaming -> StreamingPage(onOpen, onBack, highlight)
        SettingsPage.AudioQuality -> AudioQualityPage(onBack, highlight)
        SettingsPage.Lyrics -> LyricsPage(onBack, highlight)
        SettingsPage.Scrobbling -> ScrobblingPage(onBack, highlight)
        SettingsPage.Backup -> BackupPage(onBack, highlight)
        SettingsPage.About -> AboutPage(onOpen, onBack, highlight)
    }
}
