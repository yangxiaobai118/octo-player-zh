package app.soulcold.desktop.family

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.CardEdge
import app.soulcold.design.CardFill
import app.soulcold.design.DesktopType
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.GlazeSegments
import app.soulcold.design.Glyph
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.LocalTabStops
import app.soulcold.design.MonoFontFamily
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdDuration
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.SoulColdType
import app.soulcold.design.PopupHost
import app.soulcold.design.Separator
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.design.motionScale
import app.soulcold.design.soulcoldTween
import app.soulcold.desktop.AppState
import app.soulcold.desktop.pages.openJoinLink
import app.soulcold.desktop.system.openInBrowser
import app.soulcold.desktop.ui.LocalWindowShown
import app.soulcold.connection.GatewayWords
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.FamilyRole
import app.soulcold.ui.family.ASK_OWNER_OUTSIDE
import app.soulcold.ui.family.COPIED
import app.soulcold.ui.family.COPIED_MS
import app.soulcold.ui.family.FamilyModel
import app.soulcold.ui.family.InviteSheet
import app.soulcold.ui.family.LinkOptions
import app.soulcold.ui.family.LinkReach
import app.soulcold.ui.family.MAKE_NEW_CODE
import app.soulcold.ui.family.MORE_BELOW
import app.soulcold.ui.family.NEW_CODE
import app.soulcold.ui.family.NEW_CODE_MS
import app.soulcold.ui.family.OPEN_STATUS
import app.soulcold.ui.family.RENEW_FAILED
import app.soulcold.ui.family.SEND_NEW_LINK
import app.soulcold.ui.family.SET_OUTSIDE_FIRST
import app.soulcold.ui.family.STILL_THERE
import app.soulcold.ui.family.TRY_AGAIN
import app.soulcold.ui.family.countdownAnnouncement
import app.soulcold.ui.family.countdownLine
import app.soulcold.ui.family.countdownWarns
import app.soulcold.ui.family.dashboardStatusPage
import app.soulcold.ui.family.inviteCaption
import app.soulcold.ui.family.farPanel
import app.soulcold.ui.family.inviteHereTitle
import app.soulcold.ui.family.inviteHomeLine
import app.soulcold.ui.family.inviteReachLabel
import app.soulcold.ui.family.inviteReachQuestion
import app.soulcold.ui.family.linkServer
import app.soulcold.ui.family.reachLine
import app.soulcold.ui.family.reachQuestion
import app.soulcold.ui.family.secondsLeft
import app.soulcold.ui.family.shownLink
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.soulcold.desktop.system.DesktopServices
import java.time.Instant
import app.soulcold.subsonic.FamilySignInPending
import app.soulcold.ui.family.ALLOW
import app.soulcold.ui.family.DENY
import app.soulcold.ui.family.HANDOVER_CAPTION
import app.soulcold.ui.family.HANDOVER_TITLE
import app.soulcold.ui.family.HandOverSheet
import app.soulcold.ui.family.askingTitle

// A new member's invite: the QR code and link that let them choose a
// password and join.
fun showInvite(popups: PopupHost, app: AppState, model: FamilyModel, invite: () -> InviteSheet? = { model.invite }) {
    val opened = invite() ?: return
    invites += 1
    val id = invites
    val sheetId = opened.id
    popups.showFamilyDialog { close ->
        key(id) { InvitePopup(sheetId, app, model, invite, close) }
    }
}

private var invites = 0

@Composable
private fun ColumnScope.InvitePopup(sheetId: Int, app: AppState, model: FamilyModel, invite: () -> InviteSheet?, close: () -> Unit) {
    DisposableEffect(sheetId) { onDispose { if (model.invite?.id == sheetId) model.closeInvite() } }
    val current = invite()
    if (current == null) {
        LaunchedEffect(Unit) { close() }
        return
    }
    val server = app.connection?.client?.primaryUrl?.toString()?.removeSuffix("/").orEmpty()
    InviteCard(
        current,
        server,
        newLink = model::sendNewLink,
        actions = SheetActions(
            done = close,
            open = app::openJoinLink,
            openPage = { openInBrowser(it, app.os) },
            owner = model.me?.role == FamilyRole.Owner,
        ),
        copy = ::copyText,
        signInPage = app.connection?.behindSignInPage == true,
    )
}

// "Sign in on another device": the QR code that hands this app's sign-in to
// another device of the same person, renewed while it shows, and the
// question when a device scans it. A dialog in the middle of the window,
// over the page dimmed and blurred.
fun showHandOver(popups: PopupHost, app: AppState, model: FamilyModel, now: () -> Instant = Instant::now) {
    val source = model.handOver
    if (source.sheet == null) source.open()
    val id = source.sheet?.id ?: return
    popups.showFamilyDialog { close ->
        key(id) { HandOverPopup(app, model, id, now, close) }
    }
}

@Composable
private fun ColumnScope.HandOverPopup(app: AppState, model: FamilyModel, id: Int, now: () -> Instant, close: () -> Unit) {
    val source = model.handOver
    DisposableEffect(Unit) { onDispose { if (source.sheet?.id == id) source.close() } }
    val shown = LocalWindowShown.current
    LaunchedEffect(shown) { source.sheetOnScreen(shown) }
    val sheet = source.sheet
    if (sheet == null) {
        LaunchedEffect(Unit) { close() }
        return
    }
    val server = app.connection?.client?.primaryUrl?.toString()?.removeSuffix("/").orEmpty()
    val actions = SheetActions(
        newCode = source::newCode,
        retry = source::retry,
        done = close,
        open = app::openJoinLink,
        openPage = { openInBrowser(it, app.os) },
        owner = model.me?.role == FamilyRole.Owner,
    )
    val asking = sheet.asking
    if (asking != null) {
        AskingCard(asking, sending = sheet.sending, allow = source::allow, deny = source::deny)
        return
    }
    HandOverCard(
        sheet,
        awayAllowed = model.me?.abilities?.away != false,
        server = server,
        avatarName = model.me?.displayName?.ifBlank { null } ?: app.connection?.client?.username.orEmpty(),
        actions = actions,
        copy = ::copyText,
        now = now,
        username = app.connection?.client?.username,
    )
}

@Composable
fun ColumnScope.HandOverCard(
    sheet: HandOverSheet,
    awayAllowed: Boolean,
    server: String,
    avatarName: String,
    actions: SheetActions,
    copy: (String) -> Unit,
    now: () -> Instant = Instant::now,
    // Named in the link, for the family page to show.
    username: String? = null,
) {
    val done = remember { FocusRequester() }
    FocusOnDone(done)
    // A control that goes away with the change it makes first hands the
    // keyboard to Done.
    val actions = actions.handingFocusTo(done)
    var clock by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000 - clock.toEpochMilli() % 1_000)
            clock = now()
        }
    }
    val start = sheet.start
    val seconds = secondsLeft(start?.expires, clock)
    val ended = sheet.done != null || sheet.failed != null
    val subtitle = when {
        sheet.done != null -> SoulColdStrings.t("family.desktop.handed_over")
        sheet.waiting -> SoulColdStrings.t("family.desktop.making_code")
        sheet.stale -> SoulColdStrings.t("family.desktop.code_expired")
        else -> countdownLine(seconds)
    }
    val warn = start != null && !sheet.stale && !ended && countdownWarns(seconds)
    val options = sheet.options(awayAllowed, username)
    var picked by remember(sheet.id) { mutableStateOf<LinkReach?>(null) }
    val reach = picked ?: options?.default ?: LinkReach.Anywhere
    Header(avatarName, HANDOVER_TITLE, subtitle, if (warn) SoulColdColors.SignalOrange else SoulColdColors.TextMuted, clock = !ended, close = actions.done)
    if (start != null && !sheet.stale && !ended) Announce(countdownAnnouncement(seconds))
    val target = remember { BringIntoViewRequester() }
    val finished = sheet.done
    val failed = sheet.failed
    val error = sheet.error
    ScrollArea(target) {
        when {
            finished != null -> Finished(finished)
            failed != null -> Problem(failed, actions.newCode)
            error != null && start == null -> Problem(error, actions.retry)
            options == null -> Columns(
                left = { SkeletonBlock(QrWellSide, QrWellSide, 20.dp, Modifier.semantics { contentDescription = SoulColdStrings.t("family.desktop.making_code") }) },
                right = {
                    SkeletonBlock(96.dp, 12.dp, 6.dp)
                    SkeletonBlock(Dp.Unspecified, 40.dp, 20.dp)
                },
            )
            else -> {
                if (options.choosable) ReachChooser(reachQuestion(own = true), reach, options, server, actions) { picked = it }
                HandOverBody(sheet, options, reach, actions, copy, target)
            }
        }
    }
    Footer(done, actions.done)
}

@Composable
private fun HandOverBody(sheet: HandOverSheet, options: LinkOptions, reach: LinkReach, actions: SheetActions, copy: (String) -> Unit, target: BringIntoViewRequester) {
    val link = options.linkFor(reach)
    var notice by remember { mutableStateOf(false) }
    LaunchedEffect(sheet.renewed) {
        if (sheet.renewed > 0) {
            notice = true
            delay(NEW_CODE_MS)
            notice = false
        }
    }
    val motion = motionScale()
    Columns(
        left = if (link == null) {
            null
        } else {
            {
                Label(SoulColdStrings.t("family.desktop.scan"))
                Box(Modifier.testTag(CARD_QR_TAG)) {
                    QrWell(link, SoulColdStrings.t("family.desktop.handover_qr"), dim = sheet.stale) {
                        if (sheet.stale) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Txt(STILL_THERE, DesktopType.emphasis, SoulColdColors.TextPrimary)
                                AccentButton(MAKE_NEW_CODE, actions.newCode, size = ButtonSize.Small, fill = SoulColdColors.Accent)
                            }
                        }
                    }
                }
                if (notice) Announce(NEW_CODE)
                Crossfade(notice, Modifier.width(QrWellSide).heightIn(min = 22.dp), animationSpec = soulcoldTween(motion, SoulColdDuration.Card), label = "notice") { showing ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (showing) {
                            Row(
                                Modifier.background(SoulColdColors.AccentSelected, PillShape).padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Glyph(SoulColdIcons.Check, size = IconSize.Mark)
                                Txt(NEW_CODE, DesktopType.label, SoulColdColors.TextPrimary)
                            }
                        } else {
                            Caption(HANDOVER_CAPTION, center = true)
                        }
                    }
                }
            }
        },
        right = {
            if (link != null) {
                Label(SoulColdStrings.t("family.desktop.open_link_on_it"))
                LinkRow(link, SoulColdStrings.t("family.desktop.copy_link"), copy, actions.open)
                Spacer(Modifier.height(10.dp))
            }
            Label(SoulColdStrings.t("family.desktop.what_happens"))
            Column(Modifier.bringIntoViewRequester(target), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    SoulColdStrings.t("family.desktop.handover_step_scan"),
                    SoulColdStrings.t("family.desktop.handover_step_allow"),
                    SoulColdStrings.t("family.desktop.handover_step_sealed"),
                ).forEachIndexed { i, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(20.dp).background(SoulColdColors.AccentTonal, CircleShape), contentAlignment = Alignment.Center) {
                            Txt("${i + 1}", DesktopType.label, SoulColdColors.TextPrimary)
                        }
                        Txt(step, DesktopType.meta, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 2)
                    }
                }
            }
            if (sheet.refreshFailed) Txt(RENEW_FAILED, DesktopType.meta, SoulColdColors.SignalOrange, maxLines = 2)
        },
    )
}

// The hand-over went: a check and what happens next.
@Composable
private fun Finished(words: String) {
    Row(
        Modifier.fillMaxWidth().background(CardFill, CardShape).border(1.dp, CardEdge, CardShape).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).background(SoulColdColors.SignalGreen.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
            Glyph(SoulColdIcons.Check, size = IconSize.Toolbar, tint = SoulColdColors.SignalGreen)
        }
        Txt(words, DesktopType.body, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 3)
    }
}

// A device scanned the code: its name large, its platform, and Allow (the
// one primary button) or Deny.
@Composable
fun ColumnScope.AskingCard(asking: FamilySignInPending, sending: Boolean, allow: () -> Unit, deny: () -> Unit) {
    val focus = remember { FocusRequester() }
    FocusOnDone(focus)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(56.dp).background(SoulColdColors.AccentSelected, CircleShape), contentAlignment = Alignment.Center) {
            Glyph(SoulColdIcons.Device, size = IconSize.Feature)
        }
        Txt(SoulColdStrings.t("family.desktop.sign_in_on"), DesktopType.meta, SoulColdColors.TextMuted)
        Txt(asking.deviceName.ifBlank { SoulColdStrings.t("family.desktop.new_device") }, SoulColdType.title, SoulColdColors.TextPrimary, maxLines = 2, align = TextAlign.Center)
        if (asking.platform.isNotBlank()) Txt(asking.platform, DesktopType.body, SoulColdColors.TextSecondary)
        Txt(SoulColdStrings.t("signin.handover.asking_line"), DesktopType.meta, SoulColdColors.TextMuted, maxLines = 3, align = TextAlign.Center)
        Announce(askingTitle(asking))
    }
    Separator()
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
    ) {
        GlazeCapsule(null, DENY, deny, enabled = !sending)
        AccentButton(ALLOW, allow, Modifier.width(120.dp).focusRequester(focus), size = ButtonSize.Medium, fill = SoulColdColors.Accent, loading = sending)
    }
}

// A family dialog as the app shows it: in the middle of the window, over
// the page dimmed and blurred, its middle scrolling when the window is
// small while its footer stays in sight.
fun PopupHost.showFamilyDialog(content: @Composable ColumnScope.(close: () -> Unit) -> Unit) =
    showCentred(width = SheetWidth, maxHeight = 2000.dp, scrim = true, scrollsItself = true, content = content)

// What the popup's buttons do, and whether its viewer owns the family (who
// can set the outside address).
class SheetActions(
    val otherApps: () -> Unit = {},
    val backToCode: () -> Unit = {},
    val newCode: () -> Unit = {},
    val retry: () -> Unit = {},
    val done: () -> Unit = {},
    val open: (String) -> Unit = {},
    val openPage: (String) -> Unit = {},
    val owner: Boolean = false,
)

// Test tags, for checking what is in sight.
const val CARD_QR_TAG = "family-card-qr"
const val CARD_DONE_TAG = "family-card-done"
const val CARD_MORE_TAG = "family-card-more"

private fun SheetActions.handingFocusTo(done: FocusRequester): SheetActions {
    fun (() -> Unit).first(): () -> Unit = {
        runCatching { done.requestFocus() }
        this()
    }
    return SheetActions(otherApps.first(), backToCode.first(), newCode.first(), retry.first(), this.done, open, openPage, owner)
}

private val SheetWidth = 640.dp
private val QrSide = 188.dp
private val QrWellSide = QrSide + 28.dp
internal val Mono = DesktopType.table.copy(fontFamily = MonoFontFamily)
internal val BigCode = DesktopType.table.copy(fontFamily = MonoFontFamily, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
private val CardShape = RoundedCornerShape(12.dp)
private val WellShape = RoundedCornerShape(20.dp)
private val PillShape = RoundedCornerShape(50)
private val ChoiceShape = RoundedCornerShape(12.dp)
private val ChoiceType = DesktopType.emphasis.copy(fontSize = 15.sp)

@Composable
fun ColumnScope.InviteCard(invite: InviteSheet, server: String, newLink: () -> Unit, actions: SheetActions, copy: (String) -> Unit, signInPage: Boolean = false) {
    val focus = remember { FocusRequester() }
    FocusOnDone(focus)
    val options = invite.options
    var picked by remember(invite.username) { mutableStateOf<LinkReach?>(null) }
    val reach = picked ?: options.default
    val url = options.linkFor(reach)
    Header(invite.name, invite.title, invite.subtitle, SoulColdColors.TextMuted, clock = true, close = actions.done)
    val target = remember { BringIntoViewRequester() }
    ScrollArea(target) {
        if (options.choosable) InviteReach(invite.name, reach, options, server, actions) { picked = it }
        val waiting = invite.loading || invite.url == null
        if (url != null || waiting) {
            val far = farPanel(invite.name, options, reach)
            Ways(
                here = {
                    WayTitle(inviteHereTitle(invite.name))
                    Box(Modifier.fillMaxWidth().testTag(INVITE_HERE_TAG), contentAlignment = Alignment.Center) {
                        if (url == null) {
                            SkeletonBlock(QrWellSide, QrWellSide, 20.dp)
                        } else {
                            QrWell(url, SoulColdStrings.t("family.desktop.invite_qr", "name" to invite.name), dim = false)
                        }
                    }
                    if (url != null) Caption(inviteCaption(invite.name), center = true)
                },
                elsewhere = {
                    WayTitle(far.title)
                    Txt(far.line, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.testTag(INVITE_FAR_TAG), maxLines = Int.MAX_VALUE)
                    if (far.setAddressFirst) SetAddressFirst(server, actions)
                    if (url != null) {
                        LinkRow(url, SoulColdStrings.t("family.desktop.copy_link"), copy, actions.open)
                    } else {
                        SkeletonBlock(Dp.Unspecified, 40.dp, 20.dp)
                    }
                },
            )
        }
        Label(SoulColdStrings.t("family.desktop.then"))
        Txt(invite.next, DesktopType.body, SoulColdColors.TextPrimary, Modifier.bringIntoViewRequester(target), maxLines = Int.MAX_VALUE)
        invite.error?.let { Txt(it, DesktopType.meta, SoulColdColors.SignalOrange, maxLines = Int.MAX_VALUE) }
        if (signInPage) Txt(GatewayWords.SHARE_LINE, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
    }
    Footer(focus, actions.done) {
        LinkAction(SEND_NEW_LINK, SoulColdIcons.Share, newLink, enabled = !invite.loading)
    }
}

@Composable
private fun InviteReach(name: String, reach: LinkReach, options: LinkOptions, server: String, actions: SheetActions, pick: (LinkReach) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(inviteReachQuestion(name), DesktopType.label, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
        GlazeSegments(LinkReach.entries, reach, ::inviteReachLabel, pick, Modifier.testTag(INVITE_REACH_TAG))
        when {
            reach == LinkReach.Home -> Txt(inviteHomeLine(name), DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            !options.anywhereAvailable -> SetAddressFirst(server, actions)
            else -> reachLine(reach, options)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE) }
        }
    }
}

@Composable
private fun Ways(here: @Composable ColumnScope.() -> Unit, elsewhere: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= WaysSideBySide) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Way(Modifier.weight(1f), here)
                Way(Modifier.weight(1f), elsewhere)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Way(Modifier.fillMaxWidth(), here)
                Way(Modifier.fillMaxWidth(), elsewhere)
            }
        }
    }
}

@Composable
private fun Way(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.background(CardFill, CardShape).border(1.dp, CardEdge, CardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun WayTitle(text: String) = Txt(text, DesktopType.emphasis, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)

const val INVITE_HERE_TAG = "invite-here"
const val INVITE_FAR_TAG = "invite-far"
const val INVITE_REACH_TAG = "invite-reach"
private val WaysSideBySide = 520.dp

// Focus starts on Done, once the popup has laid out.
@Composable
private fun FocusOnDone(done: FocusRequester) {
    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        runCatching { done.requestFocus() }
    }
}

// The part that scrolls when the window is too small for it all: a soft
// fade at its bottom edge and a "More below" button that brings `target`
// (the code) into view, both gone once the bottom is reached.
@Composable
private fun ColumnScope.ScrollArea(target: BringIntoViewRequester, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    Box(Modifier.weight(1f, fill = false)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        MoreBelow(scroll, target, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun MoreBelow(scroll: ScrollState, target: BringIntoViewRequester, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val motion = motionScale()
    AnimatedVisibility(scroll.canScrollForward, modifier, enter = fadeIn(soulcoldTween(motion, SoulColdDuration.Card)), exit = fadeOut(soulcoldTween(motion, SoulColdDuration.Card))) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).background(Brush.verticalGradient(listOf(Color.Transparent, SoulColdColors.Background.copy(alpha = 0.94f)))),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Row(
                Modifier
                    .padding(bottom = 6.dp)
                    .background(SoulColdColors.AccentSelected, PillShape)
                    .border(1.dp, CardEdge, PillShape)
                    .hoverLift(PillShape)
                    .clickable(role = Role.Button, onClickLabel = MORE_BELOW) {
                        scope.launch {
                            target.bringIntoView()
                            if (scroll.canScrollForward) scroll.animateScrollTo(scroll.maxValue)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .testTag(CARD_MORE_TAG),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Txt(MORE_BELOW, DesktopType.label, SoulColdColors.TextPrimary)
                Glyph(SoulColdIcons.Collapse, size = IconSize.Inline)
            }
        }
    }
}

// Whose device it is (their initial), the title, and how long the code
// lasts beside a clock.
@Composable
private fun Header(name: String, title: String, subtitle: String, subtitleColor: Color, clock: Boolean, close: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            Modifier.size(42.dp).background(SoulColdColors.AccentSelected, CircleShape).border(1.dp, SoulColdColors.TextPrimary.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Txt(initial, SoulColdType.section, SoulColdColors.TextPrimary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt(title, SoulColdType.headline, SoulColdColors.TextPrimary, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (clock) Glyph(SoulColdIcons.Timer, size = IconSize.Inline, tint = subtitleColor)
                Txt(subtitle, DesktopType.meta, subtitleColor, maxLines = 2)
            }
        }
        // Escape closes it too, so the keyboard skips this.
        CompositionLocalProvider(LocalTabStops provides false) {
            IconAction(SoulColdIcons.Close, SoulColdStrings.t("action.close"), close, size = 32.dp, iconSize = IconSize.Toolbar)
        }
    }
}

// Read out once, politely, when it changes; nothing to see.
@Composable
internal fun Announce(words: String?) {
    if (words == null) return
    Box(Modifier.size(1.dp).semantics {
        liveRegion = LiveRegionMode.Polite
        contentDescription = words
    })
}

// Where the link will be used: a question, two equal choices (a radio
// group), and a line saying which address the chosen one goes through.
// Anywhere before the server has an outside address shows a lock, and
// choosing it explains what to do, right under the choices.
@Composable
private fun ReachChooser(question: String, reach: LinkReach, options: LinkOptions, server: String, actions: SheetActions, pick: (LinkReach) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(question, DesktopType.label, SoulColdColors.TextSecondary)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReachOption(LinkReach.Anywhere, SoulColdIcons.Globe, reach == LinkReach.Anywhere, locked = !options.anywhereAvailable, Modifier.weight(1f).fillMaxHeight()) { pick(LinkReach.Anywhere) }
            ReachOption(LinkReach.Home, SoulColdIcons.Home, reach == LinkReach.Home, locked = false, Modifier.weight(1f).fillMaxHeight()) { pick(LinkReach.Home) }
        }
        val line = reachLine(reach, options)
        if (line != null) {
            Txt(line, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 2)
        } else {
            SetAddressFirst(server, actions)
        }
    }
}

@Composable
private fun SetAddressFirst(server: String, actions: SheetActions) {
    Row(
        Modifier.fillMaxWidth().background(CardFill, CardShape).border(1.dp, CardEdge, CardShape).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Glyph(SoulColdIcons.Lock, size = IconSize.Toolbar, tint = SoulColdColors.TextSecondary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(SET_OUTSIDE_FIRST, DesktopType.emphasis, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            if (!actions.owner) Txt(ASK_OWNER_OUTSIDE, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
        }
        if (actions.owner) GlazeCapsule(null, OPEN_STATUS, { actions.openPage(dashboardStatusPage(server)) }, height = 34.dp)
    }
}

// One choice: its icon and word, filled in the accent with a check when
// chosen, outlined when not.
@Composable
private fun ReachOption(reach: LinkReach, icon: androidx.compose.ui.graphics.vector.ImageVector, chosen: Boolean, locked: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val motion = motionScale()
    val fill by animateColorAsState(if (chosen) SoulColdColors.Accent else Color.Transparent, soulcoldTween(motion, SoulColdDuration.Fill), label = "reach-fill")
    val ink by animateColorAsState(if (chosen) SoulColdColors.OnAccent else SoulColdColors.TextSecondary, soulcoldTween(motion, SoulColdDuration.Fill), label = "reach-ink")
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(ChoiceShape)
            .background(fill, ChoiceShape)
            .border(1.dp, if (chosen) Color.Transparent else CardEdge, ChoiceShape)
            .then(if (chosen) Modifier else Modifier.hoverLift(ChoiceShape))
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onPick)
            .testTag("reach-${reach.name}"),
    ) {
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Glyph(if (locked && !chosen) SoulColdIcons.Lock else icon, size = IconSize.Toolbar, tint = ink)
            // 15 sp, smaller only when there is no room, so the word is never cut.
            BasicText(
                reach.label,
                style = ChoiceType.copy(color = ink),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = ChoiceType.fontSize),
                modifier = Modifier.testTag("reach-${reach.name}-label"),
            )
        }
        // The check sits in the corner, taking no room from the word.
        if (chosen) Glyph(SoulColdIcons.Check, Modifier.align(Alignment.TopEnd).padding(6.dp), size = 12.dp, tint = ink, exact = true)
    }
}

// Two columns side by side, or one above the other when narrow; without a
// left column the right one takes the width.
@Composable
private fun Columns(left: (@Composable ColumnScope.() -> Unit)?, right: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (left != null && maxWidth >= 520.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.width(QrWellSide), verticalArrangement = Arrangement.spacedBy(8.dp), content = left)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), content = right)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (left != null) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), content = left)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = right)
            }
        }
    }
}

// The QR code: a white tile with a generous quiet edge, set in the glass.
@Composable
private fun QrWell(link: String, label: String, dim: Boolean, overlay: @Composable () -> Unit = {}) {
    val motion = motionScale()
    Box(
        Modifier.size(QrWellSide).background(CardFill, WellShape).border(1.dp, CardEdge, WellShape),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(link, animationSpec = soulcoldTween(motion, SoulColdDuration.Neutral), label = "qr") {
            QrImage(it, Modifier.alpha(if (dim) 0.12f else 1f), side = QrSide, label = label, quiet = 14.dp, corner = 14.dp)
        }
        overlay()
    }
}

@Composable
internal fun Label(text: String) = Txt(text, DesktopType.label, SoulColdColors.TextSecondary)

@Composable
internal fun Caption(text: String, center: Boolean = false) =
    Txt(text, DesktopType.meta, SoulColdColors.TextMuted, if (center) Modifier.fillMaxWidth() else Modifier, maxLines = 2, align = if (center) TextAlign.Center else null)

@Composable
internal fun Value(text: String, modifier: Modifier = Modifier) = Txt(text, Mono, SoulColdColors.TextPrimary, modifier)

// The link in a soft pill: its icon, the link to click in the accent (its
// middle left out, its telling end kept, all of it in the tooltip and the
// copy), and a copy button.
@Composable
internal fun LinkRow(url: String, copyName: String, copy: (String) -> Unit, open: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(CardFill, PillShape).border(1.dp, CardEdge, PillShape).padding(start = 14.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Glyph(SoulColdIcons.Link, size = IconSize.Table, tint = SoulColdColors.AccentHover)
        SoulColdTooltip(url, Modifier.weight(1f)) {
            Txt(
                shownLink(url, 52),
                DesktopType.meta.copy(fontWeight = FontWeight.Medium),
                SoulColdColors.AccentHover,
                Modifier
                    .pointerHoverIcon(PointerIcon.Hand)
                    .focusProperties { canFocus = false }
                    .clickable(role = Role.Button, onClickLabel = SoulColdStrings.t("family.desktop.open_the_link")) { open(url) }
                    .semantics { contentDescription = url },
                maxLines = 2,
            )
        }
        CopyButton(url, copyName, copy)
    }
}

@Composable
internal fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(CardFill, CardShape).border(1.dp, CardEdge, CardShape), content = content)
}

@Composable
internal fun CardRow(label: String, first: Boolean = false, tall: Boolean = false, value: @Composable RowScope.() -> Unit) {
    if (!first) Separator()
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (tall) 56.dp else 42.dp).padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(label, DesktopType.meta, SoulColdColors.TextMuted, Modifier.width(104.dp))
        value()
    }
}

// A copy button: the icon turns to a check, with "Copied" beside it, for two
// seconds.
@Composable
internal fun CopyButton(value: String, name: String, copy: (String) -> Unit) {
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_MS)
            copied = false
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (copied) {
            Txt(COPIED, DesktopType.label, SoulColdColors.SignalGreen)
            Announce(COPIED)
        }
        IconAction(
            if (copied) SoulColdIcons.Check else SoulColdIcons.Copy,
            name,
            {
                copy(value)
                copied = true
            },
            size = 34.dp,
            iconSize = IconSize.Toolbar,
            tint = if (copied) SoulColdColors.SignalGreen else SoulColdColors.TextPrimary,
        )
    }
}

@Composable
internal fun Problem(error: String, retry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(CardFill, CardShape).border(1.dp, CardEdge, CardShape).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Glyph(SoulColdIcons.Info, size = IconSize.Transport, tint = SoulColdColors.SignalOrange)
        Txt(error, DesktopType.body, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 2)
        GlazeCapsule(null, TRY_AGAIN, retry, height = 36.dp)
    }
}

@Composable
internal fun SkeletonBlock(width: Dp, height: Dp, corner: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .then(if (width == Dp.Unspecified) Modifier.fillMaxWidth() else Modifier.width(width))
            .height(height)
            .background(SoulColdColors.TextPrimary.copy(alpha = 0.06f), RoundedCornerShape(corner)),
    )
}

// The quiet action beside Done: a link in the accent.
@Composable
private fun LinkAction(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .alpha(if (enabled) 1f else 0.5f)
            .hoverLift(PillShape, clickable = enabled)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Glyph(icon, size = IconSize.Table, tint = SoulColdColors.AccentHover)
        Txt(text, SoulColdType.label, SoulColdColors.AccentHover, maxLines = 2)
    }
}

// Pinned under the part that scrolls, always in sight: a hairline, the
// quiet action, and the one primary Done in the accent.
@Composable
private fun Footer(done: FocusRequester, close: () -> Unit, start: @Composable RowScope.() -> Unit = {}) {
    Separator()
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 24.dp, top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f)) { Row(content = start) }
        AccentButton(SoulColdStrings.t("action.done"), close, Modifier.width(120.dp).focusRequester(done).testTag(CARD_DONE_TAG), size = ButtonSize.Medium, fill = SoulColdColors.Accent)
    }
}

internal fun copyText(text: String) {
    runCatching { DesktopServices.clipboard.put(text) }
}
