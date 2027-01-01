// Family on an SoulCold server with it on: a member's Getting started steps, the account's plan in
// plain words, its saved songs, requests and devices, its login for other apps and leaving the
// family; for a manager also the requests waiting and the members, each of whom can be removed.
// The server decides everything; this page shows it, and its sheets (invite, remove, leave) float
// over it.
package app.soulcold.desktop.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.Corner
import app.soulcold.design.CutTxt
import app.soulcold.design.DesktopType
import app.soulcold.design.FitOrElse
import app.soulcold.design.FocusRing
import app.soulcold.design.GlassField
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.GlazeSegments
import app.soulcold.design.Glyph
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.LocalPopups
import app.soulcold.design.MenuRow
import app.soulcold.design.MenuTitle
import app.soulcold.design.MeterLine
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.PopupHost
import app.soulcold.design.PopupPadding
import app.soulcold.design.ProgressRing
import app.soulcold.design.RowHeight
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.family.CopyButton
import app.soulcold.desktop.family.Value
import app.soulcold.desktop.family.copyText
import app.soulcold.desktop.family.showHandOver
import app.soulcold.desktop.family.showInvite
import app.soulcold.desktop.family.showLeave
import app.soulcold.desktop.family.showRemove
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.settings.SavedServer
import app.soulcold.desktop.ui.ChoiceButton
import app.soulcold.desktop.ui.LocalPageShown
import app.soulcold.desktop.ui.collectSlice
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.server.OutsideAdd
import app.soulcold.server.familySavedEmptyLine
import app.soulcold.server.refusalNote
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.FamilyMember
import app.soulcold.subsonic.FamilyPreset
import app.soulcold.subsonic.FamilyRequest
import app.soulcold.subsonic.FamilyRequestState
import app.soulcold.subsonic.RequestQuality
import app.soulcold.ui.family.ADD_SOMEONE
import app.soulcold.ui.family.ALLOW_AWAY
import app.soulcold.ui.family.ALLOW_AWAY_LINE
import app.soulcold.ui.family.CHANGE_PASSWORD
import app.soulcold.ui.family.DEVICES
import app.soulcold.ui.family.FAMILY
import app.soulcold.ui.family.FamilyModel
import app.soulcold.ui.family.FamilySection
import app.soulcold.ui.family.GETTING_STARTED
import app.soulcold.ui.family.GETTING_STARTED_DONE
import app.soulcold.ui.family.GETTING_STARTED_HIDE
import app.soulcold.ui.family.GettingStarted
import app.soulcold.ui.family.HANDOVER_TITLE
import app.soulcold.ui.family.HOME_ONLY_LOGIN
import app.soulcold.ui.family.LEAVE_THE_FAMILY
import app.soulcold.ui.family.MEMBERS
import app.soulcold.ui.family.MY_PLAN
import app.soulcold.ui.family.NO_MEMBERS_YET
import app.soulcold.ui.family.PASSWORD_LINE
import app.soulcold.ui.family.REMOVE_FROM_LIST
import app.soulcold.ui.family.REQUESTS
import app.soulcold.ui.family.REQUESTS_WAITING
import app.soulcold.ui.family.REQUEST_A_COPY
import app.soulcold.ui.family.RESET_PASSWORD
import app.soulcold.ui.family.SAVED
import app.soulcold.ui.family.SEE_ALL
import app.soulcold.ui.family.SIGN_OUT_EVERYWHERE
import app.soulcold.ui.family.SIGN_OUT_EVERYWHERE_LINE
import app.soulcold.ui.family.StartItem
import app.soulcold.ui.family.StartStep
import app.soulcold.ui.family.TRY_AGAIN
import app.soulcold.ui.family.USE_IN_ANY_APP
import app.soulcold.ui.family.WHAT_YOU_CAN_DO
import app.soulcold.ui.family.YOUR_LOGIN
import app.soulcold.ui.family.allowedPlanLines
import app.soulcold.ui.family.deviceLine
import app.soulcold.ui.family.devicesSummary
import app.soulcold.ui.family.familyPlanLines
import app.soulcold.ui.family.inboxSummary
import app.soulcold.ui.family.libraryRow
import app.soulcold.ui.family.loginSteps
import app.soulcold.ui.family.mayRemove
import app.soulcold.ui.family.memberLine
import app.soulcold.ui.family.memberRemovalLine
import app.soulcold.ui.family.memberStorageLine
import app.soulcold.ui.family.membersSummary
import app.soulcold.ui.family.planTitle
import app.soulcold.ui.family.presetLine
import app.soulcold.ui.family.presetName
import app.soulcold.ui.family.requestKindLine
import app.soulcold.ui.family.requestSheet
import app.soulcold.ui.family.requestStateLine
import app.soulcold.ui.family.requestTitle
import app.soulcold.ui.family.requestsSummary
import app.soulcold.ui.family.savedSummary
import app.soulcold.ui.family.spaceLine
import app.soulcold.ui.family.weeklyLine
import kotlinx.coroutines.launch

@Composable
fun FamilyPage(app: AppState, visit: Visit) {
    val model = app.family
    val shown = LocalPageShown.current
    DisposableEffect(app.connection, shown) {
        if (shown) model.watch()
        onDispose { if (shown) model.stop() }
    }
    val info = model.info
    if (info == null) {
        SectionedPage(
            app,
            visit,
            FAMILY,
            listOf(
                PageSection("plan", MY_PLAN, SoulColdIcons.Plan) {
                    Rows {
                        SettingRow(
                            if (model.problem == null) SoulColdStrings.t("family.desktop.reading") else SoulColdStrings.t("family.desktop.not_here"),
                            model.problem ?: SoulColdStrings.t("family.desktop.reading_line"),
                        )
                    }
                },
            ),
        )
        return
    }
    val me = info.me
    val popups = LocalPopups.current
    val inviting = model.invite?.username
    LaunchedEffect(inviting) { if (inviting != null) showInvite(popups, app, model) }
    val removing = model.removeSheet?.member?.username
    LaunchedEffect(removing) { if (removing != null) showRemove(popups, model) }
    val leaving = model.leaveSheet != null
    LaunchedEffect(leaving) { if (leaving) showLeave(popups, model) }
    val serverId = app.connection?.server?.id
    val hidden by app.settings.collectSlice(serverId) { settings -> settings.servers.any { it.id == serverId && it.startHidden } }
    val start = model.gettingStarted(hidden)
    LaunchedEffect(start != null) {
        if (start != null && !app.familyStartOpened) {
            app.familyStartOpened = true
            showSection(FAMILY, START)
        }
    }
    val members = info.manager?.members.orEmpty()
    val sections = model.sections(start).map { section ->
        when (section) {
            FamilySection.Start -> PageSection(START, GETTING_STARTED, SoulColdIcons.Check, detail = start?.current?.title) {
                start?.let { StartSection(app, model, it) }
            }
            FamilySection.Login -> PageSection("login", YOUR_LOGIN, SoulColdIcons.Key, detail = model.login?.username) { LoginSection(app, model) }
            FamilySection.Plan -> PageSection("plan", MY_PLAN, SoulColdIcons.Plan, detail = planTitle(me)) { PlanSection(app, model, me) }
            FamilySection.Saved -> PageSection("saved", SAVED, SoulColdIcons.Like, detail = savedSummary(model.saved)) { SavedSection(app, model) }
            FamilySection.Requests -> PageSection("requests", REQUESTS, SoulColdIcons.Downloading, detail = requestsSummary(model.requests)) { RequestsSection(app, model) }
            FamilySection.Devices -> PageSection("devices", DEVICES, SoulColdIcons.Device, detail = devicesSummary(model.devices.size)) { DevicesSection(app, model) }
            FamilySection.Members -> PageSection("members", MEMBERS, SoulColdIcons.Family, detail = membersSummary(members.size, info.manager?.liveStreams ?: 0)) {
                MembersSection(model, me, members)
            }
            FamilySection.Inbox -> PageSection("inbox", REQUESTS_WAITING, SoulColdIcons.Hourglass, detail = inboxSummary(model.inbox.size)) { InboxSection(model) }
            FamilySection.Leave -> PageSection(LEAVE, LEAVE_THE_FAMILY, SoulColdIcons.SignOut) { LeaveSection(model) }
        }
    }
    SectionedPage(app, visit, FAMILY, sections)
}

const val START = "start"
const val LEAVE = "leave"
private const val SOULCOLD_APP = "SoulCold"
private const val ONLINE_SOURCE = "ext"

private fun foundOnline(id: String): Boolean = id.substringBefore('-') == ONLINE_SOURCE

fun AppState.hideGettingStarted() {
    val id = connection?.server?.id ?: return
    settings.update { s -> s.copy(servers = s.servers.map { server: SavedServer -> if (server.id == id) server.copy(startHidden = true) else server }) }
}

private fun AppState.startAction(step: StartStep, popups: PopupHost) {
    when (step) {
        StartStep.Joined -> Unit
        StartStep.Music -> navigator.go(Page.Imports)
        StartStep.Devices -> showHandOver(popups, this, family)
    }
}

@Composable
private fun Said(model: FamilyModel) {
    val said = model.said ?: return
    Txt(said, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.padding(horizontal = RowInset), maxLines = Int.MAX_VALUE)
}

@Composable
private fun StartSection(app: AppState, model: FamilyModel, start: GettingStarted) {
    val popups = LocalPopups.current
    val current = start.current
    if (start.collapsed) {
        Card {
            Row(
                Modifier.fillMaxWidth().padding(start = RowInset, end = Space.M, top = Space.M, bottom = Space.M).testTag(START_COLLAPSED_TAG),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.L),
            ) {
                Glyph(SoulColdIcons.QrCode, size = IconSize.Inline, tint = SoulColdColors.TextSecondary)
                Txt(SoulColdStrings.t("family.ios.start.collapsed"), DesktopType.body, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = Int.MAX_VALUE)
                current.action?.let { RowAction(it, { app.startAction(current.step, popups) }, icon = SoulColdIcons.QrCode) }
                IconAction(SoulColdIcons.Close, GETTING_STARTED_HIDE, app::hideGettingStarted, size = 32.dp, iconSize = IconSize.Toolbar)
            }
        }
        Said(model)
        return
    }
    Card {
        Column(Modifier.fillMaxWidth().padding(vertical = Space.M)) {
            start.items.forEach { item -> StartRow(item, item == current) { app.startAction(item.step, popups) } }
            Box(Modifier.padding(start = RowInset, top = Space.Xs, bottom = Space.Xs)) {
                TextAction(GETTING_STARTED_HIDE, app::hideGettingStarted)
            }
        }
    }
    Said(model)
}

@Composable
private fun StartRow(item: StartItem, current: Boolean, act: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight.Regular)
            .padding(horizontal = RowInset, vertical = Space.M)
            .testTag("$START_ITEM_TAG-${item.step.name}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        val markMod = Modifier
            .size(StartMark)
            .then(
                when {
                    item.done -> Modifier.background(SoulColdColors.Accent, CircleShape)
                    current -> Modifier.border(2.dp, SoulColdColors.Accent, CircleShape)
                    else -> Modifier.border(1.5.dp, SoulColdColors.TextMuted.copy(alpha = 0.55f), CircleShape)
                },
            )
            .semantics { if (item.done) contentDescription = GETTING_STARTED_DONE }
        Box(markMod, contentAlignment = Alignment.Center) {
            if (item.done) Glyph(SoulColdIcons.Check, size = 13.dp, tint = SoulColdColors.OnAccent, exact = true)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Txt(
                item.title,
                if (current) DesktopType.emphasis else DesktopType.body,
                if (item.done) SoulColdColors.TextSecondary else SoulColdColors.TextPrimary,
                maxLines = Int.MAX_VALUE,
            )
            if (!item.done) item.detail?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE) }
        }
        if (current) item.action?.let { AccentButton(it, act, size = ButtonSize.Small, fill = SoulColdColors.Accent, wrap = true) }
    }
}

const val START_COLLAPSED_TAG = "family-start-collapsed"
const val START_ITEM_TAG = "family-start-item"
private val StartMark = 22.dp

@Composable
private fun PlanSection(app: AppState, model: FamilyModel, me: FamilyMe) {
    val can = me.abilities
    var all by remember { mutableStateOf(false) }
    Rows {
        Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Txt(spaceLine(me), DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            libraryRow(me).share?.let { MeterLine(it) }
        }
        if (app.outsideMusic.savesOutside && (can.weeklyRequestLimit > 0 || me.requestsThisWeek > 0)) {
            SettingRow(SoulColdStrings.t("family.desktop.requests_this_week"), weeklyLine(me.requestsThisWeek, can.weeklyRequestLimit))
        }
        if (can.importPlaylists) {
            ActionRow(SoulColdStrings.t("nav.bring_music"), SoulColdStrings.t("family.start.bring_desc"), SoulColdStrings.t("family.start.bring_button"), { app.navigator.go(Page.Imports) })
        }
    }
    Said(model)
    val full = familyPlanLines(can, app.outsideMusic)
    val allowed = allowedPlanLines(can, app.outsideMusic)
    Group(WHAT_YOU_CAN_DO, action = if (full.size > allowed.size) ({ RowAction(if (all) SoulColdStrings.t("action.show_less") else SEE_ALL, { all = !all }) }) else null) {
        Rows {
            (if (all) full else allowed).forEach { line ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = RowHeight.Regular).padding(horizontal = RowInset, vertical = Space.M),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.L),
                ) {
                    Glyph(if (line.on) SoulColdIcons.Check else SoulColdIcons.Close, size = IconSize.Inline, tint = if (line.on) SoulColdColors.TextSecondary else SoulColdColors.TextMuted)
                    Txt(line.text, DesktopType.body, if (line.on) SoulColdColors.TextPrimary else SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
                }
            }
        }
    }
}

@Composable
private fun SavedSection(app: AppState, model: FamilyModel) {
    Said(model)
    val saved = model.saved
    if (saved.isEmpty) {
        Rows { SettingRow(SoulColdStrings.t("family.saved.none"), familySavedEmptyLine(app.outsideMusic)) }
        return
    }
    val offersRequest = app.outside.offersRequest
    val popups = LocalPopups.current
    if (saved.songs.isNotEmpty()) {
        Group(SoulColdStrings.t("family.desktop.songs")) {
            Rows {
                saved.songs.forEach { song ->
                    ItemRow(song.title, listOfNotNull(song.artist, song.album).filter(String::isNotBlank).joinToString(SEPARATOR)) {
                        if (offersRequest) RowAction(REQUEST_A_COPY, { askForCopy(popups, app, song.id, song.title) }, enabled = !model.working)
                        RowAction(SoulColdStrings.t("action.remove"), { model.unsave(song.id, album = false) }, enabled = !model.working)
                    }
                }
            }
        }
    }
    if (saved.albums.isNotEmpty()) {
        Group(SoulColdStrings.t("family.desktop.albums")) {
            Rows {
                saved.albums.forEach { album ->
                    ItemRow(album.name, album.artist.orEmpty()) {
                        if (offersRequest) RowAction(REQUEST_A_COPY, { askForCopy(popups, app, album.id, album.name) }, enabled = !model.working)
                        RowAction(SoulColdStrings.t("action.remove"), { model.unsave(album.id, album = true) }, enabled = !model.working)
                    }
                }
            }
        }
    }
}

private val SEPARATOR: String get() = SoulColdStrings.t("imports.count.separator")

@Composable
private fun RequestsSection(app: AppState, model: FamilyModel) {
    Said(model)
    if (model.requests.isEmpty()) {
        val mode = app.outsideMusic
        val why = if (mode.savesOutside) SoulColdStrings.t("family.desktop.requests_none_line", "action" to REQUEST_A_COPY) else refusalNote(mode, OutsideAdd.None)
        Rows { SettingRow(SoulColdStrings.t("family.desktop.requests_none"), why) }
        return
    }
    Rows {
        model.requests.forEach { request ->
            ItemRow(request.title.ifBlank { request.target }, listOf(request.artist, requestKindLine(request)).filter(String::isNotBlank).joinToString(SEPARATOR), state = request, cover = request.coverArt ?: request.target) {
                if (request.state == FamilyRequestState.Pending) RowAction(SoulColdStrings.t("action.cancel"), { model.cancel(request.id) }, enabled = !model.working)
            }
        }
    }
}

@Composable
private fun DevicesSection(app: AppState, model: FamilyModel) {
    Said(model)
    val popups = LocalPopups.current
    Rows {
        if (model.devices.isEmpty()) SettingRow(SoulColdStrings.t("family.desktop.devices_none"), SoulColdStrings.t("family.desktop.devices_none_line"))
        model.devices.forEach { device ->
            ItemRow(device.name.ifBlank { SoulColdStrings.t("family.desktop.a_device") }, deviceLine(device)) {
                if (device.current) {
                    Txt(SoulColdStrings.t("family.desktop.this_device"), DesktopType.meta, SoulColdColors.TextMuted)
                } else {
                    RowAction(REMOVE_FROM_LIST, { model.forget(device) }, enabled = !model.working)
                }
            }
        }
    }
    Group {
        Rows {
            SettingRow(HANDOVER_TITLE, SoulColdStrings.t("family.desktop.handover_line")) {
                RowAction(SoulColdStrings.t("family.desktop.show_qr"), { showHandOver(popups, app, model) }, icon = SoulColdIcons.QrCode)
            }
            SettingRow(SIGN_OUT_EVERYWHERE, SIGN_OUT_EVERYWHERE_LINE) {
                RowAction(CHANGE_PASSWORD, { changePassword(app) }, enabled = !app.changingPassword)
            }
        }
    }
}

@Composable
private fun LoginSection(app: AppState, model: FamilyModel) {
    val login = model.login ?: return
    val popups = LocalPopups.current
    val anywhere = login.servers.anywhere?.takeIf { login.anywhereAvailable && login.awayAllowed }
    val home = login.servers.home
    val main = anywhere ?: home ?: app.connection?.client?.primaryUrl?.toString()?.removeSuffix("/").orEmpty()
    Rows {
        SettingRow(SoulColdStrings.t("family.desktop.server"), if (anywhere == null && home != null) HOME_ONLY_LOGIN else null) {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Value(main)
                    CopyButton(main, SoulColdStrings.t("family.desktop.copy_server"), ::copyText)
                }
                if (anywhere != null && home != null && home != anywhere) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
                        Txt(SoulColdStrings.t("family.desktop.at_home"), DesktopType.meta, SoulColdColors.TextMuted)
                        Value(home)
                        CopyButton(home, SoulColdStrings.t("family.desktop.copy_home"), ::copyText)
                    }
                }
            }
        }
        SettingRow(SoulColdStrings.t("family.desktop.username"), null) {
            Value(login.username)
            CopyButton(login.username, SoulColdStrings.t("family.desktop.copy_username"), ::copyText)
        }
        SettingRow(SoulColdStrings.t("family.desktop.password"), PASSWORD_LINE) {
            RowAction(CHANGE_PASSWORD, { changePassword(app) }, enabled = !app.changingPassword)
        }
        SettingRow(HANDOVER_TITLE, SoulColdStrings.t("family.desktop.handover_login_line")) {
            RowAction(SoulColdStrings.t("family.desktop.show_qr"), { showHandOver(popups, app, model) }, icon = SoulColdIcons.QrCode)
        }
    }
    Group(USE_IN_ANY_APP) {
        var open by remember { mutableStateOf<String?>(SOULCOLD_APP) }
        Rows {
            loginSteps(main, login.username).forEach { app ->
                val expanded = open == app.app
                SettingRow(app.app, if (expanded) null else app.steps.first(), Modifier.clickable { open = if (expanded) null else app.app }) {
                    Glyph(if (expanded) SoulColdIcons.Expand else SoulColdIcons.Collapse, size = IconSize.Table, tint = SoulColdColors.TextMuted)
                }
                if (expanded) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.M), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        app.steps.forEachIndexed { i, step ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Txt("${i + 1}.", DesktopType.meta, SoulColdColors.TextMuted, Modifier.width(18.dp))
                                Txt(step, DesktopType.meta, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = Int.MAX_VALUE)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveSection(model: FamilyModel) {
    Said(model)
    Rows {
        ActionRow(
            LEAVE_THE_FAMILY,
            SoulColdStrings.t("family.leave.desc"),
            SoulColdStrings.t("family.desktop.leave_button"),
            { model.openLeave(deviceDownloads = false) },
            danger = true,
        )
    }
}

private fun askToReset(popups: PopupHost, model: FamilyModel, member: FamilyMember) {
    val name = member.displayName.ifBlank { member.username }
    popups.showCentred { close ->
        MenuTitle(SoulColdStrings.t("family.desktop.reset_title", "name" to name))
        PopupPadding {
            Txt(SoulColdStrings.t("family.desktop.reset_line"), DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, SoulColdStrings.t("action.cancel"), close)
                GlazeCapsule(null, RESET_PASSWORD, {
                    close()
                    model.resetPassword(member)
                }, lit = true)
            }
        }
    }
}

@Composable
private fun MembersSection(model: FamilyModel, me: FamilyMe, members: List<FamilyMember>) {
    var adding by remember { mutableStateOf(false) }
    val popups = LocalPopups.current
    Rows {
        SettingRow(ADD_SOMEONE, SoulColdStrings.t("family.desktop.add_line")) {
            GlazeCapsule(if (adding) SoulColdIcons.Close else SoulColdIcons.Add, if (adding) SoulColdStrings.t("action.close") else ADD_SOMEONE, { adding = !adding }, lit = !adding)
        }
    }
    if (adding) AddMember(model) { adding = false }
    Said(model)
    Rows {
        if (members.isEmpty()) SettingRow(NO_MEMBERS_YET, null)
        members.forEach { member ->
            val removal = memberRemovalLine(member)
            ItemRow(
                member.displayName.ifBlank { member.username },
                listOf(memberLine(member), memberStorageLine(member)).filter(String::isNotBlank).joinToString(SEPARATOR),
                note = removal,
                noteDanger = member.removeProblem != null,
            ) {
                if (member.removing) {
                    ProgressRing(null, size = IconSize.Inline)
                } else if (member.removeProblem != null && mayRemove(me, member)) {
                    RowAction(TRY_AGAIN, { model.openRemove(member) }, enabled = !model.working, danger = true)
                } else {
                    RowAction(RESET_PASSWORD, { askToReset(popups, model, member) }, enabled = !model.working)
                    if (mayRemove(me, member)) RowAction(SoulColdStrings.t("family.member.remove"), { model.openRemove(member) }, enabled = !model.working, danger = true)
                }
            }
        }
    }
}

@Composable
private fun AddMember(model: FamilyModel, added: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf(FamilyPreset.Member) }
    var away by remember { mutableStateOf(true) }
    Card {
        Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L).testTag(ADD_FORM_TAG), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                GlassField(name, { name = it }, Modifier.weight(1f), placeholder = SoulColdStrings.t("family.desktop.their_name"))
                GlassField(username, { username = it.filterNot(Char::isWhitespace).lowercase() }, Modifier.weight(1f), placeholder = SoulColdStrings.t("family.desktop.their_username"))
            }
            Txt(presetLine(preset), DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            FitOrElse(
                { GlazeSegments(FamilyPreset.entries, preset, ::presetName, { preset = it }) },
                { ChoiceButton(FamilyPreset.entries, preset, ::presetName, { preset = it }, title = SoulColdStrings.t("family.desktop.role")) },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = away, interactionSource = null, indication = FocusRing(Corner.RowShape), role = Role.Switch, onValueChange = { away = it }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Txt(ALLOW_AWAY, DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
                    Txt(ALLOW_AWAY_LINE, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
                }
                SoulColdSwitch(away, { away = it }, Modifier.focusProperties { canFocus = false }.semantics { hideFromAccessibility() })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GlazeCapsule(SoulColdIcons.Add, SoulColdStrings.t("family.desktop.add_and_invite"), {
                    model.addMember(username, name, preset, away) {
                        username = ""
                        name = ""
                        added()
                    }
                }, lit = true, enabled = username.isNotBlank() && !model.working)
            }
        }
    }
}

const val ADD_FORM_TAG = "family-add-form"

@Composable
private fun InboxSection(model: FamilyModel) {
    Said(model)
    if (model.inbox.isEmpty()) {
        Rows { SettingRow(SoulColdStrings.t("family.desktop.inbox_none"), SoulColdStrings.t("family.desktop.inbox_none_line")) }
        return
    }
    Rows {
        model.inbox.forEach { request -> InboxRow(model, request) }
    }
}

@Composable
private fun InboxRow(model: FamilyModel, request: FamilyRequest) {
    var note by remember(request.id) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Cover(request.coverArt ?: request.target, Modifier.size(40.dp), shape = RoundedCornerShape(6.dp), online = foundOnline(request.coverArt ?: request.target), side = 40.dp)
            Column(Modifier.weight(1f)) {
                CutTxt(requestTitle(request), DesktopType.tableTitle)
                Txt(listOf(request.displayName.ifBlank { request.username }, requestKindLine(request)).joinToString(SEPARATOR), DesktopType.meta, SoulColdColors.TextMuted)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            GlassField(note, { note = it }, Modifier.weight(1f), placeholder = SoulColdStrings.t("family.desktop.note_for_them"))
            GlazeCapsule(null, SoulColdStrings.t("family.desktop.decline"), { model.decline(request.id, note) }, enabled = !model.working)
            GlazeCapsule(SoulColdIcons.Check, SoulColdStrings.t("family.desktop.approve"), { model.approve(request.id, note) }, lit = true, enabled = !model.working)
        }
    }
}

@Composable
private fun ItemRow(
    title: String,
    line: String,
    state: FamilyRequest? = null,
    cover: String? = null,
    note: String? = null,
    noteDanger: Boolean = false,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RowHeight.Regular).hoverLift(Corner.RowShape).padding(horizontal = RowInset, vertical = Space.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        if (cover != null) Cover(cover, Modifier.size(40.dp), shape = RoundedCornerShape(6.dp), online = foundOnline(cover), side = 40.dp)
        Column(Modifier.weight(1f)) {
            CutTxt(title, DesktopType.tableTitle)
            if (line.isNotBlank()) Txt(line, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 2)
            note?.let { Txt(it, DesktopType.meta, if (noteDanger) SoulColdColors.SignalOrange else SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE) }
        }
        if (state != null) {
            Box(Modifier.width(240.dp), contentAlignment = Alignment.CenterEnd) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                    if (state.state == FamilyRequestState.Approved) ProgressRing(null, size = IconSize.Inline)
                    Txt(requestStateLine(state), DesktopType.meta, stateColor(state.state), maxLines = 2, align = TextAlign.End)
                }
            }
        }
        actions()
    }
}

@Composable
private fun stateColor(state: FamilyRequestState) = when (state) {
    FamilyRequestState.Done -> SoulColdColors.SignalGreen
    FamilyRequestState.Declined, FamilyRequestState.Failed -> SoulColdColors.SignalOrange
    else -> SoulColdColors.TextSecondary
}

fun askForCopy(popups: PopupHost, app: AppState, id: String, title: String) {
    val me = app.family.me ?: return
    val sheet = requestSheet(me)
    popups.showCentred(width = 400.dp) { close ->
        var picked by remember { mutableStateOf(sheet.initial) }
        MenuTitle(SoulColdStrings.t("family.desktop.request_title", "action" to REQUEST_A_COPY, "title" to title))
        sheet.choices.forEach { choice ->
            MenuRow(
                choice.label,
                { picked = choice.quality },
                enabled = choice.enabled,
                detail = choice.detail,
                selected = picked == choice.quality,
            )
        }
        PopupPadding {
            sheet.storageLine?.let { Txt(it, DesktopType.meta, SoulColdColors.SignalOrange, maxLines = Int.MAX_VALUE) }
            sheet.quotaLine?.let { Txt(it, DesktopType.meta, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE) }
            Txt(sheet.approvalLine, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, SoulColdStrings.t("action.cancel"), close)
                GlazeCapsule(SoulColdIcons.Download, SoulColdStrings.t("family.desktop.request"), {
                    close()
                    request(app, id, picked)
                }, lit = true)
            }
        }
    }
}

private fun request(app: AppState, id: String, quality: RequestQuality) {
    app.scope.launch {
        app.family.request(id, quality)
        app.family.said?.let { app.notice = it }
    }
}
