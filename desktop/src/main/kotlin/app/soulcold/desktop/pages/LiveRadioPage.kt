package app.soulcold.desktop.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.GlassField
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.FitOrElse
import app.soulcold.design.GlazeSegments
import app.soulcold.design.Glyph
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.MenuBack
import app.soulcold.design.MenuTitle
import app.soulcold.design.PopupPadding
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.PageSize
import app.soulcold.design.RowHeight
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.design.scrollbar
import app.soulcold.desktop.AppState
import app.soulcold.desktop.liveradio.CATALOG_DOWN
import app.soulcold.desktop.liveradio.LIVE_RADIO_NEAR
import app.soulcold.desktop.liveradio.LiveFind
import app.soulcold.desktop.liveradio.hiddenStationsLine
import app.soulcold.desktop.liveradio.nothingFound
import app.soulcold.desktop.liveradio.radiusChoices
import app.soulcold.desktop.liveradio.radiusLabel
import app.soulcold.desktop.liveradio.soundText
import app.soulcold.desktop.liveradio.tagsText
import app.soulcold.desktop.liveradio.whereText
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.playLive
import app.soulcold.desktop.ui.DOUBLE_CLICK_MS
import app.soulcold.desktop.ui.FailedLine
import app.soulcold.desktop.ui.LoadingLine
import app.soulcold.desktop.ui.LocalBottomRoom
import app.soulcold.desktop.ui.LocalPointer
import app.soulcold.desktop.ui.ChoiceButton
import app.soulcold.desktop.ui.PageHeader
import app.soulcold.desktop.ui.SectionTitle
import app.soulcold.desktop.ui.StationLogo
import app.soulcold.desktop.ui.LiveStationMenu
import app.soulcold.desktop.ui.liveStationMenu
import app.soulcold.desktop.ui.windowRect
import app.soulcold.desktop.ui.onRightClick
import app.soulcold.desktop.ui.pagePadding
import app.soulcold.desktop.ui.rememberListState
import app.soulcold.desktop.settings.LiveRadioPrefs
import app.soulcold.liveradio.LiveSort
import app.soulcold.liveradio.LiveStation
import app.soulcold.liveradio.located
import java.util.Locale

// Said under a city found with no server to look it up: Radio Browser is
// asked for its stations by the words typed, as a state.
const val AS_TYPED = "Searched by Radio Browser as typed, without a map position, so stations are matched by the state's name."

// The words the Where field shows while empty.
const val WHERE_HINT = "ZIP or postal code, or a city and state"

// The order choices, in words.
fun sortLabel(sort: LiveSort): String = when (sort) {
    LiveSort.Distance -> "Nearest"
    LiveSort.Popular -> "Most played"
}

// A country's name in the listener's own language, from its ISO code.
fun countryName(code: String, locale: Locale = Locale.getDefault()): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(locale).ifBlank { code }

// Every country there is, by name.
private val Countries: List<String> by lazy { Locale.getISOCountries().sortedBy { countryName(it).lowercase() } }

// Live radio near you: where (a postal code, or a city with its state, and
// the country), the stations the radio catalog has around it, nearest or
// most played first, in a circle of the listener's choosing, and the
// stations kept on this computer above them. A click plays a station; a
// right click keeps or removes it, and lets an admin add it to the server.
@Composable
fun LiveRadioPage(app: AppState, visit: Visit) {
    val model = app.liveRadio
    val settings by app.settings.state.collectAsState()
    val prefs = settings.liveRadio
    LaunchedEffect(model, app.connection) {
        model.open()
        model.readServerStations()
    }
    val kept = remember(prefs.kept) { model.kept(prefs).stations }
    val keptIds = remember(kept) { kept.mapTo(HashSet()) { it.uuid } }
    val list = rememberListState(app.navigator, visit)
    val find = model.find
    LazyColumn(Modifier.scrollbar(list, LocalBottomRoom.current), state = list, contentPadding = pagePadding(LocalBottomRoom.current)) {
        item(key = "title") {
            PageHeader(
                LIVE_RADIO_NEAR,
                detail = "Stations on the air around you, from the Radio Browser catalog.",
                control = { PlaceButton(app, prefs.place?.label) },
                filters = { OrderControls(app, prefs.sort, prefs.radius, located = (prefs.place?.located ?: false)) },
            )
        }
        if (kept.isNotEmpty()) {
            item(key = "kept-title") { SectionTitle("Kept here") }
            items(kept, key = { "kept:${it.uuid}" }) { station -> StationRow(app, station, kept = true, miles = model.miles, near = false, lineup = kept, source = "Kept here") }
        }
        stations(app, find, keptIds, prefs, model.miles)
    }
}

// The stations found, or why there are none.
private fun LazyListScope.stations(app: AppState, find: LiveFind, keptIds: Set<String>, prefs: LiveRadioPrefs, miles: Boolean) {
    val radius = prefs.radius
    when (find) {
        LiveFind.NoPlace -> item(key = "no-place") {
            Column {
                NothingHere("Where are you listening?", "Type a ZIP or postal code, or a city with its state after a comma, then press Find.")
                WhereControls(app, prefs.where, app.liveRadio.country(prefs))
            }
        }
        LiveFind.Finding -> item(key = "finding") { LoadingLine("Finding stations") }
        // A place that could not be found is typed again here as well as under the place button.
        is LiveFind.Problem -> item(key = "problem") {
            Column {
                Txt(find.words, SoulColdType.bodySmall, SoulColdColors.TextSecondary, Modifier.padding(vertical = Space.Page), maxLines = 3)
                WhereControls(app, prefs.where, app.liveRadio.country(prefs))
            }
        }
        is LiveFind.CatalogDown -> item(key = "down") { FailedLine(CATALOG_DOWN, app.liveRadio::retry) }
        is LiveFind.Found -> {
            item(key = "near-title") { SectionTitle(if (find.place.located) "Near ${find.place.label}" else "In ${find.place.label}") }
            if (!find.place.located) {
                item(key = "as-typed") { Txt(AS_TYPED, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(bottom = Space.S), maxLines = 2) }
            }
            if (find.stations.isEmpty()) {
                val value = radiusChoices(miles).let { it[radius.coerceIn(it.indices)] }
                item(key = "none") { NothingHere(nothingFound(find.place, value, miles)) }
            }
            items(find.stations, key = { "near:${it.uuid}" }) { station -> StationRow(app, station, kept = station.uuid in keptIds, miles = miles, near = true, lineup = find.stations, source = LIVE_RADIO_NEAR) }
            hiddenStationsLine(find.hidden)?.let { line ->
                item(key = "hidden") { Txt(line, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(vertical = Space.S), maxLines = 2) }
            }
        }
    }
}

// The place the stations are around, leading the control line: a click
// opens where to look (WherePicker) under it.
@Composable
private fun PlaceButton(app: AppState, place: String?) {
    var anchor by remember { mutableStateOf(IntRect.Zero) }
    GlazeCapsule(
        SoulColdIcons.Globe,
        place ?: "Choose a place",
        { showWhere(app, anchor) },
        Modifier.widthIn(max = PageSize.PlaceButton).onGloballyPositioned { anchor = it.windowRect() },
        height = ControlHeight.L,
        quiet = true,
    )
}

// Where to look, under the control at `anchor`, starting from the place
// last looked for.
internal fun showWhere(app: AppState, anchor: IntRect) {
    val prefs = app.settings.current.liveRadio
    app.popups.showUnder(anchor, width = CountryMenuWidth, scrollsItself = true) { close -> WherePicker(app, prefs.where, app.liveRadio.country(prefs), close) }
}

// Where to look, in the place button's menu: the postal code or city, the
// country it is in (its own page of the menu, to search), and Find, which
// looks it up and puts the menu away.
@Composable
private fun ColumnScope.WherePicker(app: AppState, saved: String, savedCountry: String, close: () -> Unit) {
    var where by remember { mutableStateOf(saved) }
    var country by remember { mutableStateOf(savedCountry) }
    var choosing by remember { mutableStateOf(false) }
    val find = {
        if (where.isNotBlank()) {
            close()
            app.liveRadio.lookUp(where, country)
        }
    }
    if (choosing) {
        MenuBack("Country") { choosing = false }
        CountryMenu(countryRows(country, Countries, ::countryName), { row -> row.code?.let { country = it }; choosing = false }, close = {})
        return
    }
    MenuTitle("Where are you listening?")
    PopupPadding {
        GlassField(where, { where = it }, Modifier.fillMaxWidth(), placeholder = WHERE_HINT, icon = SoulColdIcons.Globe, onSubmit = find)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            GlazeCapsule(null, countryName(country), { choosing = true }, Modifier.weight(1f, fill = false), height = ControlHeight.M, quiet = true)
            Spacer(Modifier.weight(1f))
            GlazeCapsule(SoulColdIcons.Search, "Find", find, lit = true, enabled = where.isNotBlank(), height = ControlHeight.M)
        }
    }
}

// Where: the postal code or city, the country it is in, and Find, on the
// page while no place is chosen yet.
@Composable
private fun WhereControls(app: AppState, saved: String, savedCountry: String) {
    var where by remember(saved) { mutableStateOf(saved) }
    var country by remember(savedCountry) { mutableStateOf(savedCountry) }
    val pointer = LocalPointer.current
    val find = { app.liveRadio.lookUp(where, country) }
    Row(
        Modifier.fillMaxWidth().padding(bottom = Space.L),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        GlassField(where, { where = it }, Modifier.widthIn(max = FrameSize.SearchWidth).weight(1f, fill = false), placeholder = WHERE_HINT, icon = SoulColdIcons.Globe, onSubmit = find)
        GlazeCapsule(null, countryName(country), {
            app.popups.showAt(pointer.point, scrollsItself = true) { close ->
                CountryMenu(countryRows(country, Countries, ::countryName), { row -> row.code?.let { country = it } }, close)
            }
        })
        GlazeCapsule(SoulColdIcons.Search, "Find", find, lit = true, enabled = where.isNotBlank())
    }
}

// The order, and the circle's size for a place that has coordinates.
@Composable
private fun OrderControls(app: AppState, sort: LiveSort, radius: Int, located: Boolean) {
    val miles = app.liveRadio.miles
    val choices = radiusChoices(miles)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        FitOrElse(
            { GlazeSegments(LiveSort.entries, sort, ::sortLabel, app.liveRadio::setSort) },
            { ChoiceButton(LiveSort.entries, sort, ::sortLabel, app.liveRadio::setSort, title = "Order") },
            // The distance button is measured first, so the order gets only
            // the room it leaves.
            Modifier.weight(1f, fill = false),
        )
        if (located) {
            ChoiceButton(choices.indices.toList(), radius.coerceIn(choices.indices), { radiusLabel(choices[it], miles) }, app.liveRadio::setRadius, title = "How far")
        }
    }
}

// A station: its logo, its name, where it is and its tags, how it sounds,
// and its menu button. A click (or Enter) plays it with the rest of its
// `lineup` around it for Back and Next (the second click of a double click
// does not start it over); a right click, the menu key or Shift+F10 opens
// its menu where the button is.
@Composable
private fun StationRow(app: AppState, station: LiveStation, kept: Boolean, miles: Boolean, near: Boolean, lineup: List<LiveStation>, source: String) {
    val clicks = remember { longArrayOf(0L) }
    val play = { app.playLive(station, lineup, source) }
    val menu = liveStationMenu(app, station, kept, play)
    var anchor by remember { mutableStateOf(IntRect.Zero) }
    val menuHere = { app.popups.showUnder(anchor) { close -> LiveStationMenu(app, station, kept, close, play) } }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight.Roomy)
            .hoverLift(Corner.RowShape)
            .onRightClick(menu)
            .onPreviewKeyEvent { event ->
                val asks = event.type == KeyEventType.KeyDown && (event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed))
                if (asks) menuHere()
                asks
            }
            .clickable(role = Role.Button) {
                val now = System.currentTimeMillis()
                if (now - clicks[0] >= DOUBLE_CLICK_MS) play()
                clicks[0] = now
            }
            .padding(horizontal = Space.M, vertical = Space.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        StationLogo(station.favicon, station.name, Modifier.size(ControlHeight.L), Corner.ArtSShape)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Txt(station.name, DesktopType.tableTitle)
            val line = listOfNotNull(if (near) whereText(station, miles) else station.state.ifBlank { station.country }.ifBlank { null }, tagsText(station)).joinToString(" · ")
            if (line.isNotEmpty()) Txt(line, DesktopType.meta, SoulColdColors.TextMuted)
        }
        if (kept && near) Glyph(SoulColdIcons.Pinned, size = IconSize.Table, tint = SoulColdColors.TextMuted)
        soundText(station)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted) }
        IconAction(
            SoulColdIcons.More,
            "More for ${station.name}",
            menuHere,
            Modifier.onGloballyPositioned { anchor = it.windowRect() },
            size = ControlHeight.S,
            iconSize = IconSize.Table,
            tint = SoulColdColors.TextSecondary,
        )
    }
}

// The way to the Live radio page from Search: one row.
@Composable
fun LiveRadioSearchRow(app: AppState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.L)
            .widthIn(max = FrameSize.CardMax)
            .heightIn(min = RowHeight.Roomy)
            .hoverLift(Corner.RowShape)
            .clickable(role = Role.Button) { app.navigator.go(Page.LiveRadio) }
            .padding(horizontal = Space.M, vertical = Space.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Glyph(SoulColdIcons.Radio, size = IconSize.Transport, tint = SoulColdColors.TextSecondary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Xxs)) {
            Txt(LIVE_RADIO_NEAR, DesktopType.tableTitle)
            Txt("Stations on the air around you, to play or keep.", DesktopType.meta, SoulColdColors.TextMuted)
        }
        Glyph(SoulColdIcons.Chevron, size = IconSize.Table, tint = SoulColdColors.TextMuted)
    }
}
