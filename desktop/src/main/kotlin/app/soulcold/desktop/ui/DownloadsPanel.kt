package app.soulcold.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.CutTxt
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.Glyph
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.topFade
import app.soulcold.design.SoulColdDuration
import app.soulcold.design.motionScale
import app.soulcold.design.soulcoldTween
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.PopupPadding
import app.soulcold.design.ProgressRing
import app.soulcold.design.RowHeight
import app.soulcold.design.Separator
import app.soulcold.design.SeparatorColor
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.design.scrollbar
import app.soulcold.desktop.AppState
import app.soulcold.desktop.downloads.DownloadsModel
import app.soulcold.desktop.downloads.DrawerView
import app.soulcold.desktop.library.Cover
import app.soulcold.subsonic.AcquisitionEvent
import app.soulcold.subsonic.FIND_OFF
import app.soulcold.subsonic.FIND_SEARCHING
import app.soulcold.subsonic.FindSourceState
import app.soulcold.subsonic.FoundCandidate
import app.soulcold.subsonic.FoundSongs
import app.soulcold.server.downloadsEmptyLine
import app.soulcold.ui.downloads.DownloadStep
import app.soulcold.ui.downloads.LOG_COPIES_SHOWN
import app.soulcold.ui.downloads.badgeFacts
import app.soulcold.ui.downloads.copyBadge
import app.soulcold.ui.downloads.isLosslessCopy
import app.soulcold.ui.downloads.rankWords
import app.soulcold.ui.downloads.stepOf
import app.soulcold.ui.downloads.DownloadRow
import app.soulcold.ui.downloads.FIND_DOWNLOADS
import app.soulcold.ui.downloads.FIND_PICK_WAIT
import app.soulcold.ui.downloads.KEEP_MINE
import app.soulcold.ui.downloads.PickQuestion
import app.soulcold.ui.downloads.REMOVE
import app.soulcold.ui.downloads.REMOVE_CANCEL
import app.soulcold.ui.downloads.keptTogether
import app.soulcold.ui.downloads.removeLabel
import app.soulcold.ui.downloads.removeWords
import app.soulcold.ui.downloads.vsYoursSpoken
import app.soulcold.ui.downloads.vsYoursTag
import app.soulcold.ui.downloads.takeLine
import app.soulcold.ui.downloads.replacingWords
import app.soulcold.ui.downloads.replacingRow
import app.soulcold.ui.downloads.compareLines
import app.soulcold.ui.downloads.replaceQuestion
import app.soulcold.ui.downloads.REPLACE_TITLE
import app.soulcold.ui.downloads.AskKind
import app.soulcold.ui.downloads.REPLACE_ANYWAY
import app.soulcold.ui.downloads.findReplaces
import app.soulcold.ui.family.MORE_BELOW
import kotlinx.coroutines.launch
import app.soulcold.ui.downloads.FIND_SONGS
import app.soulcold.ui.downloads.Keeping
import app.soulcold.ui.downloads.keepAnywayLabel
import app.soulcold.ui.downloads.logFindId
import app.soulcold.ui.downloads.waitsForYou
import app.soulcold.ui.downloads.LogMark
import app.soulcold.ui.downloads.RowPhase
import app.soulcold.ui.downloads.candidateTitle
import app.soulcold.ui.downloads.candidateVerdict
import app.soulcold.ui.downloads.canPick
import app.soulcold.ui.downloads.copyKey
import app.soulcold.ui.downloads.drawerSummary
import app.soulcold.ui.downloads.kindLabel
import app.soulcold.ui.downloads.logTime
import app.soulcold.ui.downloads.markOf
import app.soulcold.ui.downloads.ownedCopyText
import app.soulcold.ui.downloads.rowOf

// The downloads drawer, as the side panel's Downloads tab: every download
// the server is doing for this person or did lately, each opening to its
// log, and Find songs, where a song's search runs again and one copy is
// picked. Open, it is asked about every two seconds.
@Composable
fun DownloadsPanel(app: AppState, modifier: Modifier = Modifier) {
    val model = app.downloads
    if (model == null || model.supported == false) {
        Txt(
            "This server does not keep a log of its downloads. An SoulCold server from SoulColdber 2026 or later does.",
            DesktopType.body, SoulColdColors.TextMuted, modifier.padding(Space.Xl), maxLines = 4,
        )
        return
    }
    DisposableEffect(model) {
        model.open = true
        onDispose { model.open = false }
    }
    when (val view = model.view) {
        DrawerView.List -> DownloadList(app, model, modifier)
        is DrawerView.Log -> DownloadLog(app, model, view.key, modifier)
        is DrawerView.Find -> FindSongs(app, model, view, modifier)
    }
}

// The drawer's line at the top of the side panel: the way back from a log
// or Find songs, the view's name, and the view's actions.
@Composable
fun DownloadsHeading(app: AppState, modifier: Modifier = Modifier) {
    val model = app.downloads
    val view = model?.view?.takeIf { model.supported != false } ?: DrawerView.List
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.Xs)) {
        when (view) {
            DrawerView.List -> Unit
            is DrawerView.Log -> BackTo("Back to downloads") { model?.showList() }
            is DrawerView.Find -> BackTo(if (view.from != null) "Back to the log" else "Back to downloads") { view.from?.let { model?.showLog(it) } ?: model?.showList() }
        }
        val title = when (view) {
            DrawerView.List -> "Downloads"
            is DrawerView.Log -> "Download log"
            is DrawerView.Find -> FIND_SONGS
        }
        CutTxt(title, DesktopType.section, SoulColdColors.TextPrimary, Modifier.weight(1f).padding(vertical = Space.S))
        if (model == null) return@Row
        val rows by model.rows.collectAsState()
        when (view) {
            DrawerView.List -> if (rows.any { it.finished }) TextAction("Clear finished", { model.clear() })
            is DrawerView.Log -> {
                val log by model.log.collectAsState()
                val row = rows.firstOrNull { it.logKey == view.key } ?: log?.let { rowOf(it) }
                if (row?.finished == true) TextAction("Clear", { model.clear(row.key); model.showList() })
                row?.let(::logFindId)?.takeIf { app.outsideMusic.savesOutside }?.let { id ->
                    IconAction(SoulColdIcons.Search, FIND_SONGS, { model.find(id, row.title, view.key) }, size = ControlHeight.M, iconSize = IconSize.Toolbar, tint = SoulColdColors.TextSecondary)
                }
            }
            is DrawerView.Find -> {
                val found by model.found.collectAsState()
                val problem by model.findProblem.collectAsState()
                TextAction("Search again", model::searchAgain, enabled = !(found?.searching != false && problem == null), icon = SoulColdIcons.Search)
            }
        }
    }
}

// The way back on the drawer's line, its arrow pulled in to the line's edge.
@Composable
private fun BackTo(words: String, go: () -> Unit) {
    IconAction(SoulColdIcons.Back, words, go, Modifier.offset(x = -Space.S), size = ControlHeight.M, iconSize = IconSize.Toolbar, tint = SoulColdColors.TextSecondary)
}

// ---------------------------------------------------------------------------
// The list
// ---------------------------------------------------------------------------

@Composable
private fun DownloadList(app: AppState, model: DownloadsModel, modifier: Modifier) {
    val rows by model.rows.collectAsState()
    val loaded by model.loaded.collectAsState()
    val keeping by model.keeping.collectAsState()
    val removeErrors by model.removeErrors.collectAsState()
    Column(modifier) {
        Txt(drawerSummary(rows), DesktopType.meta, SoulColdColors.TextMuted, Modifier.fillMaxWidth().padding(start = Space.L, end = Space.S, top = Space.S))
        if (rows.isEmpty()) {
            Txt(if (loaded) downloadsEmptyLine(app.outsideMusic) else "Asking the server", DesktopType.body, SoulColdColors.TextMuted, Modifier.padding(Space.L), maxLines = 4)
            return
        }
        val saves = app.outsideMusic.savesOutside
        val list = rememberLazyListState()
        LazyColumn(Modifier.weight(1f).scrollbar(list), list, contentPadding = PaddingValues(start = Space.S, end = Space.S, top = Space.Xs, bottom = Space.Xl)) {
            items(rows, key = { it.key }) { row ->
                DownloadLine(
                    row,
                    // A higher quality copy still waiting its turn has no log yet.
                    onOpen = row.logKey?.let { key -> { model.showLog(key) } },
                    onFind = row.findId?.takeIf { saves }?.let { id -> { model.find(id, row.title, row.logKey) } },
                    onClear = { model.clear(row.key) },
                    keeping = row.logKey?.let { keeping[it] },
                    onKeep = { row.logKey?.let(model::keepAnyway) },
                    saves = saves,
                    removeError = removeErrors[row.key],
                    onRemove = { askToRemove(app, model, row) },
                )
            }
        }
    }
}

// One download: its cover, its names, the line saying where it is, and a
// ring while it runs, or the accent dot that says something needs you in
// the ring's place while it waits for the person. Hovered, a finished one offers to leave the list,
// and any can be looked for again. A held one the server offers to keep
// anyway has Keep anyway under its words, and one it offers to remove has
// Remove beside it, a step quieter, part of the row; the cover and the
// ring stay centered on the words alone, so nothing moves as it is sent or
// refused.
@Composable
private fun DownloadLine(
    row: DownloadRow,
    onOpen: (() -> Unit)?,
    onFind: (() -> Unit)?,
    onClear: () -> Unit,
    keeping: Keeping? = null,
    onKeep: () -> Unit = {},
    removeError: String? = null,
    onRemove: () -> Unit = {},
    // Whether the server saves songs found online; Keep anyway keeps one,
    // so it is left out while it does not.
    saves: Boolean = true,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val keep = keepAnywayLabel(row)?.takeIf { saves }
    val remove = removeLabel(row)
    Column(
        Modifier
            .fillMaxWidth()
            .hoverable(hover)
            .hoverLift(Corner.RowShape, clickable = onOpen != null)
            .clickable(enabled = onOpen != null, role = Role.Button) { onOpen?.invoke() }
            .semantics {
                contentDescription = "${row.title}, ${row.artist}"
                stateDescription = row.status
            }
            // The action line's own inset is the row's bottom edge.
            .padding(start = Space.S, end = Space.S, top = Space.S, bottom = if (keep != null || remove != null) 0.dp else Space.S),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Cover(row.coverArt, Modifier.size(LineCover), shape = Corner.ArtSShape, placeholder = SoulColdIcons.Songs, side = LineCover)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                    CutTxt(row.title, DesktopType.tableTitle, SoulColdColors.TextPrimary, Modifier.weight(1f, fill = false))
                    kindLabel(row.kind)?.let { KindMark(it) }
                }
                if (row.artist.isNotBlank()) Txt(row.artist, DesktopType.meta, SoulColdColors.TextSecondary)
                Txt(keptTogether(row.status), DesktopType.meta, if (row.phase == RowPhase.Failed) SoulColdColors.CautionWords else SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            }
            when {
                hovered && onFind != null && row.finished -> Row {
                    IconAction(SoulColdIcons.Search, FIND_SONGS, onFind, size = ControlHeight.S, iconSize = IconSize.Table, tint = SoulColdColors.TextSecondary)
                    IconAction(SoulColdIcons.Close, "Clear this one", onClear, size = ControlHeight.S, iconSize = IconSize.Table, tint = SoulColdColors.TextSecondary)
                }
                // Centered in the ring's box, so the column of marks stays lined up.
                waitsForYou(row) -> Box(Modifier.size(IconSize.Transport), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(FrameSize.NavMark).background(SoulColdColors.Accent, CircleShape))
                }
                !row.finished -> ProgressRing(row.fraction, size = IconSize.Transport)
                row.phase == RowPhase.Done -> Glyph(SoulColdIcons.Downloaded, size = IconSize.Table, tint = SoulColdColors.TextSecondary)
                else -> Glyph(SoulColdIcons.Info, size = IconSize.Table, tint = SoulColdColors.SignalOrange)
            }
        }
        if (keep != null || remove != null) DownloadActionsLine(keep, keeping, remove, removeError, onKeep, onRemove)
    }
}

// A download's own ways out, lined up with its row's words and set like the
// artist line above it: a held one's Keep anyway (`keep`, dimmed while it is
// sent) and, a step quieter beside it, Remove (`remove`), each with the
// server's words under them when it said no, wrapping where the row's words
// do, short of the ring. Its edge below is the rows' usual gap.
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DownloadActionsLine(
    keep: String?,
    keeping: Keeping?,
    remove: String?,
    removeError: String?,
    onKeep: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = LineCover + Space.L, end = IconSize.Transport + Space.L, top = Space.Xxs, bottom = Space.S - Space.Xxs)) {
        // The actions' own inset pulled back, so their words start where the
        // row's do. Their inset above and below is tight, so the words sit
        // closer under the row's than the next row does and the pill under
        // the pointer stays clear of the line above. Wrapped at large text,
        // the second line's inset overlaps the first's, so the two lines sit
        // as close as the row's own.
        FlowRow(
            Modifier.offset(x = -TextActionInset),
            verticalArrangement = Arrangement.spacedBy(-Space.Xs),
        ) {
            keep?.let { TextAction(it, onKeep, enabled = keeping?.sending != true, style = ActionWords, insetY = Space.Xs) }
            remove?.let { TextAction(it, onRemove, style = ActionWords, tint = SoulColdColors.TextMuted, insetY = Space.Xs) }
        }
        keeping?.error?.let { KeepRefusal(it, Modifier.padding(bottom = Space.S)) }
        removeError?.let { KeepRefusal(it, Modifier.padding(bottom = Space.S)) }
    }
}

// A log's control line: Keep anyway (`keep`) and, a step quieter beside it,
// Remove (`remove`), with the server's words right under it when Keep
// anyway was refused. The button's own inset below is kept, so the song
// keeps its gap.
@Composable
internal fun LogActionsLine(keep: String?, keepState: Keeping?, remove: String?, onKeep: () -> Unit, onRemove: () -> Unit) {
    Column(Modifier.trimTop(ControlLineLift)) {
        Row(Modifier.padding(start = Space.L - TextActionInset)) {
            keep?.let { TextAction(it, onKeep, enabled = keepState?.sending != true) }
            remove?.let { TextAction(it, onRemove, tint = SoulColdColors.TextMuted) }
        }
        keepState?.error?.let { KeepRefusal(it, Modifier.padding(start = Space.L, end = Space.L, bottom = TextActionInsetY)) }
    }
}

// The question before a download is removed, in a popup over the drawer:
// what it does in the words of removeWords, then Cancel, which has the
// keyboard first so Enter on its own never removes anything, and Remove lit
// in the destructive fill, both on one line. The words sit close under the
// title and the answers a step further down, all on the title's left edge.
// Escape or a click off the card is a no.
internal fun askToRemove(app: AppState, model: DownloadsModel, row: DownloadRow) {
    val words = removeWords(row)
    app.popups.showCentred(width = 420.dp, scrim = true) { close ->
        val cancel = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { cancel.requestFocus() }
        }
        DialogTitle(words.title, "")
        Txt(words.body, DesktopType.body, SoulColdColors.TextPrimary, Modifier.fillMaxWidth().padding(horizontal = Space.L), maxLines = Int.MAX_VALUE)
        Row(
            Modifier.fillMaxWidth().padding(start = Space.L, end = Space.L, top = Space.Xl + Space.Xs, bottom = Space.L),
            horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // An even pair, so the lit answer never reads as the lesser one.
            GlazeCapsule(null, REMOVE_CANCEL, close, Modifier.focusRequester(cancel).widthIn(min = AnswerWidth))
            AccentButton(REMOVE, {
                close()
                model.remove(row)
            }, Modifier.widthIn(min = AnswerWidth), size = ButtonSize.Medium, fill = SoulColdColors.DestructiveFill)
        }
    }
}

// The server's words when it would not keep a download anyway.
@Composable
private fun KeepRefusal(words: String, modifier: Modifier = Modifier) {
    Txt(
        keptTogether(words),
        DesktopType.meta,
        SoulColdColors.CautionWords,
        modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        maxLines = 2,
    )
}

// Lays out `by` shorter at the top, drawing the same that much higher.
private fun Modifier.trimTop(by: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val trim = by.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, placeable.height - trim) { placeable.place(0, -trim) }
}

// "Higher quality" or "Picked", small beside a title.
@Composable
private fun KindMark(text: String) {
    Txt(
        text.uppercase(),
        DesktopType.label,
        SoulColdColors.TextSecondary,
        Modifier.clip(RoundedCornerShape(Corner.ArtS)).background(Chip).padding(horizontal = Space.S, vertical = Space.Xxs),
    )
}

// ---------------------------------------------------------------------------
// One download's log
// ---------------------------------------------------------------------------

@Composable
private fun DownloadLog(app: AppState, model: DownloadsModel, key: String, modifier: Modifier) {
    val rows by model.rows.collectAsState()
    val log by model.log.collectAsState()
    val problem by model.logProblem.collectAsState()
    val keeping by model.keeping.collectAsState()
    // The list's row knows how an upgrade ended; the log's own row is the download.
    val row = rows.firstOrNull { it.logKey == key } ?: log?.let { rowOf(it) }
    // Offered while the log's own reading of the download says so.
    val keep = log?.let { keepAnywayLabel(rowOf(it)) }?.takeIf { app.outsideMusic.savesOutside }
    val keepState = keeping[key]
    val removable = log?.let { rowOf(it) }?.takeIf { removeLabel(it) != null }
    val events = log?.event.orEmpty()
    val running = row?.finished == false
    // Waiting for the person, its newest line is still.
    val busy = running && row?.let(::waitsForYou) != true
    val list = rememberLazyListState()
    // A running download opens on its newest step and keeps it in view; a
    // finished one opens at its start. Scrolling up lets go; back at the
    // end, or "Latest step", follows again.
    var follow by remember(key) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(key, row != null) { if (row != null && follow == null) follow = !row.finished }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && follow != null) follow = !list.canScrollForward
        }
    }
    // By the line's own place: the list has not laid the new lines out yet.
    LaunchedEffect(events.size, follow) {
        if (follow == true && events.isNotEmpty()) list.animateScrollToItem(events.lastIndex)
    }
    Column(modifier) {
        // The heading's line has no room for it beside the page's name, so
        // Keep anyway and Remove are the log's control line, under the
        // heading, with the server's words right under it when it said no.
        // Like the list's summary line it sits nearer the heading than the
        // song below it.
        if (keep != null || removable != null) {
            LogActionsLine(keep, keepState, removable?.let(::removeLabel), { model.keepAnyway(key) }) { removable?.let { askToRemove(app, model, it) } }
        }
        // The song and where it is stay put; only the steps scroll.
        if (row != null) LogHead(row, events, Modifier.padding(horizontal = Space.L).padding(top = if (keep != null || removable != null) Space.L else 0.dp))
        problem?.let { Txt(it, DesktopType.meta, SoulColdColors.CautionWords, Modifier.padding(horizontal = Space.L, vertical = Space.S), maxLines = 2) }
        Separator(Modifier.padding(top = Space.L))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize().topFade(Space.Xl).scrollbar(list), state = list, contentPadding = PaddingValues(start = Space.L, end = Space.L, top = Space.L, bottom = Space.Xl)) {
                if (log == null && problem == null) item(key = "wait") { ProgressRing(null, size = IconSize.Transport) }
                itemsIndexed(events, key = { index, _ -> index }) { index, line ->
                    LogLine(line, last = index == events.lastIndex, live = busy && index == events.lastIndex)
                }
            }
            if (follow == false && running && list.canScrollForward) {
                GlazeCapsule(SoulColdIcons.Downloading, "Latest step", { follow = true }, Modifier.align(Alignment.BottomCenter).padding(bottom = Space.L))
            }
        }
    }
}

// The song, the steps it walks with the one it is on, and the copy being
// fetched.
@Composable
private fun LogHead(row: DownloadRow, events: List<AcquisitionEvent>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = Space.S), verticalArrangement = Arrangement.spacedBy(Space.L)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Cover(row.coverArt, Modifier.size(HeadCover), shape = Corner.ArtMShape, placeholder = SoulColdIcons.Songs, side = HeadCover)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
                Txt(row.title, DesktopType.emphasis, maxLines = 2)
                val by = listOfNotNull(row.artist.takeIf(String::isNotBlank), row.album?.takeIf(String::isNotBlank))
                if (by.isNotEmpty()) Txt(by.joinToString(" · "), DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 2)
            }
        }
        Steps(row, stepOf(row, events))
        Column(verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Txt(row.status, DesktopType.table, if (row.phase == RowPhase.Failed) SoulColdColors.CautionWords else SoulColdColors.TextPrimary, maxLines = 3)
            val facts = listOfNotNull(row.quality, row.source, kindLabel(row.kind))
            if (facts.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(Space.Xs)) { facts.forEach { Tag(it) } }
        }
    }
}

// The four steps as a strip: done ones filled, the one it is on filling
// with the file while it downloads (breathing while nobody can tell how
// far, still while it waits for the person), and the ones still to come
// faint.
@Composable
private fun Steps(row: DownloadRow, at: Int) {
    val failed = row.phase == RowPhase.Failed
    val pulse = if (row.finished || row.fraction != null || waitsForYou(row)) 1f else rememberPulse()
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = if (at >= DownloadStep.entries.size) "Every step done" else "Step ${at + 1} of ${DownloadStep.entries.size}, ${DownloadStep.entries[at].label}"
        },
        horizontalArrangement = Arrangement.spacedBy(Space.Xs),
    ) {
        DownloadStep.entries.forEach { step ->
            val index = step.ordinal
            val target = when {
                index < at -> 1f
                index > at -> 0f
                failed -> 1f
                row.phase == RowPhase.Downloading -> row.fraction ?: 0.5f
                else -> 0.5f
            }
            val fill = when {
                failed && index == at -> SoulColdColors.SignalOrange
                row.phase == RowPhase.Done -> SoulColdColors.SignalGreen
                else -> SoulColdColors.TextPrimary
            }
            val shown by animateFloatAsState(target, soulcoldTween(motionScale(), SoulColdDuration.Neutral), label = "step")
            val alpha = if (index == at && !row.finished) pulse else 1f
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
                val track = SoulColdColors.TextPrimary.copy(alpha = 0.14f)
                Canvas(Modifier.fillMaxWidth().height(StepLine)) {
                    val round = CornerRadius(size.height / 2)
                    drawRoundRect(track, cornerRadius = round)
                    if (shown > 0f) drawRoundRect(fill.copy(alpha = alpha), size = Size(size.width * shown, size.height), cornerRadius = round)
                }
                Txt(
                    step.label,
                    DesktopType.meta,
                    when {
                        failed && index == at -> SoulColdColors.SignalOrange
                        index == at && !row.finished -> SoulColdColors.TextPrimary
                        index < at || row.phase == RowPhase.Done -> SoulColdColors.TextSecondary
                        else -> SoulColdColors.TextMuted
                    },
                )
            }
        }
    }
}

// A slow breath, for the step whose end nobody can tell yet.
@Composable
private fun rememberPulse(): Float {
    if (motionScale().distance == 0f) return 1f
    val pulse = rememberInfiniteTransition(label = "pulse")
    val alpha by pulse.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha")
    return alpha
}

// A small fact in a soft capsule: "FLAC 16-bit 44.1 kHz", "Soulseek".
@Composable
private fun Tag(text: String) {
    Txt(text, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.clip(RoundedCornerShape(Corner.ArtS)).background(Chip).padding(horizontal = Space.S, vertical = Space.Xxs))
}

// One line of the log: its mark on the thread that joins the lines, the
// words with their time, and the copies a search offered when it is about
// them. The newest line of a running download turns while it waits.
@Composable
private fun LogLine(line: AcquisitionEvent, last: Boolean, live: Boolean) {
    val mark = markOf(line.logKind)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.M)) {
        Column(Modifier.width(MarkSize).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(MarkSize).clip(CircleShape).background(if (live) LiveFill else markFill(mark)), contentAlignment = Alignment.Center) {
                if (live && mark != LogMark.Done && mark != LogMark.Failed) {
                    ProgressRing(null, size = IconSize.Inline)
                } else {
                    Glyph(markIcon(mark), size = IconSize.Inline - Space.Xxs, tint = markTint(mark), exact = true)
                }
            }
            if (!last) Box(Modifier.width(FrameSize.Hairline).weight(1f).background(SeparatorColor))
        }
        Column(Modifier.weight(1f).padding(bottom = Space.L), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Row(verticalAlignment = Alignment.Top) {
                Txt(
                    line.text,
                    if (live) DesktopType.tableTitle else DesktopType.table,
                    if (mark == LogMark.Failed) SoulColdColors.CautionWords else SoulColdColors.TextPrimary,
                    Modifier.weight(1f).padding(top = Space.Xxs),
                    maxLines = 3,
                )
                Txt(logTime(line.at), DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(start = Space.S, top = Space.Xxs))
            }
            line.detail?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 4) }
            if (line.candidate.isNotEmpty()) Copies(line.candidate)
        }
    }
}

// The copies a search offered, on one soft card: the first few, then the
// rest on asking.
@Composable
private fun Copies(copies: List<FoundCandidate>) {
    var all by remember(copies) { mutableStateOf(false) }
    val shown = if (all) copies else copies.take(LOG_COPIES_SHOWN)
    Column(Modifier.fillMaxWidth().padding(top = Space.S).clip(Corner.ControlShape).background(Card).padding(vertical = Space.Xxs)) {
        shown.forEachIndexed { index, copy ->
            if (index > 0) Separator(Modifier.padding(horizontal = Space.M))
            CopyLine(copy, compact = true)
        }
        if (copies.size > LOG_COPIES_SHOWN) {
            TextAction(if (all) "Show fewer" else "Show all ${copies.size}", { all = !all }, Modifier.padding(start = Space.Xs, bottom = Space.Xxs))
        }
    }
}

private fun markIcon(mark: LogMark): ImageVector = when (mark) {
    LogMark.Queued -> SoulColdIcons.History
    LogMark.Search -> SoulColdIcons.Search
    LogMark.Found -> SoulColdIcons.Songs
    LogMark.Try -> SoulColdIcons.Download
    LogMark.Transfer -> SoulColdIcons.Downloading
    LogMark.Check -> SoulColdIcons.Check
    LogMark.Tags -> SoulColdIcons.Rename
    LogMark.Cover -> SoulColdIcons.Album
    LogMark.Lyrics -> SoulColdIcons.Lyrics
    LogMark.Library -> SoulColdIcons.Library
    LogMark.Done -> SoulColdIcons.Downloaded
    LogMark.Failed -> SoulColdIcons.Close
    LogMark.Note -> SoulColdIcons.Info
}

@Composable
private fun markTint(mark: LogMark): Color = when (mark) {
    LogMark.Done -> SoulColdColors.SignalGreen
    LogMark.Failed -> SoulColdColors.SignalOrange
    else -> SoulColdColors.TextSecondary
}

@Composable
private fun markFill(mark: LogMark): Color = when (mark) {
    LogMark.Done -> SoulColdColors.SignalGreen.copy(alpha = 0.16f)
    LogMark.Failed -> SoulColdColors.SignalOrange.copy(alpha = 0.16f)
    else -> Chip
}

// ---------------------------------------------------------------------------
// Find songs
// ---------------------------------------------------------------------------

@Composable
private fun FindSongs(app: AppState, model: DownloadsModel, view: DrawerView.Find, modifier: Modifier) {
    val found by model.found.collectAsState()
    val problem by model.findProblem.collectAsState()
    val picked by model.picked.collectAsState()
    val question by model.question.collectAsState()
    val replacing by model.replacing.collectAsState()
    val rows by model.rows.collectAsState()
    val searching = found?.searching != false && problem == null
    val list = rememberLazyListState()
    // The server's answer to a library song's pick, as a dialog: the usual
    // question for a better copy, or the replace anyway one.
    LaunchedEffect(question) {
        val asked = question ?: return@LaunchedEffect
        val title = asked.title.ifBlank { view.title }
        when (asked.kind) {
            AskKind.Ready -> askReplaceIt(app, title, asked.copy, model.asksFirst, { model.question.value == asked }, model::replaceAnyway) { model.keepMine(asked) }
            AskKind.Confirm -> askReplaceAnyway(app, model, asked, title)
        }
    }
    LazyColumn(modifier.scrollbar(list), list, contentPadding = PaddingValues(start = Space.L, end = Space.L, top = Space.S, bottom = Space.Xl)) {
        item(key = "head") { FindHead(view, found, model.asksFirst) }
        found?.source?.let { sources -> item(key = "sources") { Sources(sources) } }
        problem?.let { item(key = "problem") { Txt(it, DesktopType.meta, SoulColdColors.CautionWords, Modifier.padding(vertical = Space.S), maxLines = 3) } }
        found?.error?.let { item(key = "error") { Txt(it, DesktopType.meta, SoulColdColors.CautionWords, Modifier.padding(vertical = Space.S), maxLines = 3) } }
        picked?.takeIf { !it.queued }?.detail?.let { item(key = "picked") { Txt(it, DesktopType.meta, SoulColdColors.CautionWords, Modifier.padding(vertical = Space.S), maxLines = 3) } }
        item(key = "rule") { Separator(Modifier.padding(vertical = Space.M)) }
        // The library's copy looks like another take: said over the copies.
        takeLine(found?.song?.take)?.let { line ->
            item(key = "take") {
                Row(Modifier.fillMaxWidth().padding(bottom = Space.S), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                    Glyph(SoulColdIcons.Info, size = IconSize.Inline, tint = SoulColdColors.TextSecondary)
                    Txt(line, DesktopType.meta, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = Int.MAX_VALUE)
                }
            }
        }
        val copies = found?.candidate.orEmpty()
        if (copies.isEmpty() && !searching) item(key = "none") { Txt("Nothing found on your sources.", DesktopType.body, SoulColdColors.TextMuted) }
        // The list still grows while sources answer, so a copy is picked
        // only once it is done.
        if (copies.isNotEmpty() && found?.searching == true) item(key = "wait") { Txt(FIND_PICK_WAIT, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(bottom = Space.S)) }
        val shown = found
        // While a copy replaces the library's, its row says how far it is,
        // and no other copy of the song can be picked.
        val busy = shown?.song?.libraryId?.let { it in replacing } == true
        items(copies, key = ::copyKey) { copy ->
            val mine = replacing.values.firstOrNull { it.search == shown?.id && it.copyKey == copyKey(copy) }
            CopyLine(
                copy,
                compact = false,
                onPick = if (shown != null && !busy && canPick(shown, copy)) ({ pickCopy(app, model, shown, copy) }) else null,
                replacing = mine?.let { replacingRow(it, rows) },
                replacingNow = mine != null,
            )
        }
    }
}

// The song looked for, the library's copy of it, and what picking does.
@Composable
private fun FindHead(view: DrawerView.Find, found: FoundSongs?, asksFirst: Boolean) {
    val song = found?.song
    Row(Modifier.fillMaxWidth().padding(top = Space.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
        Cover(song?.coverArt ?: view.id, Modifier.size(HeadCover), shape = Corner.ArtMShape, placeholder = SoulColdIcons.Songs, side = HeadCover)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Txt(song?.title?.takeIf(String::isNotBlank) ?: view.title, DesktopType.emphasis, maxLines = Int.MAX_VALUE)
            song?.artist?.takeIf(String::isNotBlank)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextSecondary) }
            song?.album?.takeIf(String::isNotBlank)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted) }
        }
    }
    if (song != null) {
        Column(Modifier.fillMaxWidth().padding(top = Space.M), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            ownedCopyText(song.quality, song.size)?.let { Txt(it, DesktopType.table, SoulColdColors.TextPrimary) }
            Txt(if (song.libraryId != null) findReplaces(asksFirst) else FIND_DOWNLOADS, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 3)
        }
    }
}

// Each source and how its look is going, as pills on a line that wraps:
// its mark, its name, and a quiet word on how it went (why it could not
// search, when it could not).
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sources(sources: List<FindSourceState>) {
    FlowRow(
        Modifier.fillMaxWidth().padding(top = Space.M),
        horizontalArrangement = Arrangement.spacedBy(Space.S),
        verticalArrangement = Arrangement.spacedBy(Space.S),
    ) {
        sources.forEach { source ->
            val words = when (source.state) {
                FIND_SEARCHING -> "Searching"
                else -> source.text ?: if (source.state == "failed") "Could not search" else "Done"
            }
            Row(
                Modifier
                    .height(ControlHeight.S)
                    .clip(CircleShape)
                    .background(Chip)
                    .semantics(mergeDescendants = true) { contentDescription = "${source.name}: $words" }
                    .padding(horizontal = Space.L),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.S),
            ) {
                when (source.state) {
                    FIND_SEARCHING -> ProgressRing(null, size = IconSize.Inline)
                    FIND_OFF -> Glyph(SoulColdIcons.Close, size = IconSize.Inline, tint = SoulColdColors.TextMuted)
                    "failed" -> Glyph(SoulColdIcons.Info, size = IconSize.Inline, tint = SoulColdColors.SignalOrange)
                    else -> Glyph(SoulColdIcons.Check, size = IconSize.Inline, tint = SoulColdColors.TextSecondary)
                }
                Txt(source.name, DesktopType.meta, if (source.state == FIND_OFF) SoulColdColors.TextMuted else SoulColdColors.TextSecondary)
                CutTxt(words, DesktopType.meta, SoulColdColors.TextMuted, Modifier.widthIn(max = SourceWordsMax))
            }
        }
    }
}

// The widest a source's word on its pill grows; a longer reason shortens,
// whole in its tooltip.
private val SourceWordsMax = 180.dp

// One copy: its kind on a badge, its title, the folder or album it sits
// in, its facts, and whether SoulCold would take it. On Find songs it can be
// picked; the song's cover is drawn once, over the list.
@Composable
private fun CopyLine(copy: FoundCandidate, compact: Boolean, onPick: (() -> Unit)? = null, replacing: DownloadRow? = null, replacingNow: Boolean = false) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .hoverable(hover)
            .then(if (onPick != null) Modifier.hoverLift(Corner.RowShape, clickable = false) else Modifier)
            .padding(vertical = Space.S, horizontal = if (compact) Space.M else Space.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) Space.M else Space.L),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                copyBadge(copy)?.let { Badge(it, lossless = isLosslessCopy(copy)) }
                vsYoursTag(copy)?.let { VsYours(it, vsYoursSpoken(copy).orEmpty()) }
                CutTxt(candidateTitle(copy), if (compact) DesktopType.table else DesktopType.tableTitle, SoulColdColors.TextPrimary, Modifier.weight(1f, fill = false))
            }
            val where = listOfNotNull(copy.album?.takeIf(String::isNotBlank) ?: copy.folder, copy.file?.takeIf { copy.title != null && !compact })
            if (where.isNotEmpty()) CutTxt(where.joinToString(" · "), DesktopType.meta, SoulColdColors.TextMuted)
            Txt(badgeFacts(copy).joinToString(" · "), DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 2)
            // SoulCold's order for a copy it would try; why not, for one it would pass over.
            val verdict = copy.rank?.let(::rankWords) ?: copy.note?.let { candidateVerdict(copy) }
            verdict?.let { Txt(it, DesktopType.meta, if (copy.rank == 1) SoulColdColors.TextPrimary else SoulColdColors.TextMuted, maxLines = 2) }
            if (replacingNow) {
                Row(
                    Modifier.padding(top = Space.Xxs).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.S),
                ) {
                    ProgressRing(replacing?.fraction, size = IconSize.Inline)
                    Txt(replacingWords(replacing), DesktopType.meta, SoulColdColors.TextPrimary)
                }
            }
        }
        if (onPick != null) {
            IconAction(SoulColdIcons.Download, "Get this copy", onPick, size = ControlHeight.M, iconSize = IconSize.Toolbar, active = hovered, tint = if (hovered) SoulColdColors.TextPrimary else SoulColdColors.TextSecondary)
        }
    }
}

// A copy's kind, small and boxed: "FLAC" a little brighter than "MP3".
@Composable
private fun Badge(text: String, lossless: Boolean) {
    Txt(
        text,
        DesktopType.label,
        if (lossless) SoulColdColors.TextPrimary else SoulColdColors.TextSecondary,
        Modifier.clip(RoundedCornerShape(Corner.ArtS)).background(if (lossless) LosslessChip else Chip).padding(horizontal = Space.S, vertical = Space.None),
    )
}

// How a copy stands against the library's: a quiet outlined word beside
// its kind, read out in full.
@Composable
private fun VsYours(text: String, spoken: String) {
    Txt(
        text,
        DesktopType.label,
        SoulColdColors.TextSecondary,
        Modifier
            .clip(RoundedCornerShape(Corner.ArtS))
            .border(1.dp, SeparatorColor, RoundedCornerShape(Corner.ArtS))
            .padding(horizontal = Space.S, vertical = Space.None)
            .semantics { contentDescription = spoken },
    )
}

// Picks a copy from the search `found`. A server that asks first is asked
// at once, and its answer says which question follows, if any. On an older
// server, replacing a library song's copy is asked here first; a song not
// in the library is simply fetched.
private fun pickCopy(app: AppState, model: DownloadsModel, found: FoundSongs, copy: FoundCandidate) {
    if (found.song.libraryId == null || model.asksFirst) {
        model.pick(found.id, copy)
        return
    }
    askReplaceIt(app, found.song.title, copy, asksFirst = false, { model.found.value?.id == found.id }, { model.pick(found.id, copy) }) {}
}

// The usual question before a better copy replaces the library's. It goes
// away by itself once `still` turns false (another search, or the question
// answered elsewhere); Escape or a click off it is a no.
private fun askReplaceIt(
    app: AppState,
    title: String,
    copy: FoundCandidate,
    asksFirst: Boolean,
    still: () -> Boolean,
    yes: () -> Unit,
    no: () -> Unit,
) {
    app.popups.showCentred(width = 420.dp, scrim = true) { close ->
        val gone by remember { derivedStateOf { !still() } }
        LaunchedEffect(gone) { if (gone) close() }
        var answered by remember { mutableStateOf(false) }
        DisposableEffect(Unit) { onDispose { if (!answered) no() } }
        DialogTitle(REPLACE_TITLE, title)
        PopupPadding {
            Txt("${replaceQuestion(copy)} ${findReplaces(asksFirst)}", DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, "Cancel", close)
                GlazeCapsule(SoulColdIcons.Lossless, "Replace it", {
                    answered = true
                    yes()
                    close()
                }, lit = true)
            }
        }
    }
}

// A dialog's question and, under it, the song it is about, in full.
@Composable
private fun DialogTitle(question: String, song: String) {
    Column(
        Modifier.fillMaxWidth().padding(start = Space.L, end = Space.L, top = Space.M, bottom = Space.S),
        verticalArrangement = Arrangement.spacedBy(Space.Xxs),
    ) {
        Txt(question, DesktopType.section, SoulColdColors.TextPrimary, Modifier.semantics { heading() }, maxLines = Int.MAX_VALUE)
        if (song.isNotBlank()) Txt(song, DesktopType.body, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
    }
}

// The question before a copy that needs the person's word replaces the
// library's: the two copies side by side, then the server's sentence word
// for word. "Keep mine" has the keyboard first, so Enter on its own never
// replaces anything; Tab reaches "Replace anyway". "Keep mine", Escape or
// a click off the card sends nothing. The buttons stay in place under
// words that scroll, should they ever not fit. It goes away by itself once
// the question does (the search replaced, or the drawer closed).
private fun askReplaceAnyway(app: AppState, model: DownloadsModel, asked: PickQuestion, title: String) {
    app.popups.showCentred(width = 440.dp, scrim = true, scrollsItself = true) { close ->
        val now by model.question.collectAsState()
        LaunchedEffect(now) { if (now != asked) close() }
        var answered by remember { mutableStateOf(false) }
        DisposableEffect(Unit) { onDispose { if (!answered) model.keepMine(asked) } }
        val keep = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { keep.requestFocus() }
        }
        DialogTitle(REPLACE_TITLE, title)
        val scroll = rememberScrollState()
        Box(Modifier.weight(1f, fill = false)) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = Space.L, vertical = Space.Xs),
                verticalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                val lines = compareLines(asked.compare)
                if (lines.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.ArtS)).background(Card).padding(Space.M).semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(Space.Xxs),
                    ) {
                        lines.forEachIndexed { index, line ->
                            Txt(line, DesktopType.body, if (index == 0) SoulColdColors.TextSecondary else SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
                        }
                    }
                }
                Txt(asked.words, DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            }
            MoreBelow(scroll, Modifier.align(Alignment.BottomCenter))
        }
        Row(
            Modifier.fillMaxWidth().padding(start = Space.L, end = Space.L, top = Space.M, bottom = Space.S),
            horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlazeCapsule(null, KEEP_MINE, close, Modifier.focusRequester(keep))
            AccentButton(REPLACE_ANYWAY, {
                answered = true
                model.replaceAnyway()
                close()
            }, size = ButtonSize.Medium, fill = SoulColdColors.Accent)
        }
    }
}

// A soft fade at the bottom of words that scroll, with a "More below"
// button that scrolls to their end; gone once the end shows.
@Composable
private fun MoreBelow(scroll: ScrollState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val motion = motionScale()
    AnimatedVisibility(scroll.canScrollForward, modifier, enter = fadeIn(soulcoldTween(motion, SoulColdDuration.Card)), exit = fadeOut(soulcoldTween(motion, SoulColdDuration.Card))) {
        Box(
            Modifier.fillMaxWidth().height(48.dp).background(Brush.verticalGradient(listOf(Color.Transparent, MoreBelowFade))),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Row(
                Modifier
                    .padding(bottom = Space.Xs)
                    .background(SoulColdColors.AccentSelected, PillShape)
                    .border(1.dp, SeparatorColor, PillShape)
                    .clickable(role = Role.Button, onClickLabel = MORE_BELOW) { scope.launch { scroll.animateScrollTo(scroll.maxValue) } }
                    .padding(horizontal = Space.M, vertical = Space.Xxs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Xs),
            ) {
                Txt(MORE_BELOW, DesktopType.label, SoulColdColors.TextPrimary)
                Glyph(SoulColdIcons.Collapse, size = IconSize.Inline)
            }
        }
    }
}

private val PillShape = RoundedCornerShape(50)
private val MoreBelowFade: Color @Composable @ReadOnlyComposable get() = SoulColdColors.Background.copy(alpha = 0.94f)
private val LineCover = RowHeight.Regular
private val HeadCover = FrameSize.PlayerCover + Space.Xs

// How far a TextAction's words sit inside its edge, beside and below.
private val TextActionInset = 12.dp
private val TextActionInsetY = 8.dp

// A question's answer at its narrowest.
private val AnswerWidth = 112.dp

// The action line's words: the row's meta size at a control's weight, so they
// read as buttons, not as one more line about the download.
private val ActionWords = DesktopType.meta.copy(fontWeight = FontWeight.SemiBold)

// How far a log's control line is drawn up into its action's own inset,
// toward the heading.
private val ControlLineLift = Space.Xs

private val MarkSize = IconSize.Transport + Space.Xxs
private val StepLine = Space.Xs
private val Chip: Color @Composable @ReadOnlyComposable get() = SoulColdColors.TextPrimary.copy(alpha = 0.08f)
private val LosslessChip: Color @Composable @ReadOnlyComposable get() = SoulColdColors.TextPrimary.copy(alpha = 0.16f)
private val Card: Color @Composable @ReadOnlyComposable get() = SoulColdColors.TextPrimary.copy(alpha = 0.05f)
private val LiveFill: Color @Composable @ReadOnlyComposable get() = SoulColdColors.TextPrimary.copy(alpha = 0.14f)
