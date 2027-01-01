// Bring your music on an SoulCold server: lists from another service through a file TuneMyMusic saves
// (a tile for each service, its heads-up sheet, then the file by the file window, a drop on the
// page or a pasted list) or a public link; what this server has of each list; each list's
// switches (keep as a playlist, play from the web, keep copies of songs not on this server); one
// list's songs, which play from their row; the Keep copies here card; and the songs on their way.
// The server reads, matches and keeps; this page shows what it says.
package app.soulcold.desktop.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.soulcold.connection.shown
import app.soulcold.design.Corner
import app.soulcold.design.CutTxt
import app.soulcold.design.DesktopType
import app.soulcold.design.GlassField
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.IconSize
import app.soulcold.design.LocalPopups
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
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.imports.ImportDropZone
import app.soulcold.desktop.imports.sendImportFile
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.ui.LocalPageShown
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.server.OutsideMusic
import app.soulcold.server.importGetMissingShown
import app.soulcold.server.importMissingNote
import app.soulcold.server.importRetryShown
import app.soulcold.subsonic.AddToLibrary
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.ImportListSummary
import app.soulcold.subsonic.ImportOverview
import app.soulcold.subsonic.ImportTrack
import app.soulcold.subsonic.ImportTrackState
import app.soulcold.subsonic.ServerWords
import app.soulcold.subsonic.TrickleState
import app.soulcold.ui.imports.BRING_YOUR_MUSIC
import app.soulcold.ui.imports.IMPORT
import app.soulcold.ui.imports.ImportModel
import app.soulcold.ui.imports.ImportStep
import app.soulcold.ui.imports.KEEP_AS_PLAYLIST
import app.soulcold.ui.imports.KEEP_COPIES_SWITCH
import app.soulcold.ui.imports.PLAY_FROM_WEB_SWITCH
import app.soulcold.ui.imports.REMOVE_LIST
import app.soulcold.ui.imports.ROW_PLAY
import app.soulcold.ui.imports.cleanOnly
import app.soulcold.ui.imports.countsLine
import app.soulcold.ui.imports.grouped
import app.soulcold.ui.imports.kidNote
import app.soulcold.ui.imports.label
import app.soulcold.ui.imports.line
import app.soulcold.ui.imports.listStreamSwitchShown
import app.soulcold.ui.imports.originLine
import app.soulcold.ui.imports.playable
import app.soulcold.ui.imports.playsFromWeb
import app.soulcold.ui.imports.removeLine
import app.soulcold.ui.imports.rowKeepLabel
import app.soulcold.ui.imports.shownNext
import app.soulcold.ui.imports.title

@Composable
fun ImportPage(app: AppState, visit: Visit) {
    val model = app.imports
    val shown = LocalPageShown.current
    DisposableEffect(app.connection, shown) {
        if (shown) model.watch()
        onDispose { if (shown) model.stop() }
    }
    val popups = LocalPopups.current
    val headsUp = model.step as? ImportStep.HeadsUp
    LaunchedEffect(headsUp) { if (headsUp != null) showHeadsUp(popups, model) }
    val overview = model.overview
    val problem = model.problem
    if (overview == null) {
        SectionedPage(
            app,
            visit,
            BRING_YOUR_MUSIC,
            listOf(
                PageSection("get", SoulColdStrings.t("imports.desktop.section_get"), SoulColdIcons.Download) {
                    Rows {
                        SettingRow(
                            if (problem == null) SoulColdStrings.t("imports.desktop.reading") else SoulColdStrings.t("imports.desktop.not_here"),
                            problem ?: SoulColdStrings.t("imports.desktop.reading_line"),
                        )
                    }
                },
            ),
            key = IMPORT,
        )
        return
    }
    val services = model.services
    val trickle = overview.trickle
    val scope = rememberCoroutineScope()
    val sections = buildList {
        if (services != null) {
            add(PageSection("get", SoulColdStrings.t("imports.desktop.section_get"), SoulColdIcons.Download, detail = getDetail(model)) { GetMyMusicSection(app, model, services) })
        }
        add(PageSection("link", SoulColdStrings.t("imports.desktop.section_link"), SoulColdIcons.Link, detail = SoulColdStrings.t("imports.desktop.link_detail")) { LinkSection(model, files = services != null) })
        add(PageSection("lists", SoulColdStrings.t("imports.desktop.section_lists"), SoulColdIcons.Playlists, detail = listsDetail(overview)) { ListsSection(app, model, overview) })
        add(
            PageSection(
                "trickle",
                SoulColdStrings.t("imports.desktop.section_trickle"),
                SoulColdIcons.Downloading,
                detail = SoulColdStrings.t("imports.desktop.trickle_detail"),
                trailing = if ((trickle.stage == TrickleState.Idle && trickle.queued == 0) || !importRetryShown(app.outsideMusic)) null else {
                    { PauseSwitch(model, trickle.stage == TrickleState.Paused) }
                },
            ) { TrickleSection(model, overview, app.outsideMusic) },
        )
    }
    ImportDropZone(enabled = shown && services != null, onFile = { file -> sendImportFile(scope, model, file) }) {
        SectionedPage(app, visit, BRING_YOUR_MUSIC, sections, key = IMPORT)
    }
}

private fun listsDetail(overview: ImportOverview): String {
    val lists = overview.lists
    if (lists.isEmpty()) return SoulColdStrings.t("imports.desktop.no_lists_detail")
    val onServer = lists.sumOf { it.have + it.done }
    val total = lists.sumOf { it.total }
    return SoulColdStrings.pGrouped("imports.desktop.lists_count", lists.size) + SoulColdStrings.t("imports.count.separator") +
        SoulColdStrings.t("imports.count.not_streaming", "onServer" to grouped(onServer), "total" to grouped(total))
}

@Composable
internal fun Said(model: ImportModel) {
    val said = model.said ?: return
    Txt(said, DesktopType.meta, SoulColdColors.TextSecondary, Modifier.padding(horizontal = RowInset), maxLines = Int.MAX_VALUE)
}

private fun shownOrNull(words: ServerWords?): String? = words?.let { shown(it) { "" } }?.takeIf(String::isNotBlank)

@Composable
private fun LinkSection(model: ImportModel, files: Boolean) {
    Rows {
        LinkRow(model)
        if (!files) SettingRow(SoulColdStrings.t("imports.desktop.a_file"), SoulColdStrings.t("imports.desktop.a_file_line"))
    }
    Said(model)
}

@Composable
private fun LinkRow(model: ImportModel) {
    var link by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        Txt(SoulColdStrings.t("imports.desktop.paste_link"), DesktopType.body, SoulColdColors.TextPrimary)
        Txt(SoulColdStrings.t("imports.desktop.paste_link_line"), DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
            val add = {
                if (link.isNotBlank()) {
                    model.addLink(link)
                    link = ""
                }
            }
            GlassField(link, { link = it }, Modifier.weight(1f), placeholder = LINK_EXAMPLE, onSubmit = add)
            GlazeCapsule(SoulColdIcons.Add, SoulColdStrings.t("action.add"), add, enabled = link.isNotBlank() && !model.working)
        }
    }
}

private const val LINK_EXAMPLE = "https://open.spotify.com/playlist/"

@Composable
private fun ListsSection(app: AppState, model: ImportModel, overview: ImportOverview) {
    val mode = app.outsideMusic
    val me = app.importsMe
    shownOrNull(overview.libraryProblem)?.let {
        Txt(it, DesktopType.body, SoulColdColors.SignalOrange, Modifier.padding(horizontal = RowInset), maxLines = Int.MAX_VALUE)
    }
    Said(model)
    kidNote(me, mode)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(horizontal = RowInset), maxLines = Int.MAX_VALUE) }
    val openId = model.openId
    val opened = overview.lists.firstOrNull { it.id == openId }
    if (opened != null) {
        OpenedList(app, model, opened, me, mode)
        return
    }
    model.keepCard(mode, me)?.let { KeepCopiesCard(model, it) }
    if (overview.lists.isEmpty()) {
        Rows {
            SettingRow(
                SoulColdStrings.t("imports.desktop.no_lists"),
                if (model.services != null) SoulColdStrings.t("imports.desktop.no_lists_line") else SoulColdStrings.t("imports.desktop.no_lists_link_line"),
            )
        }
        return
    }
    Rows {
        overview.lists.forEach { list -> ListRow(app, model, list, me, mode) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListRow(app: AppState, model: ImportModel, list: ImportListSummary, me: FamilyMe?, mode: OutsideMusic) {
    val popups = LocalPopups.current
    Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.L)) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(Corner.ControlShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { model.open(list.id) },
            ) {
                Txt(list.name, DesktopType.emphasis, SoulColdColors.TextPrimary, maxLines = 2)
                Txt(list.originLine(), DesktopType.meta, SoulColdColors.TextMuted)
            }
            Txt(list.countsLine(cleanOnly = me.cleanOnly()), DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 2, align = TextAlign.End)
            if (list.playlistToPlay != null) RowAction(ROW_PLAY, { app.playImportList(list, null) }, icon = SoulColdIcons.Play)
            RowAction(SoulColdStrings.t("action.open"), { model.open(list.id) })
        }
        MeterLine(list.fraction)
        shownOrNull(list.partial)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE) }
        shownOrNull(list.playlistNote)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE) }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.L),
        ) {
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Space.Xl), verticalArrangement = Arrangement.spacedBy(Space.S)) {
                LabelledSwitch(KEEP_AS_PLAYLIST, list.keepPlaylist, enabled = !model.working) { model.keepPlaylist(list.id, it) }
                if (list.listStreamSwitchShown(me, mode)) {
                    LabelledSwitch(PLAY_FROM_WEB_SWITCH, list.streamWithoutDownloading, enabled = !model.working) { model.stream(list.id, it) }
                }
                if (importGetMissingShown(mode)) {
                    LabelledSwitch(KEEP_COPIES_SWITCH, list.getMissing, enabled = !model.working) { model.getMissing(list.id, it) }
                }
            }
            if (list.readsAgain) RowAction(SoulColdStrings.t("imports.desktop.read_again"), { model.readList(list.id) }, enabled = !model.working)
            RowAction(SoulColdStrings.t("action.remove"), { askToRemove(popups, model, list) }, enabled = !model.working)
        }
        if (!importGetMissingShown(mode)) {
            importMissingNote(mode)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE) }
        }
    }
}

private fun askToRemove(popups: PopupHost, model: ImportModel, list: ImportListSummary) {
    popups.showCentred { close ->
        MenuTitle(REMOVE_LIST)
        PopupPadding {
            Txt(list.removeLine(), DesktopType.body, SoulColdColors.TextPrimary, maxLines = Int.MAX_VALUE)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, SoulColdStrings.t("action.cancel"), close)
                GlazeCapsule(SoulColdIcons.Delete, SoulColdStrings.t("action.remove"), {
                    close()
                    model.remove(list.id)
                }, lit = true)
            }
        }
    }
}

@Composable
private fun LabelledSwitch(text: String, on: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
        Txt(text, DesktopType.meta, SoulColdColors.TextSecondary, maxLines = 2)
        SoulColdSwitch(on, change, enabled = enabled)
    }
}

@Composable
private fun PauseSwitch(model: ImportModel, paused: Boolean) {
    LabelledSwitch(SoulColdStrings.t("imports.trickle.paused"), paused, enabled = !model.working) { if (it) model.pause() else model.resume() }
}

@Composable
private fun OpenedList(app: AppState, model: ImportModel, list: ImportListSummary, me: FamilyMe?, mode: OutsideMusic) {
    val detail = model.detail?.takeIf { it.list.id == list.id }
    val streaming = list.playsFromWeb(me, mode)
    Rows {
        SettingRow(list.name, listOf(list.countsLine(cleanOnly = me.cleanOnly()), list.originLine()).filter(String::isNotBlank).joinToString(SoulColdStrings.t("imports.count.separator"))) {
            RowAction(SoulColdStrings.t("imports.desktop.back_to_lists"), model::close)
        }
    }
    if (detail == null) {
        Rows { SettingRow(SoulColdStrings.t("imports.desktop.reading_list"), null) { ProgressRing(null, size = IconSize.Transport) } }
        return
    }
    val askable = detail.tracks.filter { it.stage.askable }
    val missingNote = importMissingNote(mode)
    if (missingNote != null && askable.isNotEmpty()) {
        Rows { SettingRow(missingNote, null) }
    } else if (askable.isNotEmpty() && !list.getMissing && importGetMissingShown(mode)) {
        Rows {
            ActionRow(
                SoulColdStrings.pGrouped("imports.desktop.keep_now", askable.size),
                SoulColdStrings.t("imports.desktop.keep_now_line"),
                SoulColdStrings.t("imports.desktop.keep_now_button"),
                { model.getSongs(list.id, askable.map { it.key }) },
                enabled = !model.working,
            )
        }
    }
    val approver = model.overview?.approval?.by
    val keepLabel = rowKeepLabel(me, mode, approver)
    val asks = me?.abilities?.addToLibrary == AddToLibrary.Request
    Rows {
        detail.tracks.forEach { track ->
            val songId = track.songId
            val keepable = keepLabel != null && streaming && songId != null && track.libraryId == null &&
                (track.stage == ImportTrackState.Missing || track.stage == ImportTrackState.NotFound)
            TrackRow(track, streaming) {
                if (track.playable(list, me, mode)) RowAction(ROW_PLAY, { app.playImportList(list, songId) }, icon = SoulColdIcons.Play)
                if (keepable && keepLabel != null && songId != null) {
                    RowAction(keepLabel, { app.keepFromImport(list, songId, track.title, asks) })
                }
            }
        }
    }
}

@Composable
private fun TrackRow(track: ImportTrack, streaming: Boolean, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RowHeight.Regular).hoverLift(Corner.RowShape).padding(horizontal = RowInset, vertical = Space.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Column(Modifier.weight(1f)) {
            CutTxt(track.title, DesktopType.tableTitle)
            Txt(listOfNotNull(track.artist, track.album).filter(String::isNotBlank).joinToString(SoulColdStrings.t("imports.count.separator")), DesktopType.meta, SoulColdColors.TextMuted)
        }
        Column(Modifier.width(TrackStateWidth), horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                if (track.stage == ImportTrackState.Downloading) ProgressRing(track.progress?.toFloat(), size = IconSize.Inline)
                Txt(track.stage.label(streaming), DesktopType.meta, stateColor(track.stage, streaming), maxLines = 2, align = TextAlign.End)
            }
            shownOrNull(track.detail)?.let { Txt(it, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 2, align = TextAlign.End) }
        }
        action?.invoke()
    }
}

private val TrackStateWidth = 240.dp

@Composable
private fun stateColor(state: ImportTrackState, streaming: Boolean) = when (state) {
    ImportTrackState.Have, ImportTrackState.Done -> SoulColdColors.SignalGreen
    ImportTrackState.NotFound -> if (streaming) SoulColdColors.TextSecondary else SoulColdColors.SignalOrange
    ImportTrackState.Skipped -> SoulColdColors.SignalOrange
    else -> SoulColdColors.TextSecondary
}

@Composable
private fun TrickleSection(model: ImportModel, overview: ImportOverview, mode: OutsideMusic) {
    val trickle = overview.trickle
    val retries = importRetryShown(mode)
    Rows {
        SettingRow(trickle.title(), trickle.line()) {
            if (trickle.notFound > 0 && retries) RowAction(SoulColdStrings.t("imports.desktop.retry_not_found"), { model.retry() }, enabled = !model.working)
        }
        if (trickle.done + trickle.notFound + trickle.skipped > 0) {
            ActionRow(
                SoulColdStrings.t("imports.desktop.clear_finished"),
                SoulColdStrings.t("imports.desktop.clear_finished_line"),
                SoulColdStrings.t("action.clear"),
                model::clearFinished,
                enabled = !model.working,
            )
        }
    }
    trickle.current?.let { current -> Group(SoulColdStrings.t("imports.desktop.now")) { TrackRow(current, streaming = false) } }
    if (trickle.next.isNotEmpty()) {
        Group(SoulColdStrings.t("imports.desktop.next")) {
            trickle.shownNext().forEach { track ->
                TrackRow(track, streaming = false) { RowAction(SoulColdStrings.t("imports.desktop.skip"), { model.skip(track.key) }, enabled = !model.working) }
            }
        }
    }
    if (trickle.recent.isNotEmpty()) {
        Group(SoulColdStrings.t("imports.desktop.lately")) {
            trickle.recent.forEach { track ->
                TrackRow(
                    track,
                    streaming = false,
                    if (retries && (track.stage == ImportTrackState.NotFound || track.stage == ImportTrackState.Skipped)) {
                        { RowAction(SoulColdStrings.t("imports.desktop.try_again"), { model.retry(listOf(track.key)) }, enabled = !model.working) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
