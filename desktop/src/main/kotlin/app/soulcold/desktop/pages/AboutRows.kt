package app.soulcold.desktop.pages

import app.soulcold.diagnostics.crash.CrashRules

import app.soulcold.desktop.system.SnowflakePainter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.FrameSize
import app.soulcold.design.DesktopType
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.MonoFontFamily
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.PopupPadding
import app.soulcold.design.SettingsSize
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.scrollFades
import app.soulcold.design.scrollbar
import app.soulcold.desktop.AppState
import app.soulcold.desktop.settings.AppSettings
import app.soulcold.desktop.system.DesktopServices
import app.soulcold.desktop.system.LocalSystem
import app.soulcold.desktop.system.copyBugDetails
import app.soulcold.desktop.system.logFolder
import app.soulcold.desktop.update.UpdaterAvailability
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.legal.LegalText
import app.soulcold.update.InstallWhen
import app.soulcold.update.UpdatePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Settings > About SoulCold: SoulCold and its version, a ready update with what is
// new in it, how SoulCold looks for new versions, and help for a bug report.
@Composable
internal fun AboutRows(app: AppState, settings: AppSettings) {
    val updates = app.updates
    val ready = updates?.ready
    val available = updates?.available
    AboutCard()
    if (updates != null) {
        val prefs = settings.updates
        fun change(edit: (UpdatePrefs) -> UpdatePrefs) = app.settings.update { it.copy(updates = edit(it.updates)) }
        SettingsCard("Updates", SoulColdIcons.Upgrade) {
            if (ready != null) {
                SettingRow("Update ready: ${ready.version}", updates.installHelp(ready), stable = "Update ready: ...", id = "update-ready") {
                    val system = LocalSystem.current
                    AccentPill(updates.installAction, { updates.install(quit = { system?.quit?.invoke() }) })
                }
                if (ready.notes.isNotBlank()) ReleaseNotes(ready.notes)
            } else if (available != null) {
                val pct = updates.downloadProgress?.let { "Downloading... ${(it * 100f).toInt()}%" }
                val caption = updates.downloadFailed ?: pct ?: "Downloading update in the background..."
                SettingRow("Update available: ${available.version}", caption, stable = "Update ready: ...", id = "update-ready") {
                    if (updates.downloadFailed != null) {
                        RowAction("Try again", { app.scope.launch { updates.check() } }, enabled = !updates.checking)
                    }
                }
                if (available.notes.isNotBlank()) ReleaseNotes(available.notes)
            }
            val availability = updates.availability
            if (availability is UpdaterAvailability.Off || !updates.enabled) {
                SettingRow("New versions", (availability as? UpdaterAvailability.Off)?.why)
                return@SettingsCard
            }
            SwitchRow(
                "Check for updates on startup",
                "Checks a couple seconds after SoulCold opens and pops up when a new version is out.",
                prefs.checkOnStartup,
            ) { on -> change { it.copy(checkOnStartup = on) } }
            SwitchRow(
                "Check for updates automatically",
                "Looks every few hours and downloads in the background.",
                prefs.checkAutomatically,
            ) { on -> change { it.copy(checkAutomatically = on) } }
            if (updates.selfInstalls) {
                ChoiceRow(
                    "Install updates",
                    installHelp(prefs.install),
                    InstallWhen.entries,
                    prefs.install,
                    ::installName,
                ) { choice -> change { it.copy(install = choice) } }
            }
            SwitchRow(
                "Try early versions",
                "Before they're finished. They can have rough edges.",
                prefs.earlyVersions,
            ) { on -> change { it.copy(earlyVersions = on) } }
            ActionRow(
                "New versions",
                updates.lastLine ?: "Signed releases from GitHub.",
                if (updates.checking) "Checking" else "Check now",
                { app.scope.launch { updates.check() } },
                enabled = !updates.checking,
            )
        }
    }
    SettingsCard("Problems", SoulColdIcons.Error) {
        val soulcold = app.accounts.servers.any {
            !CrashRules.kept(app.accounts.crashFacts(it.id), switchOn = true)
        }
        if (soulcold) {
            SwitchRow(
                "Send crash reports to your SoulCold server",
                "When SoulCold crashes or hits an error here, a short report goes to your server: the error, where it happened and the app's version. Never anything to GitHub.",
                settings.crash.send,
            ) { on ->
                app.settings.update { it.copy(crash = it.crash.copy(send = on)) }
                if (on) app.crash?.noteArrived()
            }
        }
        val count by produceState<Int?>(null, app.crash) {
            value = withContext(Dispatchers.IO) { app.crash?.store?.list()?.size ?: 0 }
        }
        SettingRow("Crash reports", count?.let(::crashCaption) ?: " ") {
            RowAction("Open", { openCrashList(app) })
        }
    }
    SettingsCard("Help", SoulColdIcons.Wrench) {
        SettingRow("Details for a bug report", "Version, graphics and memory, to paste into an issue.") {
            RowAction("Copy", { app.scope.launch { copyBugDetails(app, null, logFolder(app.os)) } })
        }
    }
    SettingsCard(SoulColdStrings.t("about.licenses"), SoulColdIcons.Info, id = "licenses") {
        SettingRow(SoulColdStrings.t("about.soulcold_license"), SoulColdStrings.t("about.soulcold_license_summary"), stable = "SoulCold license") {
            RowAction(SoulColdStrings.t("about.read"), { openSoulColdLicense(app) })
        }
    }
}

private const val SOULCOLD_LICENSE_RESOURCE = "SOULCOLD-LICENSE.txt"
private const val SOULCOLD_TRADEMARK_RESOURCE = "SOULCOLD-TRADEMARK.txt"

private object SoulColdLicenseResource

private fun readLegalResource(name: String): String? = runCatching {
    SoulColdLicenseResource::class.java.classLoader
        ?.getResourceAsStream(name)
        ?.bufferedReader(Charsets.UTF_8)
        ?.use { it.readText() }
        ?.let(LegalText::lines)
}.getOrNull()?.takeIf(String::isNotBlank)

private val SoulColdLicenseText: String? by lazy { readLegalResource(SOULCOLD_LICENSE_RESOURCE) }

private val SoulColdTrademarkText: String? by lazy { readLegalResource(SOULCOLD_TRADEMARK_RESOURCE)?.let(LegalText::trademark) }

/** SoulCold's license as bundled, or a line naming its terms when the bundled copy cannot be read. */
internal fun readSoulColdLicenseText(): String =
    SoulColdLicenseText ?: SoulColdStrings.t("about.license_fallback", "url" to LegalText.POLYFORM_URL)

/** The trademark notice shown under the license, its links read as their words. */
internal fun readSoulColdTrademarkText(): String = SoulColdTrademarkText ?: SoulColdStrings.t("about.trademark_fallback")

/** What Copy in the license sheet puts on the clipboard: the license, then the trademark notice under its heading. */
internal fun soulcoldLegalCopyText(): String =
    LegalText.copyText(readSoulColdLicenseText(), SoulColdStrings.t("about.trademarks"), readSoulColdTrademarkText())

/** The license's face: monospace at ordinary text sizes, the body face once text is set more than 30% larger. */
internal fun legalFace(fontScale: Float): TextStyle =
    if (LegalText.monospaced(fontScale)) DesktopType.meta.copy(fontFamily = MonoFontFamily) else DesktopType.meta

internal fun openSoulColdLicense(app: AppState) {
    val close = FocusRequester()
    val text = LegalText.readable(readSoulColdLicenseText())
    val trademark = LegalText.readable(readSoulColdTrademarkText())
    app.popups.showCentred(
        width = SettingsSize.Column,
        maxHeight = SettingsSize.SheetMax,
        scrim = true,
        scrollsItself = true,
        first = close,
        holdTop = true,
    ) { dismiss ->
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        var viewportHeight by remember { mutableIntStateOf(0) }
        Column(
            Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val step = (viewportHeight * 0.85f).toInt().coerceAtLeast(1)
                    val target = when (event.key) {
                        Key.PageDown -> (scroll.value + step).coerceAtMost(scroll.maxValue)
                        Key.PageUp -> (scroll.value - step).coerceAtLeast(0)
                        Key.MoveHome -> 0
                        Key.MoveEnd -> scroll.maxValue
                        else -> return@onPreviewKeyEvent false
                    }
                    scope.launch { scroll.scrollTo(target) }
                    true
                },
        ) {
            PopupPadding {
                SheetQuestion(SoulColdStrings.t("about.soulcold_license"), SoulColdStrings.t("about.soulcold_license_summary"))
                val face = legalFace(LocalDensity.current.fontScale)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = Space.S)
                        .clip(Corner.PanelShape)
                        .background(SoulColdColors.SurfaceRaised)
                        .border(FrameSize.Hairline, SoulColdColors.Edge, Corner.PanelShape)
                        .onSizeChanged { viewportHeight = it.height },
                ) {
                    SelectionContainer {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .scrollbar(scroll, resting = true, top = Space.S, bottom = Space.S)
                                .scrollFades(scroll, Space.Page, eased = true)
                                .verticalScroll(scroll)
                                .padding(horizontal = Space.Xl, vertical = Space.L),
                        ) {
                            Txt(text, face, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
                            Txt(
                                SoulColdStrings.t("about.trademarks"),
                                DesktopType.emphasis,
                                SoulColdColors.TextPrimary,
                                Modifier.padding(top = Space.Xl, bottom = Space.S).semantics { heading() },
                            )
                            Txt(trademark, face, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = Space.Xs, bottom = Space.Xs),
                    horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlazeCapsule(null, SoulColdStrings.t("action.copy"), { copySoulColdLicense(app) }, height = ControlHeight.L)
                    GlazeCapsule(null, SoulColdStrings.t("action.close"), dismiss, Modifier.focusRequester(close), height = ControlHeight.L)
                }
            }
        }
    }
}

private fun copySoulColdLicense(app: AppState) {
    val ok = runCatching { DesktopServices.clipboard.put(soulcoldLegalCopyText()) }.isSuccess
    app.notice = if (ok) SoulColdStrings.t("about.license_copied") else SoulColdStrings.t("about.license_copy_failed")
}

// SoulCold's snowflake, and its name with the version beside it.
@Composable
private fun AboutCard() {
    val snowflake = remember { snowflakePicture() }
    Card {
        Row(
            Modifier.padding(horizontal = RowInset, vertical = Space.Xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Xl),
        ) {
            Image(snowflake, contentDescription = null, modifier = Modifier.size(FrameSize.OpeningMark / 2))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                Txt("SoulCold", DesktopType.section, modifier = Modifier.alignByBaseline())
                val version = appVersion()
                Txt(if (version.first().isDigit()) "Version $version" else version, DesktopType.meta, SoulColdColors.TextMuted, Modifier.alignByBaseline())
            }
        }
    }
}

// A release's notes under its row, their first lines: a "- " item drawn
// as a bullet, its words hanging clear of it when they run on.
@Composable
private fun ReleaseNotes(notes: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
        notes.trim().lines().filter { it.isNotBlank() }.take(NOTES_LINES).forEach { line ->
            val item = noteItem(line)
            if (item == null) {
                Txt(line.trim(), DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 3)
            } else {
                Row {
                    Txt("•", DesktopType.meta, SoulColdColors.TextSecondary, Modifier.width(NoteIndent))
                    Txt(item, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.weight(1f), maxLines = 3)
                }
            }
        }
    }
}

// A note's words when it is a "- " (or "* ") item, else null.
internal fun noteItem(line: String): String? {
    val trimmed = line.trimStart()
    return if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) trimmed.drop(2).trim() else null
}

// How far a note item's words hang in from its bullet.
private val NoteIndent = Space.L

// The snowflake the window opens on, drawn from the vector at its size.
private fun snowflakePicture(): Painter = SnowflakePainter()

// How many lines of a release's notes show under its row.
private const val NOTES_LINES = 12

internal fun installName(choice: InstallWhen): String = when (choice) {
    InstallWhen.Ask -> "Ask me"
    InstallWhen.OnQuit -> "When I quit"
}

private fun installHelp(choice: InstallWhen): String = when (choice) {
    InstallWhen.Ask -> "A ready update waits here until you choose Restart to update."
    InstallWhen.OnQuit -> "A ready update goes in when you quit SoulCold, and it's new the next time you open it."
}
