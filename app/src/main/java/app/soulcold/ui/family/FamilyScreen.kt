// Family on the server in use, on the phone. The sections come from the shared model in its order:
// a manager's requests waiting and members first, then Getting started (a member's checklist), My
// plan (the space, what the account may do, the rest behind See all), the account's requests, saved
// songs, devices, Use SoulCold in another app, and Leave the family. Members are added from the first
// row of Members and removed from a member's menu; the remove and leave sheets confirm by the
// username. The server decides; this shows what it says.
package app.soulcold.ui.family

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.soulcold.data.PasswordChanges
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassInput
import app.soulcold.design.GlassSheet
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.SoulColdType
import app.soulcold.family.CopyAsk
import app.soulcold.family.FamilyHub
import app.soulcold.family.FamilyNotifier
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.playback.ServerSwitch
import app.soulcold.server.OutsideMusic
import app.soulcold.server.familyRequestsEmptyLine
import app.soulcold.server.familySavedEmptyLine
import app.soulcold.server.passwordChangeWords
import app.soulcold.subsonic.FamilyDevice
import app.soulcold.subsonic.FamilyLogin
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.FamilyMember
import app.soulcold.subsonic.FamilyPreset
import app.soulcold.subsonic.FamilyRequest
import app.soulcold.subsonic.FamilyRequestState
import app.soulcold.ui.common.AnswerButtons
import app.soulcold.ui.common.Artwork
import app.soulcold.ui.common.HeaderMore
import app.soulcold.ui.common.MoreItem
import app.soulcold.ui.common.PageHeader
import app.soulcold.ui.common.SectionTitle
import app.soulcold.ui.common.screenPadding
import app.soulcold.ui.imports.BRING_MY_MUSIC
import app.soulcold.ui.imports.BRING_YOUR_MUSIC
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

val LocalFamilyCovers = staticCompositionLocalOf<(String) -> String?> { { null } }

@HiltViewModel
class FamilyShellViewModel @Inject constructor(
    val hub: FamilyHub,
    val passwords: PasswordChanges,
    private val switcher: ServerSwitch,
) : ViewModel() {
    fun forgetLeft(left: Left) {
        left.accountId?.let { switcher.remove(it, forgetHere = true) }
    }
}

const val FAMILY_ADD_SOMEONE_TAG = "family-add-someone"
const val FAMILY_LEAVE_TAG = "family-leave"

@Composable
fun FamilyScreen(onBack: () -> Unit, onImport: () -> Unit = {}, owner: FamilyShellViewModel = hiltViewModel()) {
    val hub = owner.hub
    val model = hub.model
    val mode by hub.mode.collectAsStateWithLifecycle()
    val outside by hub.outside.collectAsStateWithLifecycle()
    val hidden by hub.startHidden.collectAsStateWithLifecycle()
    var changingPassword by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf<FamilyMember?>(null) }
    DisposableEffect(Unit) {
        model.watch()
        onDispose { model.stop() }
    }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalFamilyCovers provides { id: String -> hub.coverRef(id) }) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = screenPadding()) {
                item(key = "title") { PageHeader(FAMILY, onBack) }
                val info = model.info
                if (info == null) {
                    item(key = "waiting") { Line(model.problem ?: SoulColdStrings.t("family.page.asking")) }
                } else {
                    item(key = "notices") { NoticesRow() }
                    model.said?.let { item(key = "said") { Line(it, SoulColdColors.TextSecondary) } }
                    val start = model.gettingStarted(hidden)
                    model.sections(start).forEach { section ->
                        when (section) {
                            FamilySection.Inbox -> inbox(model)
                            FamilySection.Members -> info.manager?.let { manager -> members(model, manager.members, manager.liveStreams, onReset = { resetting = it }) }
                            FamilySection.Start -> start?.let { checklist ->
                                title("start", section.title)
                                item(key = "start:card") {
                                    GettingStartedCard(checklist, onMusic = onImport, onDevices = model.handOver::open, onHide = hub::hideStart)
                                }
                            }
                            FamilySection.Plan -> plan(info.me, mode, onImport)
                            FamilySection.Requests -> requests(model, mode)
                            FamilySection.Saved -> saved(hub, mode, outside.offersRequest)
                            FamilySection.Devices -> devices(model, onPassword = { changingPassword = true })
                            FamilySection.Login -> model.login?.let { login(model, hub, it, onPassword = { changingPassword = true }) }
                            FamilySection.Leave -> leave(onLeave = { model.openLeave(hub.leaveRemovesDownloads()) })
                        }
                    }
                }
            }
        }
    }
    HandOverSheetHost(model, hub.serverAddress().orEmpty(), model.me?.username.orEmpty())
    InviteSheetHost(model, hub.serverAddress().orEmpty())
    RemoveSheetHost(model)
    LeaveSheetHost(model)
    val passwords = owner.passwords
    GlassSheet(visible = changingPassword, onDismiss = { if (!passwords.changing.value) changingPassword = false }, tall = true, scrolls = false) {
        if (changingPassword) {
            PasswordSheetContent(
                passwords.changing,
                change = { current, new, answered ->
                    passwords.change(current, new, family = model.me?.managed == true, words = { passwordChangeWords(it, family = true) }, answered = answered)
                },
                close = { changingPassword = false },
            )
        }
    }
    val member = resetting
    GlassSheet(visible = member != null, onDismiss = { resetting = null }) {
        if (member != null) {
            val name = member.displayName.ifBlank { member.username }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(SoulColdStrings.t("family.page.reset_title", "name" to name), style = SoulColdType.headline, color = SoulColdColors.TextPrimary)
                Text(SoulColdStrings.t("family.page.reset_line"), style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
                AnswerButtons(
                    first = { GlazeButton(CANCEL, { resetting = null }, size = ButtonSize.Medium, modifier = it, wrap = true) },
                    second = {
                        AccentButton(RESET_PASSWORD, onClick = {
                            resetting = null
                            model.resetPassword(member)
                        }, size = ButtonSize.Medium, fill = SoulColdColors.Accent, modifier = it, wrap = true)
                    },
                )
            }
        }
    }
}

private fun LazyListScope.login(model: FamilyModel, hub: FamilyHub, login: FamilyLogin, onPassword: () -> Unit) {
    title("login", YOUR_LOGIN)
    item(key = "login:card") {
        val context = LocalContext.current
        LoginCard(
            login,
            fallback = hub.serverAddress().orEmpty(),
            changePassword = onPassword,
            showQr = model.handOver::open,
            actions = PhoneSheetActions(open = { openLink(context, it) }, copy = { copyText(context, it) }),
        )
    }
}

@Composable
private fun Line(text: String, color: Color = SoulColdColors.TextMuted) {
    Text(text, style = SoulColdType.bodySmall, color = color, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
}

private fun LazyListScope.title(key: String, text: String) {
    item(key = "title:$key") { SectionTitle(text, Modifier.padding(top = 16.dp)) }
}

@Composable
private fun NoticesRow() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(FamilyNotifier.canPost(context)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    if (allowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(SoulColdStrings.t("family.page.notices_title"), style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary)
            Text(SoulColdStrings.t("family.page.notices_line"), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
        }
        GlazeButton(SoulColdStrings.t("family.page.notices_on"), { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }, size = ButtonSize.Small, wrap = true)
    }
}

private fun LazyListScope.plan(me: FamilyMe, mode: OutsideMusic, onImport: () -> Unit) {
    val can = me.abilities
    title("plan", MY_PLAN)
    item(key = "plan:who") {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(planTitle(me), style = SoulColdType.body, color = SoulColdColors.TextPrimary)
            val library = libraryRow(me)
            Text(if (can.musicGoesToShared) library.title else spaceLine(me), style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            library.share?.let { Meter(it) }
            if (mode.savesOutside && (can.weeklyRequestLimit > 0 || me.requestsThisWeek > 0)) {
                Text(weeklyLine(me.requestsThisWeek, can.weeklyRequestLimit), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            }
        }
    }
    item(key = "plan:can") { PlanAbilities(familyPlanLines(can, mode), allowedPlanLines(can, mode)) }
    if (can.importPlaylists) {
        item(key = "plan:import") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BRING_YOUR_MUSIC, style = SoulColdType.body, color = SoulColdColors.TextPrimary)
                Text(SoulColdStrings.t("family.start.bring_desc"), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
                GlazeButton(BRING_MY_MUSIC, onImport, size = ButtonSize.Small, wrap = true)
            }
        }
    }
}

@Composable
private fun PlanAbilities(all: List<AbilityLine>, allowed: List<AbilityLine>) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            WHAT_YOU_CAN_DO,
            style = SoulColdType.caption,
            color = SoulColdColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).semantics { heading() },
        )
        (if (open) all else allowed).forEach { line -> AbilityRow(line) }
        if (all.size > allowed.size) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = !open }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(if (open) SoulColdStrings.t("action.show_less") else SEE_ALL, style = SoulColdType.bodySmall, color = SoulColdColors.AccentHover)
                Icon(painterResource(if (open) SoulColdIcons.Collapse else SoulColdIcons.Chevron), contentDescription = null, tint = SoulColdColors.AccentHover, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun AbilityRow(line: AbilityLine) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(if (line.on) SoulColdIcons.Check else SoulColdIcons.Close),
            contentDescription = null,
            tint = if (line.on) SoulColdColors.TextSecondary else SoulColdColors.TextMuted,
            modifier = Modifier.size(16.dp),
        )
        Text(line.text, style = SoulColdType.bodySmall, color = if (line.on) SoulColdColors.TextPrimary else SoulColdColors.TextMuted, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun Meter(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(SoulColdColors.TextMuted.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(3.dp).background(SoulColdColors.Accent))
    }
}

private fun LazyListScope.requests(model: FamilyModel, mode: OutsideMusic) {
    title("requests", REQUESTS)
    if (model.requests.isEmpty()) {
        item(key = "requests:none") { Line(familyRequestsEmptyLine(mode)) }
        return
    }
    items(model.requests, key = { "request:${it.id}" }) { request ->
        ItemLine(request.title.ifBlank { request.target }, listOf(request.artist, requestKindLine(request)).filter(String::isNotBlank).joinToString(SEPARATOR), state = request, cover = request.coverArt ?: request.target) {
            if (request.state == FamilyRequestState.Pending) GlazeButton(CANCEL, { model.cancel(request.id) }, size = ButtonSize.ExtraSmall, enabled = !model.working)
        }
    }
}

private fun LazyListScope.devices(model: FamilyModel, onPassword: () -> Unit) {
    title("devices", DEVICES)
    if (model.devices.isEmpty()) item(key = "devices:none") { Line(SoulColdStrings.t("family.page.devices_none")) }
    items(model.devices, key = { "device:${it.id}" }) { device -> DeviceLine(model, device) }
    item(key = "devices:actions") {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(SIGN_OUT_EVERYWHERE, style = SoulColdType.body, color = SoulColdColors.TextPrimary)
            Text(SIGN_OUT_EVERYWHERE_LINE, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlazeButton(CHANGE_PASSWORD, onPassword, Modifier.weight(1f, fill = false), size = ButtonSize.Small, wrap = true)
                GlazeButton(HANDOVER_TITLE, model.handOver::open, Modifier.weight(1f, fill = false), size = ButtonSize.Small, icon = painterResource(SoulColdIcons.QrCode), wrap = true)
            }
        }
    }
}

@Composable
private fun DeviceLine(model: FamilyModel, device: FamilyDevice) {
    ItemLine(device.name.ifBlank { SoulColdStrings.t("family.page.a_device") }, deviceLine(device)) {
        if (device.current) Text(SoulColdStrings.t("family.page.this_phone"), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
        else GlazeButton(REMOVE_FROM_LIST, { model.forget(device) }, size = ButtonSize.ExtraSmall, enabled = !model.working)
    }
}

private fun LazyListScope.saved(hub: FamilyHub, mode: OutsideMusic, asks: Boolean) {
    val saved = hub.model.saved
    title("saved", SAVED)
    if (saved.isEmpty) {
        item(key = "saved:none") { Line(familySavedEmptyLine(mode)) }
        return
    }
    items(saved.songs, key = { "saved:song:${it.id}" }) { song ->
        ItemLine(song.title, listOfNotNull(song.artist, song.album).joinToString(SEPARATOR)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (asks) GlazeButton(SoulColdStrings.t("family.page.request"), { hub.ask(song.id, song.title) }, size = ButtonSize.ExtraSmall)
                GlazeButton(SoulColdStrings.t("action.remove"), { hub.model.unsave(song.id, album = false) }, size = ButtonSize.ExtraSmall)
            }
        }
    }
    items(saved.albums, key = { "saved:album:${it.id}" }) { album ->
        ItemLine(album.name, SoulColdStrings.t("family.page.album_by", "artist" to album.artist.orEmpty())) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (asks) GlazeButton(SoulColdStrings.t("family.page.request"), { hub.ask(album.id, album.name) }, size = ButtonSize.ExtraSmall)
                GlazeButton(SoulColdStrings.t("action.remove"), { hub.model.unsave(album.id, album = true) }, size = ButtonSize.ExtraSmall)
            }
        }
    }
}

private fun LazyListScope.members(model: FamilyModel, members: List<FamilyMember>, live: Int, onReset: (FamilyMember) -> Unit) {
    title("members", MEMBERS)
    item(key = "members:add") { AddSomeone(model) }
    if (live > 0) item(key = "members:live") { Line(SoulColdStrings.pGrouped("family.members.playing_now", live)) }
    val others = members.filterNot { it.username.equals(model.me?.username, ignoreCase = true) }
    if (others.isEmpty()) item(key = "members:none") { Line(NO_MEMBERS_YET) }
    items(members, key = { "member:${it.username}" }) { member -> MemberLine(model, member, onReset) }
}

@Composable
private fun MemberLine(model: FamilyModel, member: FamilyMember, onReset: (FamilyMember) -> Unit) {
    val name = member.displayName.ifBlank { member.username }
    val stopped = member.removeProblem != null && !member.removing
    val offers = buildList {
        if (!member.removing && !stopped) add(MoreItem(RESET_PASSWORD, SoulColdIcons.Lock, enabled = !model.working) { onReset(member) })
        if (mayRemove(model.me, member)) add(MoreItem(REMOVE_FROM_FAMILY, SoulColdIcons.Delete, destructive = true, opensPage = true) { model.openRemove(member) })
    }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary, maxLines = 1)
            Text(listOf(memberLine(member), memberStorageLine(member)).joinToString(SEPARATOR), style = SoulColdType.caption, color = SoulColdColors.TextMuted, maxLines = 2)
            memberRemovalLine(member)?.let { Text(it, style = SoulColdType.caption, color = if (member.removing) SoulColdColors.TextSecondary else SoulColdColors.SignalOrange) }
        }
        if (stopped && mayRemove(model.me, member)) {
            GlazeButton(TRY_AGAIN, { model.openRemove(member) }, size = ButtonSize.ExtraSmall, wrap = true)
        } else {
            HeaderMore(offers, quiet = true, title = SoulColdStrings.t("family.page.more_for", "name" to name))
        }
    }
}

@Composable
private fun AddSomeone(model: FamilyModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { adding = !adding }
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag(FAMILY_ADD_SOMEONE_TAG),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(32.dp).background(SoulColdColors.AccentTonal, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Icon(painterResource(SoulColdIcons.AddToLibrary), contentDescription = null, tint = SoulColdColors.TextPrimary, modifier = Modifier.size(18.dp))
            }
            Text(ADD_SOMEONE, style = SoulColdType.body, color = SoulColdColors.TextPrimary, modifier = Modifier.weight(1f))
            Icon(painterResource(if (adding) SoulColdIcons.Collapse else SoulColdIcons.Chevron), contentDescription = null, tint = SoulColdColors.TextMuted, modifier = Modifier.size(16.dp))
        }
        if (adding) AddMember(model, onAdded = { adding = false })
    }
}

@Composable
private fun AddMember(model: FamilyModel, onAdded: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var preset by rememberSaveable { mutableStateOf(FamilyPreset.Member) }
    var away by rememberSaveable { mutableStateOf(true) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassInput(name, { name = it }, placeholder = SoulColdStrings.t("family.page.name_hint"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        GlassInput(username, { username = it.filterNot(Char::isWhitespace).lowercase() }, placeholder = SoulColdStrings.t("family.page.username_hint"), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FamilyPreset.entries.forEach { choice ->
                if (choice == preset) AccentButton(presetName(choice), onClick = { preset = choice }, size = ButtonSize.ExtraSmall)
                else GlazeButton(presetName(choice), { preset = choice }, size = ButtonSize.ExtraSmall)
            }
        }
        Text(presetLine(preset), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = away, role = Role.Switch, onValueChange = { away = it })
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(ALLOW_AWAY, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary)
                Text(ALLOW_AWAY_LINE, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            }
            SoulColdSwitch(away, { away = it }, Modifier.clearAndSetSemantics {})
        }
        AccentButton(SoulColdStrings.t("family.page.add_button"), onClick = {
            model.addMember(username, name, preset, away) {
                username = ""
                name = ""
                onAdded()
            }
        }, size = ButtonSize.Small, enabled = username.isNotBlank() && !model.working, wrap = true)
    }
}

private fun LazyListScope.leave(onLeave: () -> Unit) {
    title("leave", LEAVE_THE_FAMILY)
    item(key = "leave:row") {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(SoulColdStrings.t("family.leave.desc"), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            AccentButton(
                SoulColdStrings.t("family.leave.title"),
                onClick = onLeave,
                size = ButtonSize.Small,
                fill = SoulColdColors.DestructiveFill,
                modifier = Modifier.testTag(FAMILY_LEAVE_TAG),
                wrap = true,
            )
        }
    }
}

private fun LazyListScope.inbox(model: FamilyModel) {
    title("inbox", REQUESTS_WAITING)
    if (model.inbox.isEmpty()) {
        item(key = "inbox:none") { Line(SoulColdStrings.t("family.inbox.none")) }
        return
    }
    items(model.inbox, key = { "inbox:${it.id}" }) { request -> InboxLine(model, request) }
}

@Composable
private fun InboxLine(model: FamilyModel, request: FamilyRequest) {
    var note by rememberSaveable(request.id) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val id = request.coverArt ?: request.target
            LocalFamilyCovers.current(id)?.let { Artwork(it, 44.dp, Modifier.padding(end = 12.dp), shape = RoundedCornerShape(6.dp), outside = id.startsWith(OUTSIDE_COVER)) }
            Column(Modifier.weight(1f)) {
                Text(requestTitle(request), style = SoulColdType.body, color = SoulColdColors.TextPrimary, maxLines = 2)
                Text(listOf(request.displayName.ifBlank { request.username }, requestKindLine(request)).joinToString(SEPARATOR), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            }
        }
        GlassInput(note, { note = it }, placeholder = SoulColdStrings.t("family.page.note_hint"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentButton(SoulColdStrings.t("family.page.approve"), onClick = { model.approve(request.id, note) }, size = ButtonSize.Small, enabled = !model.working, wrap = true)
            GlazeButton(SoulColdStrings.t("family.page.decline"), { model.decline(request.id, note) }, size = ButtonSize.Small, enabled = !model.working, wrap = true)
        }
    }
}

@Composable
private fun ItemLine(title: String, line: String, state: FamilyRequest? = null, cover: String? = null, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val ref = cover?.let(LocalFamilyCovers.current)
        if (ref != null) Artwork(ref, 44.dp, Modifier.padding(end = 12.dp), shape = RoundedCornerShape(6.dp), outside = cover.startsWith(OUTSIDE_COVER))
        Column(Modifier.weight(1f)) {
            Text(title, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary, maxLines = 1)
            if (line.isNotBlank()) Text(line, style = SoulColdType.caption, color = SoulColdColors.TextMuted, maxLines = 2)
            state?.let { Text(requestStateLine(it), style = SoulColdType.caption, color = stateColor(it.state)) }
        }
        Box(Modifier.padding(start = 12.dp)) { actions() }
    }
}

private val SEPARATOR: String get() = SoulColdStrings.t("imports.count.separator")
private const val OUTSIDE_COVER = "ext-"

@Composable
private fun stateColor(state: FamilyRequestState) = when (state) {
    FamilyRequestState.Done -> SoulColdColors.SignalGreen
    FamilyRequestState.Declined, FamilyRequestState.Failed -> SoulColdColors.SignalOrange
    else -> SoulColdColors.TextSecondary
}

@Composable
fun FamilyRequestSheetHost(owner: FamilyShellViewModel = hiltViewModel()) {
    val hub = owner.hub
    val ask = hub.asking
    val me = hub.me
    GlassSheet(visible = ask != null && me != null, onDismiss = hub::closeSheet) {
        if (ask != null && me != null) RequestSheetBody(hub, ask, requestSheet(me))
    }
}

@Composable
private fun ColumnScope.RequestSheetBody(hub: FamilyHub, ask: CopyAsk, sheet: RequestSheet) {
    var picked by remember(ask) { mutableStateOf(sheet.initial) }
    Text(REQUEST_A_COPY, style = SoulColdType.section, color = SoulColdColors.TextPrimary, modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() })
    Text(ask.title, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
    sheet.choices.forEach { choice ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = choice.enabled, role = Role.RadioButton) { picked = choice.quality }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(choice.label, style = SoulColdType.body, color = if (choice.enabled) SoulColdColors.TextPrimary else SoulColdColors.TextMuted)
                Text(choice.detail, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
            }
            if (picked == choice.quality) Icon(painterResource(SoulColdIcons.Check), contentDescription = SoulColdStrings.t("family.page.picked"), tint = SoulColdColors.TextPrimary, modifier = Modifier.size(18.dp))
        }
    }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        sheet.storageLine?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.SignalOrange) }
        sheet.quotaLine?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.TextSecondary) }
        Text(sheet.approvalLine, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
    }
    AccentButton(SoulColdStrings.t("family.page.request"), onClick = { hub.request(ask, picked) }, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth(), wrap = true)
}
