package app.soulcold.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.soulcold.BuildConfig
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.diagnostics.BugDetailsSheet
import app.soulcold.diagnostics.BugDetailsViewModel
import app.soulcold.diagnostics.BugDetailsWords
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import androidx.navigation3.runtime.NavKey
import app.soulcold.ui.common.Choice
import app.soulcold.ui.nav.CrashReportsRoute
import app.soulcold.ui.common.ChoiceRequest
import app.soulcold.ui.common.LocalChoiceSheet
import app.soulcold.ui.settings.rows.ActionRow
import app.soulcold.ui.settings.rows.ChoiceRow
import app.soulcold.ui.settings.rows.InfoRow
import app.soulcold.ui.settings.rows.NoteRow
import app.soulcold.ui.settings.rows.SettingsGroup
import app.soulcold.ui.settings.rows.SettingsPageFrame
import app.soulcold.ui.settings.rows.SwitchRow
import app.soulcold.update.AppUpdates
import app.soulcold.update.InstallWhen
import app.soulcold.update.UpdatePrefs
import app.soulcold.update.UpdateSettings
import app.soulcold.update.UpdateState
import app.soulcold.whatsnew.WhatsNewPanel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class UpdatesViewModel @Inject constructor(
    private val updates: AppUpdates,
    private val settings: UpdateSettings,
) : ViewModel() {
    val state: StateFlow<UpdateState> = updates.state
    val prefs: StateFlow<UpdatePrefs> = settings.prefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdatePrefs())

    fun setCheckAutomatically(on: Boolean) {
        viewModelScope.launch { settings.setCheckAutomatically(on) }
    }

    fun setInstall(choice: InstallWhen) {
        viewModelScope.launch { settings.setInstall(choice) }
    }

    fun setEarlyVersions(on: Boolean) {
        viewModelScope.launch { settings.setEarlyVersions(on) }
    }

    fun checkNow() = updates.checkNow()

    fun mayInstall() = updates.mayInstall()

    fun allowInstallsIntent() = updates.allowInstallsIntent()

    fun install() = updates.install(asked = true)
}

// The app's version, a ready update, how SoulCold looks for new versions, what
// is new, and who made it.
@Composable
fun AboutPage(onOpen: (NavKey) -> Unit, onBack: () -> Unit, highlight: String?) {
    var reading by rememberSaveable { mutableStateOf(false) }
    var readingLicense by rememberSaveable { mutableStateOf(false) }
    val vm = hiltViewModel<UpdatesViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sheet = LocalChoiceSheet.current
    val details = hiltViewModel<BugDetailsViewModel>()
    val crash = hiltViewModel<CrashEntryViewModel>()
    val crashState by crash.state.collectAsStateWithLifecycle()
    // Coming back from the system's settings, where installs may now be allowed.
    var mayInstall by rememberSaveable { mutableStateOf(vm.mayInstall()) }
    LifecycleResumeEffect(Unit) {
        mayInstall = vm.mayInstall()
        crash.refresh()
        onPauseOrDispose { }
    }

    val strings = LocalSoulColdStrings.current
    SettingsPageFrame(SettingsPage.About.title, onBack, highlight) {
        SettingsGroup {
            InfoRow(SettingsIndex.Version, BuildConfig.VERSION_NAME)
            state.ready?.let { ready ->
                if (mayInstall) {
                    ActionRow(
                        null,
                        onClick = vm::install,
                        title = strings["about.update_ready", "version" to ready.version],
                        helper = strings["about.install_keep_helper"],
                        trailing = strings["about.install_button"],
                    )
                } else {
                    // The first time, Android asks for SoulCold to be allowed to install.
                    ActionRow(
                        null,
                        onClick = { context.startActivity(vm.allowInstallsIntent()) },
                        title = strings["about.update_ready", "version" to ready.version],
                        helper = strings["about.install_allow_helper"],
                        trailing = strings["about.install_allow"],
                    )
                }
                if (ready.notes.isNotBlank()) NoteRow(ready.notes.trim(), color = SoulColdColors.TextSecondary)
            }
            ActionRow(SettingsIndex.WhatsNew, onClick = { reading = true })
        }
        SettingsGroup(title = strings["about.updates"], icon = SoulColdIcons.Sync) {
            val off = state.off
            if (off != null) {
                val localizedOff = when (off) {
                    "This is a test build, so it doesn't update itself." -> strings["about.test_build_no_update"]
                    "This build has no key to check updates with." -> strings["about.no_update_key"]
                    else -> off
                }
                NoteRow(localizedOff)
                return@SettingsGroup
            }
            SwitchRow(
                SettingsIndex.CheckUpdates,
                checked = prefs.checkAutomatically,
                onChange = vm::setCheckAutomatically,
                helper = strings["about.check_updates_helper"],
            )
            ChoiceRow(SettingsIndex.InstallUpdates, value = installName(prefs.install), answers = InstallWhen.entries.map(::installName), onClick = {
                val options = InstallWhen.entries
                sheet.show(
                    ChoiceRequest(
                        SettingsIndex.InstallUpdates.title,
                        options.map { Choice(installName(it), installHelp(it)) },
                        options.indexOf(prefs.install),
                    ) { vm.setInstall(options[it]) },
                )
            })
            SwitchRow(
                SettingsIndex.EarlyVersions,
                checked = prefs.earlyVersions,
                onChange = vm::setEarlyVersions,
                helper = strings["about.early_versions_helper"],
            )
            ActionRow(
                SettingsIndex.CheckNow,
                onClick = vm::checkNow,
                helper = state.line,
                busy = state.checking,
                chevron = false,
            )
        }
        // Details for a bug report: gathered when asked, read in the sheet,
        // shared from there.
        SettingsGroup(title = strings["about.help"], icon = SoulColdIcons.Info) {
            ActionRow(
                SettingsIndex.BugDetails,
                onClick = details::gather,
                helper = strings["about.bug_report_help"],
                trailing = strings["action.share"],
                busy = details.gathering,
                chevron = false,
            )
            val crashSubtitle = when (crashState.subtitle) {
                CrashReportsWords.NONE_YET -> strings["about.crash_reports_none"]
                "Kept on this phone" -> strings["about.crash_reports_kept_phone"]
                else -> crashState.subtitle
            }
            ActionRow(SettingsIndex.CrashReports, onClick = { onOpen(CrashReportsRoute) }, helper = crashSubtitle)
            if (crashState.switchShown) {
                SwitchRow(
                    SettingsIndex.SendCrashReports,
                    checked = crashState.switchOn,
                    onChange = crash::setSwitch,
                    helper = CrashReportsWords.switchHelper(crashState.label),
                )
            }
        }
        SettingsGroup(title = strings["about.licenses"], icon = SoulColdIcons.Info) {
            ActionRow(
                SettingsIndex.SoulColdLicense,
                onClick = { readingLicense = true },
                helper = strings["about.soulcold_license_summary"],
                trailing = strings["about.read"],
                chevron = false,
            )
        }
        Credit()
    }
    WhatsNewPanel(visible = reading, onDismiss = { reading = false })
    SoulColdLicenseSheet(visible = readingLicense, onDismiss = { readingLicense = false })
    BugDetailsSheet(
        details.shown,
        onShare = { details.shareIntent()?.let { context.startActivity(it) } },
        onDismiss = details::close,
    )
}

internal fun installName(choice: InstallWhen): String = when (choice) {
    InstallWhen.Ask -> SoulColdStrings.t("about.install_ask")
    InstallWhen.OnQuit -> SoulColdStrings.t("about.install_on_quit")
}

private fun installHelp(choice: InstallWhen): String = when (choice) {
    InstallWhen.Ask -> SoulColdStrings.t("about.install_ask_help")
    InstallWhen.OnQuit -> SoulColdStrings.t("about.install_on_quit_help")
}

// One quiet line.
@Composable
private fun Credit() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Made by Winters with love" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Made by Winters with",
            style = SoulColdType.caption.copy(fontStyle = FontStyle.Italic),
            color = SoulColdColors.TextMuted,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Icon(
            painterResource(SoulColdIcons.Liked),
            contentDescription = null,
            tint = SoulColdColors.TextMuted,
            modifier = Modifier.padding(start = 4.dp).size(12.dp),
        )
    }
}
