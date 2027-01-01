package app.soulcold.desktop.ui

import androidx.compose.ui.unit.dp
import app.soulcold.design.LocalReduceMotion
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.awtRole
import javax.accessibility.AccessibleRole
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.soulcold.design.LocalFocusVisibility
import app.soulcold.design.scrollbar
import app.soulcold.design.LocalKeyboardHere
import app.soulcold.design.LocalTabStops
import app.soulcold.design.FocusRingColor
import app.soulcold.design.drawFocusRing
import app.soulcold.design.menuKey
import app.soulcold.design.tabStop
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.CutTxt
import app.soulcold.catalog.isExplicit
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.FloatingGlaze
import app.soulcold.design.Glaze
import app.soulcold.design.GlazeLight
import app.soulcold.design.GlazeSelected
import app.soulcold.design.Glyph
import app.soulcold.design.HoverFill
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.MenuFilm
import app.soulcold.design.MenuFrost
import app.soulcold.design.MenuRow
import app.soulcold.design.MenuSeparator
import app.soulcold.design.MenuShape
import app.soulcold.design.MenuTitle
import app.soulcold.design.NowPlayingBars
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.SoulColdType
import app.soulcold.design.RowHeight
import app.soulcold.design.Separator
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.desktop.AppState
import app.soulcold.desktop.library.AllColumns
import app.soulcold.desktop.library.ColumnGap
import app.soulcold.desktop.library.Cover
import app.soulcold.desktop.library.RowEnd
import app.soulcold.desktop.library.SongColumn
import app.soulcold.desktop.library.TableRow
import app.soulcold.desktop.library.TableSelection
import app.soulcold.desktop.library.chosenColumns
import app.soulcold.desktop.library.columnWidths
import app.soulcold.desktop.library.clicking
import app.soulcold.desktop.library.fitColumns
import app.soulcold.desktop.library.lengthText
import app.soulcold.desktop.library.moved
import app.soulcold.desktop.library.rowsOf
import app.soulcold.desktop.library.sizeText
import app.soulcold.desktop.library.specOf
import app.soulcold.desktop.library.typeAhead
import app.soulcold.desktop.library.widthOf
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.player.PlayFormat
import app.soulcold.desktop.player.formatLabel
import app.soulcold.desktop.player.libraryFormat
import app.soulcold.desktop.ratingOf
import app.soulcold.desktop.removeFromPlaylist
import app.soulcold.desktop.removeFromQueue
import app.soulcold.desktop.settings.TablePrefs
import app.soulcold.server.serverTime
import app.soulcold.sort.SortOrder
import app.soulcold.subsonic.Song
import app.soulcold.subsonic.Upgrade
import app.soulcold.subsonic.UpgradeStage
import app.soulcold.design.ProgressRing
import app.soulcold.ui.upgrade.waitingWords
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// How long two clicks may be apart to count as a double click, and how
// long typed letters keep adding to what is being looked for.
internal const val DOUBLE_CLICK_MS = 400L
private const val TYPE_AHEAD_MS = 1_000L

private val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())

fun dateText(serverDate: String?): String = serverTime(serverDate)?.let { dates.format(Instant.ofEpochMilli(it)) }.orEmpty()

// How tall a row is at each density, from Settings or the columns menu.
fun rowHeightFor(density: String): Dp = when (density) {
    "compact" -> RowHeight.Compact
    "roomy" -> RowHeight.Roomy
    else -> RowHeight.Regular
}

// A table of songs, the desktop way, used by every song list: columns the
// listener chooses, orders and widens (kept per table under `id`), a
// heading that stays in view and sorts, rows picked with Ctrl and Shift or
// the keyboard, a double click or Enter to play, a right click for the
// song menu on everything picked, a play button and a More button under
// the pointer, and a small bar of actions while several rows are picked.
// `columns` is the table's own choice. `header` goes above the table in the
// same scrolling list, for the page's heading; `footer` below it.
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SongTable(
    app: AppState,
    songs: List<Song>,
    columns: List<SongColumn>,
    state: LazyListState,
    modifier: Modifier = Modifier,
    id: String = "songs",
    order: SortOrder? = null,
    onSort: ((SortOrder) -> Unit)? = null,
    // Whether rows may show covers (at the roomy height); an album's own
    // table need not.
    covers: Boolean = true,
    number: (Int, Song) -> String = { index, _ -> "${index + 1}" },
    // A heading above a row, like a disc's name on an album, and a line
    // under it.
    groupTitle: (Int) -> String? = { null },
    groupDetail: (Int) -> String? = { null },
    padding: PaddingValues = pagePadding(LocalBottomRoom.current),
    // Where picked rows live, for the menu's removals and the Delete key:
    // a playlist says which of its places they are.
    place: (List<TableRow>) -> SongPlace = { SongPlace.Library },
    // What the rows do with songs dropped on them, if anything.
    rowDrop: RowDrop? = null,
    // A first group of the page's own rows in the song menu, for the songs
    // picked, or null for none.
    menuExtra: ((List<Song>, () -> Unit) -> (@Composable ColumnScope.() -> Unit)?)? = null,
    empty: @Composable () -> Unit = {},
    // Whether every row says if its song is in the library even before any
    // song outside it is listed, for a list that songs found online join
    // later, so its columns do not move when they do.
    marksAlways: Boolean = false,
    // A line among the rows, on their columns, and rows that hold the places
    // of songs still to come.
    note: TableNote? = null,
    // Places among the rows held for songs still on their way, by track number.
    held: HeldPlaces? = null,
    footer: LazyListScope.() -> Unit = {},
    header: LazyListScope.() -> Unit = {},
) {
    val settings by app.settings.state.collectAsState()
    val prefs = settings.tables[id]
    val chosen = remember(prefs, columns) { chosenColumns(prefs, columns) }
    val rows = remember(songs) { rowsOf(songs) }
    val keys = remember(rows) { rows.map(TableRow::key) }
    val selection = remember(id) { TableSelection() }
    LaunchedEffect(keys) { selection.keepOnly(keys.toHashSet()) }
    // Only the playing song's id, so the rows redraw when it changes and
    // not on every word from the player.
    val currentId by remember(app.player) { app.player.state.map { it.current?.song?.id }.distinctUntilChanged() }
        .collectAsState(app.player.state.value.current?.song?.id)
    // Whether it is sounding, for the playing row's bars to move or rest.
    val sounding by remember(app.player) { app.player.state.map { it.playing }.distinctUntilChanged() }
        .collectAsState(app.player.state.value.playing)
    val focus = remember { FocusRequester() }
    val lists = LocalListFocus.current
    var hasFocus by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { if (hasFocus) lists.active = false } }
    val scope = rememberCoroutineScope()
    val typed = remember { TypedLetters() }
    val clicks = remember { LastClick() }
    // Widths while a column's edge is dragged, before they are saved.
    val dragging = remember(id) { mutableStateMapOf<SongColumn, Dp>() }
    val rowHeight = rowHeightFor(settings.density)
    val showCovers = covers && settings.density == "roomy"
    val pointer = LocalPointer.current
    val drag = LocalDrag.current
    // Songs found online, not in the library. A list that has any says, on
    // every row, which songs are in the library and which are not.
    val outside = rememberOutside(app, songs)
    val marks = marksAlways || outside.isNotEmpty()

    fun picked(): List<Song> = selection.of(rows).map(TableRow::song)
    fun playFrom(key: String) {
        val at = rows.indexOfFirst { it.key == key }
        if (at >= 0) app.play(songs, at)
    }
    fun openMenu(at: IntOffset) {
        // From the keyboard with nothing picked: the row it is on.
        if (selection.picked.isEmpty()) selection.focus?.let(selection::pickForMenu)
        val rowsPicked = selection.of(rows).ifEmpty { return }
        val where = place(rowsPicked)
        val picked = rowsPicked.map(TableRow::song)
        app.popups.showAt(at) { close -> SongMenu(app, picked, close, outside = picked.any { it.id in outside }, place = where, extra = menuExtra?.invoke(picked, close)) }
    }
    // Delete takes the picked rows out of the playlist or the queue they
    // are in; in the library it does nothing.
    fun removePicked(): Boolean {
        val rowsPicked = selection.of(rows).ifEmpty { return false }
        when (val where = place(rowsPicked)) {
            is SongPlace.Playlist -> {
                val playlist = app.playlists.firstOrNull { it.id == where.id } ?: return false
                if (!app.access(playlist).remove) return false
                app.removeFromPlaylist(where.id, where.positions)
            }
            is SongPlace.Queue -> app.removeFromQueue(where.keys)
            SongPlace.Library -> return false
        }
        selection.clear()
        return true
    }
    // Brings a row into view after the keyboard moved to it.
    fun reveal(key: String) {
        val index = rows.indexOfFirst { it.key == key }.takeIf { it >= 0 } ?: return
        scope.launch {
            val info = state.layoutInfo
            val seen = info.visibleItemsInfo.firstOrNull { (it.key as? String)?.startsWith(RowKey) == true }
            val offset = seen?.let { item -> item.index - rows.indexOfFirst { RowKey + it.key == item.key } } ?: (info.totalItemsCount - rows.size)
            val target = offset + index
            val shown = info.visibleItemsInfo.filter { (it.key as? String)?.startsWith(RowKey) == true }
            val first = shown.firstOrNull()?.index ?: 0
            val last = shown.lastOrNull()?.index ?: 0
            when {
                target <= first -> state.scrollToItem((target - 1).coerceAtLeast(0))
                target >= last -> state.scrollToItem((target - shown.size + 3).coerceAtLeast(0))
            }
        }
    }
    fun onKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || rows.isEmpty() || !hasFocus) return false
        val command = if (app.mac) event.isMetaPressed else event.isCtrlPressed
        val page = (state.layoutInfo.visibleItemsInfo.size - 2).coerceAtLeast(1)
        fun move(step: Int): Boolean {
            selection.move(step, event.isShiftPressed, keys)?.let(::reveal)
            return true
        }
        return when {
            event.key == Key.DirectionDown -> move(1)
            event.key == Key.DirectionUp -> move(-1)
            event.key == Key.PageDown -> move(page)
            event.key == Key.PageUp -> move(-page)
            event.key == Key.MoveHome -> move(-rows.size)
            event.key == Key.MoveEnd -> move(rows.size)
            command && event.key == Key.A -> {
                selection.selectAll(keys)
                true
            }
            event.key == Key.Enter -> {
                when {
                    event.isShiftPressed -> app.addToQueue(picked())
                    command -> app.playNext(picked())
                    else -> selection.focus?.let(::playFrom)
                }
                true
            }
            event.key == Key.Delete || (app.mac && event.key == Key.Backspace) -> removePicked()
            event.key == Key.Escape && selection.picked.isNotEmpty() -> {
                selection.clear()
                true
            }
            !command && !event.isAltPressed -> {
                val letter = event.awtEventOrNull?.keyChar?.takeIf { it.isLetterOrDigit() } ?: return false
                val found = typeAhead(rows, typed.add(letter), selection.focus) ?: return true
                selection.jumpTo(found)
                reveal(found)
                true
            }
            else -> false
        }
    }
    val visibility = LocalFocusVisibility.current
    BoxWithConstraints(
        modifier
            .focusRequester(focus)
            // The table's own focus, not a field in its heading (a filter),
            // so typing there never moves the rows.
            .onFocusChanged {
                hasFocus = it.isFocused
                lists.active = it.isFocused
            }
            .onPreviewKeyEvent(::onKey)
            // The Menu key opens the song menu under the row the keyboard is on.
            .menuKey { table ->
                val info = state.layoutInfo
                val row = info.visibleItemsInfo.firstOrNull { it.key == RowKey + selection.focus }
                val y = table.top + (row?.let { it.offset + it.size } ?: 0)
                openMenu(IntOffset(table.left + (table.width / 3), y))
            }
            .semantics {
                contentDescription = if (rows.size == 1) "Song list, 1 song" else "Song list, ${rows.size} songs"
                awtRole = AccessibleRole.LIST
            }
            .focusable(),
    ) {
        val usable = maxWidth - padding.calculateStartPadding(LayoutDirection.Ltr) - padding.calculateEndPadding(LayoutDirection.Ltr) - Space.M * 2 -
            (if (marks) MarkWidth + ColumnGap else Space.None)
        val shown = remember(chosen, usable, prefs) { fitColumns(chosen, usable, prefs) }
        val widths = remember(shown, usable, prefs) { columnWidths(shown, usable, prefs) }
        // A column's width now: while its edge is dragged, where the drag has got to.
        fun widthOf(column: SongColumn): Dp = dragging[column] ?: widths[column] ?: widthOf(column, prefs)
        fun cell(scope: RowScope, column: SongColumn): Modifier =
            with(scope) { if (column == SongColumn.Title) Modifier.weight(1f) else Modifier.width(widthOf(column)) }
        val favouriteShown = SongColumn.Favourite in shown
        // The heading sits on a plate only while rows pass under it.
        val stuck by remember {
            derivedStateOf {
                val at = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == HeaderKey }?.index ?: return@derivedStateOf false
                state.firstVisibleItemIndex > at || (state.firstVisibleItemIndex == at && state.firstVisibleItemScrollOffset > 0)
            }
        }
        LazyColumn(Modifier.fillMaxSize().scrollbar(state, LocalBottomRoom.current), state = state, contentPadding = padding) {
            header()
            if (songs.isEmpty() && note == null) {
                item(key = "empty") { empty() }
                footer()
                return@LazyColumn
            }
            stickyHeader(key = HeaderKey) {
                HeaderRow(
                    app, id, shown, chosen, columns, order, onSort, stuck, marks, padding,
                    cell = ::cell,
                    widthNow = ::widthOf,
                    onDrag = { column, change -> dragging[column] = (widthOf(column) + change).coerceAtLeast(specOf(column).min) },
                    onDragEnd = { column ->
                        dragging[column]?.let { width -> app.updateTable(id) { it.copy(widths = it.widths + (column.name to width.value)) } }
                        dragging.remove(column)
                    },
                )
            }
            itemsIndexed(rows, key = { _, row -> RowKey + row.key }) { index, row ->
                if (note != null && note.at == index) NoteRow(note, shown, ::cell)
                groupTitle(index)?.let { title ->
                    val detail = groupDetail(index)
                    Txt(title, DesktopType.emphasis, SoulColdColors.TextSecondary, Modifier.padding(start = Space.M, top = if (index == 0) Space.Xs else Space.Xl, bottom = if (detail == null) Space.S else Space.None))
                    // A detail says why, so it wraps rather than being cut short.
                    if (detail != null) Txt(detail, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(start = Space.M, end = Space.M, top = Space.Xxs, bottom = Space.S), maxLines = 3)
                }
                held?.let { places -> places.before[index]?.forEach { track -> WaitingRow(track, shown, rowHeight, showCovers, marks, ::cell, places.spoken(track)) } }
                SongRow(
                    app, row, index, shown, rowHeight,
                    playing = row.song.id == currentId,
                    sounding = row.song.id == currentId && sounding,
                    picked = row.key in selection.picked,
                    focused = hasFocus && selection.focus == row.key,
                    ringed = visibility.keyboard,
                    covers = showCovers,
                    heartInTitle = !favouriteShown,
                    outside = row.song.id in outside,
                    marks = marks,
                    number = number,
                    cell = ::cell,
                    onPress = { primary, toggle, range ->
                        runCatching { focus.requestFocus() }
                        if (primary) {
                            if (clicks.isDouble(row.key) && !toggle && !range) playFrom(row.key)
                            else selection.click(row.key, toggle, range, keys)
                        } else {
                            selection.pickForMenu(row.key)
                            openMenu(pointer.point)
                        }
                    },
                    onPlay = { playFrom(row.key) },
                    // Dragging a picked row carries every picked song;
                    // any other row carries itself, and is picked.
                    onDragStart = { at ->
                        if (row.key !in selection.picked) selection.click(row.key, toggle = false, range = false, order = keys)
                        drag.start(picked(), at, place(selection.of(rows)))
                    },
                    onDrag = drag::move,
                    onDragEnd = { drag.drop() },
                    onDragCancel = drag::cancel,
                    onMore = { at ->
                        selection.pickForMenu(row.key)
                        openMenu(at)
                    },
                    drop = rowDrop?.takeIf { drag.active && it.takes(drag.from) }?.let { taken ->
                        "$id:${row.key}" to Modifier.dropTarget("$id:${row.key}", taken.action) { songs -> taken.onDrop(songs, drag.from, row, drag.below) }
                    },
                )
                held?.let { places -> places.after[index]?.forEach { track -> WaitingRow(track, shown, rowHeight, showCovers, marks, ::cell, places.spoken(track)) } }
            }
            if (note != null && note.at >= rows.size) {
                item(key = "note") { NoteRow(note, shown, ::cell) }
                items(note.waiting, key = { "waiting:$it" }) { n -> WaitingRow(n, shown, rowHeight, showCovers, marks, ::cell) }
            }
            footer()
        }
        if (selection.picked.size > 1) {
            PickedBar(
                app, selection.picked.size, ::picked, { place(selection.of(rows)) }, { selection.clear() },
                // Just above the floating player, never under it.
                Modifier.align(Alignment.BottomCenter).padding(bottom = LocalBottomRoom.current + Space.M),
                outside = { picked -> picked.any { it.id in outside } },
            )
        }
    }
}

private const val RowKey = "row:"

// The library mark's column: as wide as a small button, just after the
// number (first when the number is hidden).
private val MarkWidth = ControlHeight.S

// A line among a table's rows, before row `at` (after the last when `at` is
// the number of rows): `icon` in the library mark's column and `words` from
// where the titles start, then `waiting` rows that hold the places of songs
// still to come.
class TableNote(
    val at: Int,
    val icon: @Composable () -> Unit,
    val waiting: Int = 0,
    val words: @Composable RowScope.() -> Unit,
)

// Places held among a table's rows for songs still on their way, by track
// number: those just before row i (`before`) and just after it (`after`),
// with what a screen reader says for each. A place after a row stays put
// when the song arrives as a row of its own, so nothing under the pointer
// moves.
class HeldPlaces(
    val before: Map<Int, List<Int>>,
    val after: Map<Int, List<Int>>,
    val spoken: (Int) -> String,
)

// The note on the rows' columns: its icon in the number's column, its words
// from where the titles start, the other columns before the title empty.
@Composable
private fun NoteRow(note: TableNote, shown: List<SongColumn>, cell: (RowScope, SongColumn) -> Modifier) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RowHeight.Regular).padding(horizontal = Space.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ColumnGap),
    ) {
        if (SongColumn.Number !in shown) Box(Modifier.width(MarkWidth), contentAlignment = Alignment.Center) { note.icon() }
        for (column in shown) {
            if (column == SongColumn.Title) break
            if (column == SongColumn.Number) Box(cell(this, column), contentAlignment = Alignment.CenterEnd) { note.icon() } else Spacer(cell(this, column))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) { note.words(this) }
    }
}

// A row that holds a song's place: faint bars where its number, title,
// artist, album and length will be, and its cover's square when rows show
// covers, breathing slowly. Their lengths change from row to row.
@Composable
private fun WaitingRow(n: Int, shown: List<SongColumn>, height: Dp, covers: Boolean, marks: Boolean, cell: (RowScope, SongColumn) -> Modifier, spoken: String? = null) {
    val breath by rememberSteppedPulse(0.45f, 900, running = !LocalReduceMotion.current && LocalWindowShown.current)
    val fill = SoulColdColors.TextPrimary.copy(alpha = 0.10f * breath)
    @Composable
    fun bar(width: Dp) = Box(Modifier.width(width).height(10.dp).background(fill, RoundedCornerShape(5.dp)))
    Row(
        Modifier.fillMaxWidth().height(height).padding(horizontal = Space.M).clearAndSetSemantics { spoken?.let { contentDescription = it } },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ColumnGap),
    ) {
        shown.forEach { column ->
            Box(cell(this, column), contentAlignment = if (specOf(column).endAligned) Alignment.CenterEnd else Alignment.CenterStart) {
                when (column) {
                    SongColumn.Number -> bar(12.dp)
                    SongColumn.Title -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M + Space.Xxs)) {
                        if (covers) Box(Modifier.size(RowHeight.Roomy - Space.L).background(fill, Corner.ArtSShape))
                        bar(listOf(120, 96, 140, 110)[n % 4].dp)
                    }
                    SongColumn.Artist -> bar(listOf(72, 88, 64, 80)[n % 4].dp)
                    SongColumn.Album -> bar(listOf(110, 90, 124, 100)[n % 4].dp)
                    SongColumn.Length -> bar(28.dp)
                    else -> Unit
                }
            }
        }
        if (marks) Spacer(Modifier.width(MarkWidth))
        Spacer(Modifier.width(RowEnd))
    }
}

private const val HeaderKey = "columns"

// Tells a second click on the same row soon after the first.
private class LastClick {
    private var row: String? = null
    private var at = 0L

    fun isDouble(key: String): Boolean {
        val now = System.currentTimeMillis()
        val double = key == row && now - at < DOUBLE_CLICK_MS
        row = if (double) null else key
        at = now
        return double
    }
}

// Letters typed in quick succession, to find a row by its title.
private class TypedLetters {
    private var text = ""
    private var at = 0L

    fun add(letter: Char): String {
        val now = System.currentTimeMillis()
        text = if (now - at > TYPE_AHEAD_MS) "$letter" else text + letter
        at = now
        return text
    }
}

// The columns' names: a click sorts by one (again, the other way round), a
// drag at a name's right edge widens or narrows it, and a right click (or
// the button at the end) chooses the columns and the row height.
@Composable
private fun HeaderRow(
    app: AppState,
    id: String,
    shown: List<SongColumn>,
    chosen: List<SongColumn>,
    defaults: List<SongColumn>,
    order: SortOrder?,
    onSort: ((SortOrder) -> Unit)?,
    stuck: Boolean,
    // Whether the rows carry a library mark before their end.
    marks: Boolean,
    // The list's own margins, which the stuck heading's plate reaches over,
    // so no row shows above it or beside it while passing under.
    margins: PaddingValues,
    cell: (RowScope, SongColumn) -> Modifier,
    widthNow: (SongColumn) -> Dp,
    onDrag: (SongColumn, Dp) -> Unit,
    onDragEnd: (SongColumn) -> Unit,
) {
    var anchor by remember { mutableStateOf(IntRect.Zero) }
    val openColumns = { app.popups.showUnder(anchor, width = ColumnsMenuWidth) { close -> ColumnsMenu(app, id, chosen, defaults, close) } }
    Column(Modifier.fillMaxWidth().then(if (stuck) Modifier.stuckPlate(margins) else Modifier)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(ControlHeight.M)
                .padding(horizontal = Space.M)
                .onRightClick(openColumns)
                .onGloballyPositioned { anchor = it.windowRect() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ColumnGap),
        ) {
            shown.forEach { column ->
                val sortable = onSort != null && order != null && column.sort != null
                val active = sortable && order.by == column.sort
                // A sortable heading is a target as tall as the heading row.
                Box(
                    cell(this, column).fillMaxHeight().then(
                        if (sortable) {
                            Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(role = Role.Button) { onSort(order.clicking(column)) }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Sort by ${column.title}"
                                    if (active) stateDescription = if (order.descending) "Sorted high to low" else "Sorted low to high"
                                }
                        } else {
                            Modifier
                        },
                    ),
                    contentAlignment = if (specOf(column).endAligned) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (column == SongColumn.Favourite) {
                            SoulColdTooltip(if (sortable) "Sort by favorites" else "Favorites") {
                                Glyph(SoulColdIcons.Like, size = IconSize.Inline, tint = if (active) SoulColdColors.TextPrimary else SoulColdColors.TextMuted)
                            }
                        } else {
                            Txt(column.title.uppercase(), DesktopType.label, if (active) SoulColdColors.TextPrimary else SoulColdColors.TextMuted)
                        }
                        if (active) Glyph(if (order.descending) SoulColdIcons.Descending else SoulColdIcons.Ascending, Modifier.padding(start = Space.Xs), size = IconSize.Inline - Space.Xxs, exact = true)
                    }
                    if (specOf(column).resizable) {
                        ResizeHandle(onDrag = { onDrag(column, it) }, onDone = { onDragEnd(column) }, modifier = Modifier.align(Alignment.CenterEnd))
                    }
                }
            }
            // The mark column's heading says what its clouds and "+"s mean.
            if (marks) {
                SoulColdTooltip(MarkHeading, Modifier.width(MarkWidth)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Glyph(SoulColdIcons.Cloud, size = IconSize.Inline, tint = SoulColdColors.TextMuted) }
                }
            }
            Box(Modifier.width(RowEnd), contentAlignment = Alignment.Center) {
                IconAction(SoulColdIcons.More, "Choose columns", openColumns, size = ControlHeight.S, iconSize = IconSize.Table, tint = SoulColdColors.TextMuted)
            }
        }
        Separator()
    }
}

// The tooltip on the mark column's heading.
internal const val MarkHeading = "Which songs are in your library: a cloud is in it, a + adds a song found online"

// The stuck heading's plate: under the heading, and over the list's top and
// side margins beside and above it. Nearly solid, so rows passing under it
// do not show through as a ghost.
@Composable
private fun Modifier.stuckPlate(margins: PaddingValues): Modifier {
    val fill = SoulColdColors.Background.copy(alpha = 0.97f)
    return drawBehind {
        val top = margins.calculateTopPadding().toPx()
        val start = margins.calculateStartPadding(LayoutDirection.Ltr).toPx()
        val end = margins.calculateEndPadding(LayoutDirection.Ltr).toPx()
        drawRect(fill, topLeft = Offset(-start, -top), size = Size(size.width + start + end, size.height + top))
    }
}
private val ColumnsMenuWidth = FrameSize.Menu

// The columns to show, each with its place, the row height, and the way
// back to the table's own choice.
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ColumnsMenu(app: AppState, id: String, chosen: List<SongColumn>, defaults: List<SongColumn>, close: () -> Unit) {
    val settings by app.settings.state.collectAsState()
    val now = chosenColumns(settings.tables[id], defaults)
    MenuTitle("Columns")
    AllColumns.filter { it != SongColumn.Title }.forEach { column ->
        val on = column in now
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.Xs), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                MenuRow(column.title, {
                    val next = if (on) now - column else now + column
                    app.updateTable(id) { it.copy(columns = next.map(SongColumn::name)) }
                }, if (on) SoulColdIcons.Check else null)
            }
            if (on) {
                IconAction(SoulColdIcons.Back, "Move earlier", { app.updateTable(id) { it.copy(columns = now.moved(column, -1).map(SongColumn::name)) } }, size = ControlHeight.Xs, iconSize = IconSize.Inline)
                IconAction(SoulColdIcons.Forward, "Move later", { app.updateTable(id) { it.copy(columns = now.moved(column, 1).map(SongColumn::name)) } }, size = ControlHeight.Xs, iconSize = IconSize.Inline)
            }
        }
    }
    MenuSeparator()
    MenuTitle("Row height")
    listOf("compact" to "Compact", "regular" to "Regular", "roomy" to "Roomy, with covers").forEach { (key, label) ->
        MenuRow(label, { app.settings.update { it.copy(density = key) } }, if (settings.density == key) SoulColdIcons.Check else null)
    }
    MenuSeparator()
    MenuRow("Go back to this table's columns", {
        app.updateTable(id) { TablePrefs() }
        close()
    }, enabled = settings.tables[id] != null)
}

// One song: the picked ones on the darker pill, the playing one tinted with
// the key colour and marked in the number column, the keyboard's row
// ringed. Under the pointer, the number becomes a play button and a More
// button shows at the end. In a list mixing library songs with songs found
// online (`marks`), a mark just after the number says which this one is,
// so the songs in the library read down the left beside their titles.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SongRow(
    app: AppState,
    row: TableRow,
    index: Int,
    shown: List<SongColumn>,
    height: Dp,
    playing: Boolean,
    // Only the playing row: whether it is sounding now or paused.
    sounding: Boolean,
    picked: Boolean,
    focused: Boolean,
    // Whether the keyboard is in use, so its row wears the ring.
    ringed: Boolean,
    covers: Boolean,
    heartInTitle: Boolean,
    // Found online, not in the library.
    outside: Boolean,
    marks: Boolean,
    number: (Int, Song) -> String,
    cell: (RowScope, SongColumn) -> Modifier,
    onPress: (primary: Boolean, toggle: Boolean, range: Boolean) -> Unit,
    onPlay: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onMore: (IntOffset) -> Unit,
    // The row as a drop target, while a drag it takes is under way.
    drop: Pair<String, Modifier>? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    // Where the row is in the window, to follow a drag in window terms, and
    // the latest drag callbacks (the gesture is set up once per row).
    var placed by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val dragStart by rememberUpdatedState(onDragStart)
    val dragMove by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)
    val dragCancel by rememberUpdatedState(onDragCancel)
    val hovered by interaction.collectIsHoveredAsState()
    val ring = FocusRingColor
    var moreAnchor by remember { mutableStateOf(IntRect.Zero) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .hoverable(interaction)
            .then(drop?.second ?: Modifier)
            .onGloballyPositioned { placed = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { local -> placed?.let { dragStart(it.localToWindow(local)) } },
                    onDragEnd = { dragEnd() },
                    onDragCancel = { dragCancel() },
                ) { change, _ ->
                    change.consume()
                    placed?.let { dragMove(it.localToWindow(change.position)) }
                }
            }
            .onPointerEvent(PointerEventType.Press) { event ->
                val keys = event.keyboardModifiers
                val toggle = if (app.mac) keys.isMetaPressed else keys.isCtrlPressed
                when {
                    event.buttons.isSecondaryPressed -> onPress(false, false, false)
                    event.buttons.isPrimaryPressed -> onPress(true, toggle, keys.isShiftPressed)
                }
            }
            // One line for a screen reader: the song and its state. The
            // table's keys and the song menu do what the row's links do.
            .clearAndSetSemantics {
                contentDescription = rowSpeech(row.song, playing, sounding, picked, outside, app.failedSongs[row.song.id], app.realSeconds(row.song))
                awtRole = AccessibleRole.LIST_ITEM
                selected = picked
                this.focused = focused
                onClick("Play") {
                    onPlay()
                    true
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        when {
            picked -> GlazeSelected(Modifier.matchParentSize(), Corner.RowShape)
            hovered -> Box(Modifier.matchParentSize().background(HoverFill, Corner.RowShape))
        }
        // The keyboard's row wears the ring; while the mouse is in use it
        // keeps a quieter line, so the table still shows where it is.
        if (focused) {
            if (ringed) Box(Modifier.matchParentSize().drawBehind { drawFocusRing(Corner.RowShape, ring) })
            else Box(Modifier.matchParentSize().border(FocusLine, SoulColdColors.FocusRing, Corner.RowShape))
        }
        drop?.let { DropLine(it.first) }
        CompositionLocalProvider(LocalTabStops provides false) { Row(Modifier.fillMaxWidth().padding(horizontal = Space.M), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ColumnGap)) {
            shown.forEach { column ->
                Box(cell(this, column), contentAlignment = if (specOf(column).endAligned) Alignment.CenterEnd else Alignment.CenterStart) {
                    // The keyboard's row shows its cut title whole.
                    CompositionLocalProvider(LocalKeyboardHere provides (focused && ringed && column == SongColumn.Title)) {
                        SongCell(app, column, index, row.song, playing, sounding, hovered, covers, heartInTitle, outside, number, onPlay)
                    }
                }
            }
            if (marks) Box(Modifier.width(MarkWidth), contentAlignment = Alignment.Center) { LibraryMark(app, row.song, outside) }
            Box(Modifier.width(RowEnd), contentAlignment = Alignment.Center) {
                if (hovered || picked) {
                    Box(Modifier.onGloballyPositioned { moreAnchor = it.windowRect() }) {
                        IconAction(SoulColdIcons.More, "More", { onMore(IntOffset(moreAnchor.left, moreAnchor.bottom)) }, size = ControlHeight.S, iconSize = IconSize.Table, tint = SoulColdColors.TextSecondary)
                    }
                }
            }
        } }
    }
}

// What a screen reader says for a row: title (and "explicit" when the
// small "E" shows after it), artist, album and length, then whether it
// plays, is picked, is outside the library, or failed.
internal fun rowSpeech(song: Song, playing: Boolean, sounding: Boolean, picked: Boolean, outside: Boolean, failed: String?, realSeconds: Int? = null): String = buildString {
    append(song.title)
    if (song.isExplicit) append(", explicit")
    (song.displayArtist ?: song.artist)?.takeIf(String::isNotBlank)?.let { append(", ").append(it) }
    song.album?.takeIf(String::isNotBlank)?.let { append(", ").append(it) }
    lengthText(realSeconds ?: song.duration).takeIf(String::isNotBlank)?.let { append(", ").append(it) }
    if (playing) append(if (sounding) ", playing" else ", paused")
    if (picked) append(", picked")
    if (outside) append(", not in your library")
    if (failed != null) append(", couldn't play: ").append(failed)
}

private val FocusLine = Space.Xxs / 2

@Composable
private fun SongCell(
    app: AppState,
    column: SongColumn,
    index: Int,
    song: Song,
    playing: Boolean,
    sounding: Boolean,
    hovered: Boolean,
    covers: Boolean,
    heartInTitle: Boolean,
    // A song found online has no heart, rating, plays or file format here:
    // those belong to a song in the library.
    outside: Boolean,
    number: (Int, Song) -> String,
    onPlay: () -> Unit,
) {
    val muted = SoulColdColors.TextMuted
    val numbers = DesktopType.table.copy(fontFeatureSettings = "tnum")
    when (column) {
        SongColumn.Number -> when {
            // Under the pointer, the playing row pauses and carries on
            // rather than starting the song again.
            hovered && playing -> IconAction(if (sounding) SoulColdIcons.Pause else SoulColdIcons.Play, if (sounding) "Pause" else "Play", { if (app.controls.remote) onPlay() else app.player.togglePlay() }, size = ControlHeight.S, iconSize = IconSize.Table)
            hovered -> IconAction(SoulColdIcons.Play, "Play from here", onPlay, size = ControlHeight.S, iconSize = IconSize.Table)
            // The song playing: the bars move while it sounds, rest while paused.
            playing -> NowPlayingBars(sounding, Modifier.size(IconSize.Inline).graphicsLayer())
            else -> Txt(number(index, song), numbers, muted, align = TextAlign.End)
        }
        SongColumn.Title -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M + Space.Xxs)) {
            if (covers) Cover(song.coverArt, Modifier.size(RowHeight.Roomy - Space.L), shape = Corner.ArtSShape, placeholder = SoulColdIcons.Songs, side = RowHeight.Roomy - Space.L)
            val failed = app.failedSongs[song.id]
            MarkedTitle(song, DesktopType.tableTitle, Modifier.weight(1f, fill = false)) { title ->
                CutTxt(song.title, DesktopType.tableTitle, if (failed != null) muted else SoulColdColors.TextPrimary, title)
            }
            if (heartInTitle && !outside && app.isStarred(song)) Glyph(SoulColdIcons.Liked, size = IconSize.Inline - Space.Xxs, tint = SoulColdColors.TextSecondary, exact = true)
            // A song that would not play this time says why on hover.
            if (failed != null) SoulColdTooltip(failed) { Glyph(SoulColdIcons.Info, size = IconSize.Inline - Space.Xxs, tint = SoulColdColors.SignalOrange, exact = true) }
            // A FLAC being looked for: a ring, filling once it downloads.
            app.upgrades?.pending?.get(song.id)?.let { upgrade ->
                SoulColdTooltip(upgradeHint(upgrade)) { ProgressRing(upgrade.fraction, size = IconSize.Inline - Space.Xxs) }
            }
        }
        SongColumn.Artist -> LinkText(song.displayArtist ?: song.artist.orEmpty(), song.artistId) { app.navigator.go(Page.Artist(it, song.artist.orEmpty())) }
        SongColumn.Album -> LinkText(song.album.orEmpty(), song.albumId) { app.navigator.go(Page.Album(it)) }
        SongColumn.Genre -> {
            val genre = (song.genres.firstOrNull() ?: song.genre).orEmpty()
            if (genre.isNotBlank()) LinkText(genre, genre) { app.navigator.go(Page.Genre(it)) }
        }
        SongColumn.Composer -> CutTxt(song.displayComposer.orEmpty(), DesktopType.table, SoulColdColors.TextSecondary)
        SongColumn.Year -> Txt(song.year?.takeIf { it > 0 }?.toString().orEmpty(), numbers, muted, align = TextAlign.End)
        SongColumn.Added -> Txt(dateText(song.created), numbers, muted)
        SongColumn.Played -> Txt(dateText(song.played), numbers, muted)
        SongColumn.Plays -> if (!outside) Txt(song.playCount?.takeIf { it > 0 }?.toString().orEmpty(), numbers, muted, align = TextAlign.End)
        // Shown only: rating is in the menu, where a stray click cannot set
        // it (on an SoulCold server one star can take a song out of the library).
        SongColumn.Rating -> if (!outside) Stars(app.ratingOf(song))
        SongColumn.Format -> if (!outside) Txt(formatLabel(PlayFormat(libraryFormat(song), null)).orEmpty(), numbers, muted)
        SongColumn.Bpm -> Txt(song.bpm?.takeIf { it > 0 }?.toString().orEmpty(), numbers, muted, align = TextAlign.End)
        SongColumn.Size -> Txt(song.size?.takeIf { it > 0 }?.let { sizeText(it) }.orEmpty(), numbers, muted, align = TextAlign.End)
        SongColumn.Favourite -> if (!outside) {
            val starred = app.isStarred(song)
            if (starred || hovered) {
                IconAction(
                    if (starred) SoulColdIcons.Liked else SoulColdIcons.Like,
                    if (starred) "Remove from favorites" else "Add to favorites",
                    { app.setStarred(listOf(song), !starred) },
                    size = ControlHeight.S,
                    iconSize = IconSize.Table,
                    tint = if (starred) SoulColdColors.TextSecondary else muted,
                )
            }
        }
        SongColumn.Length -> Txt(lengthText(app.realSeconds(song) ?: song.duration), numbers, muted, align = TextAlign.End)
    }
}

// What a song's ring says when hovered.
internal fun upgradeHint(upgrade: Upgrade): String =
    if (upgrade.stage == UpgradeStage.Waiting) waitingWords(upgrade) else "Looking for higher quality"

// A song's rating as five small stars, the given ones filled.
@Composable
private fun Stars(rating: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.Xxs)) {
        (1..5).forEach { star ->
            Glyph(if (star <= rating) SoulColdIcons.StarFilled else SoulColdIcons.Star, size = IconSize.Inline, tint = if (star <= rating) SoulColdColors.TextSecondary else SoulColdColors.TextMuted.copy(alpha = 0.35f))
        }
    }
}

// While several rows are picked: how many, and what can be done with them
// all at once, over the foot of the table.
@Composable
private fun PickedBar(
    app: AppState,
    count: Int,
    picked: () -> List<Song>,
    place: () -> SongPlace,
    clear: () -> Unit,
    modifier: Modifier,
    // Whether any of these songs is found online, not in the library.
    outside: (List<Song>) -> Boolean,
) {
    var anchor by remember { mutableStateOf(IntRect.Zero) }
    // The floating player's material, so the rows under it do not show through.
    val backdrop = LocalFrameBackdrop.current
    val placed = modifier.graphicsLayer().onGloballyPositioned { anchor = it.windowRect() }
    val glass: @Composable (@Composable BoxScope.() -> Unit) -> Unit = { content ->
        if (backdrop != null) FloatingGlaze(backdrop, placed, shape = MenuShape, film = MenuFilm, frost = MenuFrost, halo = true, content = content)
        else Glaze(placed, shape = MenuShape, light = GlazeLight.Lifted, film = MenuFilm, content = content)
    }
    glass {
        Row(Modifier.padding(horizontal = Space.L, vertical = Space.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            Txt("$count songs picked", DesktopType.emphasis, modifier = Modifier.padding(end = Space.Xs))
            TextAction("Play", { app.play(picked()) })
            TextAction("Play next", { app.playNext(picked()) })
            TextAction("Add to queue", { app.addToQueue(picked()) })
            IconAction(SoulColdIcons.More, "More for these songs", {
                val songs = picked()
                app.popups.showUnder(anchor) { close -> SongMenu(app, songs, close, outside = outside(songs), place = place()) }
            }, size = ControlHeight.S, iconSize = IconSize.Table)
            IconAction(SoulColdIcons.Close, "Let go of the picked songs", clear, size = ControlHeight.S, iconSize = IconSize.Table)
        }
    }
}

// Words that open a page when clicked: an artist's or album's name, shown
// whole in a tooltip when cut.
@Composable
fun LinkText(text: String, id: String?, width: Dp? = null, open: (String) -> Unit) {
    val modifier = if (width != null) Modifier.width(width) else Modifier
    if (id.isNullOrEmpty()) {
        CutTxt(text, DesktopType.table, SoulColdColors.TextSecondary, modifier)
    } else {
        CutTxt(
            text,
            DesktopType.table,
            SoulColdColors.TextSecondary,
            modifier.pointerHoverIcon(PointerIcon.Hand).tabStop(LocalTabStops.current).clickable(role = Role.Button) { open(id) },
        )
    }
}
