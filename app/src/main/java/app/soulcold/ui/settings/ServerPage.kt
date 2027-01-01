package app.soulcold.ui.settings

import app.soulcold.family.FamilyHub
import app.soulcold.ui.nav.FamilyRoute
import app.soulcold.family.family
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import app.soulcold.connection.ConnectionChooser
import app.soulcold.connection.FolderChoice
import app.soulcold.connection.Place
import app.soulcold.data.KeptServers
import app.soulcold.data.PasswordChanges
import app.soulcold.data.ServerLook
import app.soulcold.data.Session
import app.soulcold.data.SessionRepository

import app.soulcold.data.SessionState
import app.soulcold.data.runsSoulCold
import app.soulcold.design.AccentButton
import app.soulcold.design.GlassInput
import app.soulcold.design.GlassPopup
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.playback.ServerSwitch
import app.soulcold.playback.SwitchOutcome
import app.soulcold.playlists.PlaylistSync
import app.soulcold.server.CopyRunState
import app.soulcold.server.LastSync
import app.soulcold.server.PasswordChange
import app.soulcold.server.PasswordDraft
import app.soulcold.server.ServerCheck
import app.soulcold.server.ServerSync
import app.soulcold.server.passwordChangeWords
import app.soulcold.server.passwordDraftProblem
import app.soulcold.server.scanWords
import app.soulcold.server.serverKind
import app.soulcold.server.outsideMusicOf
import app.soulcold.server.serverOffers
import app.soulcold.serverupdate.upToDateLine
import app.soulcold.subsonic.AuthMode
import app.soulcold.subsonic.MusicFolder
import app.soulcold.connection.SignInWords
import app.soulcold.ui.common.AnswerRow
import app.soulcold.ui.common.Choice
import app.soulcold.ui.common.ChoiceRequest
import app.soulcold.ui.common.rememberCopyNoticeAsk
import app.soulcold.ui.common.LocalChoiceSheet
import app.soulcold.ui.common.LocalHaze
import app.soulcold.ui.common.PopupQuestion
import app.soulcold.ui.common.rememberOpenedBeside
import app.soulcold.ui.common.rememberStillDrawn
import app.soulcold.ui.nav.EditConnectionRoute
import app.soulcold.ui.nav.SoulColdAdminRoute
import app.soulcold.ui.nav.ImportRoute
import app.soulcold.ui.nav.SignInRoute
import app.soulcold.ui.settings.rows.ActionRow
import app.soulcold.ui.settings.rows.ChoiceRow
import app.soulcold.ui.settings.rows.InfoRow
import app.soulcold.ui.settings.rows.NoteRow
import app.soulcold.ui.settings.rows.SettingsGroup
import app.soulcold.ui.settings.rows.SettingsPageFrame
import app.soulcold.ui.settings.rows.SwitchRow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ServerViewModel @Inject constructor(
    private val sessions: SessionRepository,
    private val family: FamilyHub,
    private val sync: ServerSync,
    private val playlists: PlaylistSync,
    private val switcher: ServerSwitch,
    private val passwords: PasswordChanges,
    chooser: ConnectionChooser,
) : ViewModel() {
    val session: StateFlow<SessionState> = sessions.state

    // Every kept server, the one being switched to, and how each answered.
    val servers: StateFlow<KeptServers> = sessions.servers
    val switching: StateFlow<String?> = switcher.switching
    private val _checks = MutableStateFlow<Map<String, ServerCheck>>(emptyMap())
    val checks: StateFlow<Map<String, ServerCheck>> = _checks

    // Asks every kept server how it is. Servers signed out of are not asked.
    fun refreshChecks() {
        sessions.servers.value.servers.forEach { server ->
            viewModelScope.launch {
                val check = sessions.check(server.id)
                _checks.update { it + (server.id to check) }
            }
        }
    }

    suspend fun switchTo(id: String): SwitchOutcome = switcher.switchTo(id)

    fun signOut(id: String) = switcher.signOut(id)

    fun remove(id: String, forgetHere: Boolean) = switcher.remove(id, forgetHere)
    val syncing: StateFlow<Boolean> = sync.syncing
    val problem: StateFlow<String?> = sync.problem
    val copyRun: StateFlow<CopyRunState?> = sync.copyRun
    val last: StateFlow<LastSync?> = sync.last.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val place: StateFlow<Place> = chooser.place

    // Whether playlists go to the server, shown while one that keeps them is connected.
    val playlistsAvailable: StateFlow<Boolean> = playlists.available.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val newPlaylistsOnServer: StateFlow<Boolean> = playlists.newOnServer.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setNewPlaylistsOnServer(on: Boolean) = playlists.setNewOnServer(on)

    fun syncNow() = sync.syncNow()

    // The server's library folders, or null when they could not be read.
    suspend fun folders(): List<MusicFolder>? = runCatching { sessions.musicFolders() }.getOrNull()

    // Limits the library to one folder (null for all) and copies it again.
    fun chooseFolder(folder: FolderChoice?) {
        viewModelScope.launch {
            sessions.chooseMusicFolder(folder)
            sync.syncAgain()
        }
    }

    fun disconnect() = sync.disconnect()

    // Whether a change of password is on its way, from this page or another.
    val changingPassword: StateFlow<Boolean> = passwords.changing

    // Changes the password on its own (PasswordChanges), so nothing on screen
    // cuts it in half; the form's answer, while it is drawn, comes through
    // `answered`. False when one was already on its way and nothing was sent.
    suspend fun changePassword(current: String, new: String, answered: (PasswordChange, String) -> Boolean): Boolean =
        passwords.change(current, new, family = family.model.me?.managed == true, words = { passwordChangeWords(it) }, answered = answered)

    // Opens "Sign in on another device" on the Family screen.
    fun signInElsewhere() = family.model.handOver.open()

    suspend fun look(): ServerLook? = sessions.look()
}

// What the server offers beyond the music, from the extensions it lists.
internal fun offersOf(extensions: Set<String>): String? = serverOffers(
    lyrics = extensions.any { it.startsWith("songLyrics:") || it.startsWith("octoLyrics:") },
    adds = extensions.any { it.startsWith("octoAcquisitions:") },
    mode = outsideMusicOf(extensions),
)

// The server, if one is connected: where it is, who is signed in, how fresh
// the copy of its library is, and what else it offers.
@Composable
fun ServerPage(onOpen: (NavKey) -> Unit, onBack: () -> Unit, highlight: String?, vm: ServerViewModel = hiltViewModel()) {
    val state by vm.session.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val problem by vm.problem.collectAsStateWithLifecycle()
    val last by vm.last.collectAsStateWithLifecycle()
    val place by vm.place.collectAsStateWithLifecycle()
    val copyRun by vm.copyRun.collectAsStateWithLifecycle()
    val noticeAsk = rememberCopyNoticeAsk()
    val playlistsAvailable by vm.playlistsAvailable.collectAsStateWithLifecycle()
    val newPlaylistsOnServer by vm.newPlaylistsOnServer.collectAsStateWithLifecycle()
    val prompt = LocalDisconnectPrompt.current
    val sheet = LocalChoiceSheet.current
    val scope = rememberCoroutineScope()
    var folderProblem by remember { mutableStateOf<String?>(null) }
    var changing by remember { mutableStateOf(false) }

    val kept by vm.servers.collectAsStateWithLifecycle()

    SettingsPageFrame(SettingsPage.Server.title, onBack, highlight) {
        // A newer SoulCold for the server in use, above everything else.
        (state as? SessionState.SignedIn)?.session?.takeIf { it.runsSoulCold }?.let { ServerUpdateSection() }
        // Once a server is kept, the list of them leads the page.
        if (state !is SessionState.Loading && kept.servers.isNotEmpty()) ServerList(vm, onOpen, onChangePassword = { changing = true })
        when (val current = state) {
            SessionState.Loading -> Unit
            SessionState.SignedOut -> if (kept.servers.isEmpty()) {
                SettingsGroup(
                    footer = "Your server's music joins your library here.",
                ) {
                    ActionRow(SettingsIndex.ConnectServer, onClick = { onOpen(SignInRoute) })
                }
            }
            is SessionState.SignedIn -> {
                val client = current.session.client
                val connection = current.session.connection
                val copy = last?.takeIf { it.sourceId == current.session.sourceId }

                SettingsGroup(title = "Connection", icon = SoulColdIcons.Globe) {
                    InfoRow(SettingsIndex.ServerAddress, client.primaryUrl.toString().removeSuffix("/"))
                    // Which address is in use, when there is a choice.
                    if (connection.home != null) {
                        InfoRow(SettingsIndex.ServerConnection, if (place == Place.Home) "Connected at home" else "Connected away")
                    }
                    InfoRow(SettingsIndex.ServerUser, client.username.ifEmpty { "API key" })
                    ChoiceRow(SettingsIndex.ServerMusicFolder, value = connection.folder?.name ?: "All", onClick = {
                        scope.launch {
                            val folders = vm.folders()
                            if (folders == null) {
                                folderProblem = "Couldn't read the server's music folders."
                                return@launch
                            }
                            folderProblem = null
                            val picked = folders.indexOfFirst { it.id == connection.folder?.id } + 1
                            sheet.show(
                                ChoiceRequest(
                                    SettingsIndex.ServerMusicFolder.title,
                                    listOf(Choice("All", "Every folder on the server")) + folders.map { Choice(it.name) },
                                    picked,
                                ) { index ->
                                    val folder = folders.getOrNull(index - 1)?.let { FolderChoice(it.id, it.name) }
                                    if (folder?.id != connection.folder?.id) vm.chooseFolder(folder)
                                },
                            )
                        }
                    })
                    folderProblem?.let { NoteRow(it, color = SoulColdColors.Error) }
                    ActionRow(SettingsIndex.EditConnection, onClick = { onOpen(EditConnectionRoute) })
                    if (client.authMode != AuthMode.ApiKey) ActionRow(SettingsIndex.ChangePassword, onClick = { changing = true })
                    if (current.session.runsSoulCold) ActionRow(SettingsIndex.SoulColdAdmin, onClick = { onOpen(SoulColdAdminRoute) })
                    if (current.session.runsSoulCold) ActionRow(SettingsIndex.Import, onClick = { onOpen(ImportRoute) })
                    // Only while the server has Family on.
                    if (current.session.family) ActionRow(SettingsIndex.Family, onClick = { onOpen(FamilyRoute) })
                    if (current.session.family) {
                        ActionRow(SettingsIndex.SignInElsewhere, onClick = {
                            vm.signInElsewhere()
                            onOpen(FamilyRoute)
                        })
                    }
                }

                ServerFacts(vm, current.session)

                SettingsGroup(title = "Sync", icon = SoulColdIcons.Sync) {
                    InfoRow(SettingsIndex.LastSynced, copy?.let { timeAgo(it.at, System.currentTimeMillis()) } ?: "Not yet")
                    if (copy != null) {
                        InfoRow(null, "%,d".format(copy.songs), title = "Songs")
                        InfoRow(null, "%,d".format(copy.albums), title = "Albums")
                    }
                    // A copy under way shows how far it is, over an older problem.
                    val run = copyRun?.takeIf { it.account == current.session.id }
                    if (run != null) {
                        CopyProgressRow(run)
                        if (run.whole) noticeAsk?.let { CopyNoticeAskRow(it) }
                    } else {
                        ActionRow(SettingsIndex.SyncNow, onClick = vm::syncNow, busy = syncing, chevron = false)
                        problem?.let { NoteRow(it, color = SoulColdColors.Error) }
                    }
                    ServerQueueRow()
                    if (playlistsAvailable) {
                        SwitchRow(
                            SettingsIndex.PlaylistsToServer,
                            checked = newPlaylistsOnServer,
                            onChange = vm::setNewPlaylistsOnServer,
                            helper = "New playlists are made on your server too.",
                        )
                    }
                }

                ServerExtras(onOpen)

                SettingsGroup {
                    ActionRow(SettingsIndex.Disconnect, onClick = prompt::show, destructive = true, chevron = false)
                }
            }
        }
    }
    // While a change of password is on its way the pop-up stays: a tap
    // outside it and Back do nothing until it answers.
    GlassPopup(
        visible = changing,
        anchor = null,
        onDismiss = { if (!vm.changingPassword.value) changing = false },
        backdrop = LocalHaze.current,
        title = SettingsIndex.ChangePassword.title,
        maxWidth = 400.dp,
        onBack = { vm.changingPassword.value },
    ) {
        if (changing) PasswordForm(vm) { changing = false }
    }
}

// What the server is and offers, how quickly it answers, and when it last
// looked through its folders.
@Composable
private fun ServerFacts(vm: ServerViewModel, session: Session, updates: ServerUpdateViewModel = hiltViewModel()) {
    var look by remember(session) { mutableStateOf<ServerLook?>(null) }
    LaunchedEffect(session) { look = vm.look() }
    val track by updates.track.collectAsStateWithLifecycle()
    // SoulCold that knows it runs the newest release says so.
    val kind = upToDateLine(track)?.takeIf { session.runsSoulCold } ?: serverKind(session.serverType, session.serverVersion)
    SettingsGroup(title = "Server", icon = SoulColdIcons.Info) {
        InfoRow(SettingsIndex.ServerKind, kind, helper = offersOf(session.extensions))
        look?.answerMs?.let { InfoRow(SettingsIndex.ServerAnswer, "$it ms") }
        scanWords(look?.scan, System.currentTimeMillis())?.let { InfoRow(SettingsIndex.ServerScan, "", helper = it) }
    }
}

// The current password, then the new one twice. Nothing is sent until the
// form is right; what the server says comes back in plain words. While a
// change is on its way, from here or another page, Done sends nothing. The
// change runs on its own: once changed this form closes and the app's notice
// says so; a refusal shows here, or in the notice once the form is gone.
@Composable
private fun PasswordForm(vm: ServerViewModel, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val drawn = rememberStillDrawn()
    var draft by remember { mutableStateOf(PasswordDraft()) }
    val busy by vm.changingPassword.collectAsStateWithLifecycle()
    var problem by remember { mutableStateOf<String?>(null) }
    fun change() {
        if (vm.changingPassword.value) return
        passwordDraftProblem(draft)?.let { problem = it; return }
        problem = null
        val sent = draft
        // Started at once, so a second Done in the same frame finds this one.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            vm.changePassword(sent.current, sent.new) { result, words ->
                if (!drawn()) return@changePassword false
                if (result == PasswordChange.Changed) close() else problem = words
                true
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(SettingsIndex.ChangePassword.title, style = SoulColdType.formGroup, color = SoulColdColors.TextPrimary, modifier = Modifier.semantics { heading() })
        Text("Your other apps will ask for the new password the next time they sign in.", style = SoulColdType.formNote, color = SoulColdColors.TextSecondary)
        PasswordInput(draft.current, "Current password") { draft = draft.copy(current = it); problem = null }
        PasswordInput(draft.new, "New password") { draft = draft.copy(new = it); problem = null }
        PasswordInput(draft.confirm, "New password again", last = true, onDone = ::change) { draft = draft.copy(confirm = it); problem = null }
        problem?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.Error) }
        AnswerRow(
            main = { AccentButton("Change password", onClick = ::change, enabled = draft.current.isNotEmpty() && draft.new.isNotEmpty() && draft.confirm.isNotEmpty(), loading = busy) },
            other = { GlazeButton("Cancel", onClick = close, enabled = !busy) },
            gap = 12.dp,
        )
    }
}

// A password field with its name over it, so a typed field keeps its name.
@Composable
private fun PasswordInput(value: String, name: String, last: Boolean = false, onDone: () -> Unit = {}, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, style = SoulColdType.formName, color = SoulColdColors.TextPrimary)
        GlassInput(
            value = value,
            onValueChange = onChange,
            placeholder = SignInWords.REQUIRED,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (last) ImeAction.Done else ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            visualTransformation = PasswordVisualTransformation(),
        )
    }
}

// Whether the question before disconnecting is showing. The shell draws
// it over everything, the bar included.
class DisconnectPrompt {
    var open by mutableStateOf(false)
        private set

    fun show() {
        open = true
    }

    fun close() {
        open = false
    }
}

val LocalDisconnectPrompt = staticCompositionLocalOf<DisconnectPrompt> { error("No disconnect prompt") }

// Asks before signing out of the server in use.
@Composable
fun DisconnectSheetHost(prompt: DisconnectPrompt, vm: ServerViewModel = hiltViewModel()) {
    val state by vm.session.collectAsStateWithLifecycle()
    val name = (state as? SessionState.SignedIn)?.session?.name ?: "the server"
    GlassPopup(
        visible = prompt.open,
        anchor = rememberOpenedBeside(prompt.open),
        onDismiss = prompt::close,
        backdrop = LocalHaze.current,
        title = "Sign out",
    ) {
        PopupQuestion(
            "Sign out of $name?",
            "Its music leaves your library on this phone until you sign in again. It stays in your list, " +
                "and nothing on the server changes.",
            "Sign out",
            onConfirm = {
                vm.disconnect()
                prompt.close()
            },
            onCancel = prompt::close,
        )
    }
}
