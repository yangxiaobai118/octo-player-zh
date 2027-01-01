// Bring your music on the desktop: a tile for each service with its mark, which opens the
// heads-up sheet first (HeadsUpSheet.kt); only the sheet's Open TuneMyMusic leaves the app. Then
// the wait for the file it saves, which comes back by the file window, a drop on the page or a
// pasted list, and what the server made of it: the result, and the Keep copies here card.
package app.soulcold.desktop.pages

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.CardEdge
import app.soulcold.design.DesktopType
import app.soulcold.design.GlassField
import app.soulcold.design.Glyph
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.LocalPopups
import app.soulcold.design.MenuTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdDuration
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdInk
import app.soulcold.design.PopupHost
import app.soulcold.design.PopupPadding
import app.soulcold.design.ProgressRing
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.design.motionScale
import app.soulcold.design.soulcoldTween
import app.soulcold.desktop.AppState
import app.soulcold.desktop.imports.chooseImportFile
import app.soulcold.desktop.imports.sendImportFile
import app.soulcold.desktop.ui.BrandMarkImage
import app.soulcold.desktop.ui.TileMarkSize
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.ImportServiceLink
import app.soulcold.subsonic.ImportServices
import app.soulcold.ui.imports.BRING_MORE
import app.soulcold.ui.imports.IMPORT
import app.soulcold.ui.imports.ImportModel
import app.soulcold.ui.imports.ImportStep
import app.soulcold.ui.imports.OPEN_THE_LIST
import app.soulcold.ui.imports.OPEN_TUNEMYMUSIC_AGAIN
import app.soulcold.ui.imports.PASTED_LIST_NAME
import app.soulcold.ui.imports.PASTE_A_LIST
import app.soulcold.ui.imports.PASTE_LINE
import app.soulcold.ui.imports.ROW_PLAY
import app.soulcold.ui.imports.SHOW_THE_STEPS
import app.soulcold.ui.imports.USE_A_FILE
import app.soulcold.ui.imports.USE_DOWNLOADED_FILE
import app.soulcold.ui.imports.WAITING_ANY_LINE
import app.soulcold.ui.imports.WHERE_LINE
import app.soulcold.ui.imports.WHERE_TITLE
import app.soulcold.ui.imports.ADD_THE_LIST
import app.soulcold.ui.imports.brandMark
import app.soulcold.ui.imports.service
import app.soulcold.ui.imports.waitingLine
import app.soulcold.ui.imports.waitingTitle
import kotlinx.coroutines.launch

internal fun getDetail(model: ImportModel): String = stepDetail(model.step)

private fun stepDetail(step: ImportStep): String = when (step) {
    ImportStep.Choose -> SoulColdStrings.t("imports.desktop.get_detail")
    is ImportStep.Waiting -> waitingTitle(step.service)
    is ImportStep.Sending -> SoulColdStrings.t("imports.desktop.sending", "file" to step.name)
    is ImportStep.Sent -> SoulColdStrings.t("imports.sent")
    is ImportStep.HeadsUp -> stepDetail(step.from)
}

@Composable
internal fun GetMyMusicSection(app: AppState, model: ImportModel, services: ImportServices) {
    val scope = rememberCoroutineScope()
    val popups = LocalPopups.current
    val step = model.step
    val pickFile: () -> Unit = { scope.launch { chooseImportFile()?.let { sendImportFile(scope, model, it) } } }
    val paste = { askToPaste(popups, model) }
    val grid = @Composable {
        val choosing = step == ImportStep.Choose || (step as? ImportStep.HeadsUp)?.from == ImportStep.Choose
        Column(Modifier.padding(horizontal = RowInset), verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
            Txt(if (choosing) WHERE_TITLE else SoulColdStrings.t("imports.desktop.pick_another"), DesktopType.emphasis, SoulColdColors.TextPrimary, maxLines = 2)
            if (choosing) Txt(WHERE_LINE, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
        }
        ServiceGrid(services.services, chosen = step.service?.id, enabled = step !is ImportStep.Sending, onPick = model::choose)
    }
    StepContent(app, model, step, grid, pickFile, paste)
}

@Composable
private fun StepContent(app: AppState, model: ImportModel, step: ImportStep, grid: @Composable () -> Unit, pickFile: () -> Unit, paste: () -> Unit) {
    when (step) {
        ImportStep.Choose -> {
            grid()
            Said(model)
            Group(SoulColdStrings.t("imports.desktop.have_file")) {
                ActionRow(USE_A_FILE, SoulColdStrings.t("imports.desktop.file_kinds"), SoulColdStrings.t("imports.desktop.choose_file"), pickFile)
                ActionRow(PASTE_A_LIST, PASTE_LINE, SoulColdStrings.t("imports.desktop.paste"), paste)
            }
        }
        is ImportStep.Waiting -> {
            WaitingCard(model, step.service, pickFile, paste)
            grid()
        }
        is ImportStep.Sending -> {
            Rows {
                SettingRow(SoulColdStrings.t("imports.desktop.sending", "file" to step.name), SoulColdStrings.t("imports.desktop.sending_line")) {
                    ProgressRing(null, size = IconSize.Transport)
                }
            }
            grid()
        }
        is ImportStep.Sent -> {
            SentCard(app, model, step)
            grid()
        }
        is ImportStep.HeadsUp -> StepContent(app, model, step.from, grid, pickFile, paste)
    }
}

@Composable
private fun WaitingCard(model: ImportModel, service: ImportServiceLink?, pickFile: () -> Unit, paste: () -> Unit) {
    Card {
        Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                service?.let { brandMark(it.id) }?.let { BrandMarkImage(it, TileMarkSize) }
                Txt(waitingTitle(service), DesktopType.emphasis, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 2)
            }
            Txt(service?.let(::waitingLine) ?: WAITING_ANY_LINE, DesktopType.body, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
            Txt(SoulColdStrings.t("imports.desktop.drop_here"), DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            ImportButtons {
                AccentButton(USE_DOWNLOADED_FILE, pickFile, size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
                GlazeCapsule(null, PASTE_A_LIST, paste)
            }
            ImportButtons {
                if (service != null) {
                    RowAction(SHOW_THE_STEPS, model::showSteps, icon = SoulColdIcons.Info)
                    RowAction(OPEN_TUNEMYMUSIC_AGAIN, { model.openExport(service) }, icon = SoulColdIcons.Globe)
                }
                RowAction(SoulColdStrings.t("imports.desktop.pick_another"), model::backToServices)
            }
        }
    }
    Said(model)
}

@Composable
private fun SentCard(app: AppState, model: ImportModel, step: ImportStep.Sent) {
    val mode = app.outsideMusic
    val me = app.importsMe
    val result = model.resultCard(mode, me)
    val notice = model.approvalNotice(mode, me)
    val playable = model.overview?.lists.orEmpty().filter { it.id in step.listIds }.playableBiggest()
    Card {
        Column(Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L), verticalArrangement = Arrangement.spacedBy(Space.M)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                Glyph(SoulColdIcons.Check, size = IconSize.Inline, tint = SoulColdColors.SignalGreen)
                Txt(result?.title ?: step.message, DesktopType.emphasis, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 3)
            }
            if (result != null) {
                Txt(result.line, DesktopType.body, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
                Txt(step.message, DesktopType.meta, SoulColdColors.TextMuted, maxLines = Int.MAX_VALUE)
            }
            notice?.let { Txt(it, DesktopType.body, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE) }
            ImportButtons {
                if (playable != null) {
                    AccentButton(ROW_PLAY, { app.playImportList(playable, null) }, size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
                    GlazeCapsule(null, OPEN_THE_LIST, { app.openImportList(playable) })
                } else {
                    AccentButton(SoulColdStrings.t("imports.desktop.see_lists"), { showSection(IMPORT, "lists") }, size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
                }
                GlazeCapsule(null, BRING_MORE, model::backToServices)
            }
        }
    }
    model.keepCard(mode, me)?.let { KeepCopiesCard(model, it, pickLists = { showSection(IMPORT, "lists") }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImportButtons(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.M), verticalArrangement = Arrangement.spacedBy(Space.M)) { content() }
}

private val TileMin = 188.dp
private val TileShape = RoundedCornerShape(12.dp)
private val TileType = DesktopType.emphasis.copy(fontSize = 15.sp)
private val TileRing = 1.5.dp
private val TileGap = 10.dp

@Composable
private fun ServiceGrid(services: List<ImportServiceLink>, chosen: String?, enabled: Boolean, onPick: (ImportServiceLink) -> Unit) {
    if (services.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = Space.M
        val columns = ((maxWidth + gap) / (TileMin + gap)).toInt().coerceIn(2, 5)
        val width = (maxWidth - gap * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            services.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { service ->
                        ServiceTile(service, service.id == chosen, enabled, Modifier.width(width)) { onPick(service) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceTile(service: ImportServiceLink, chosen: Boolean, enabled: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val motion = motionScale()
    val ring by animateColorAsState(if (chosen) SoulColdColors.Accent else CardEdge, soulcoldTween(motion, SoulColdDuration.Fill), label = "tile-ring")
    val mark = brandMark(service.id)
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(TileShape)
            .border(if (chosen) TileRing else 1.dp, ring, TileShape)
            .hoverLift(TileShape)
            .alpha(if (enabled) 1f else SoulColdInk.DisabledAlpha)
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(selected = chosen, enabled = enabled, role = Role.RadioButton, onClick = onPick)
            .testTag("service-${service.id}"),
    ) {
        Row(
            Modifier.align(Alignment.CenterStart).padding(start = Space.L, end = Space.Xxl, top = Space.M, bottom = Space.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (mark != null) {
                BrandMarkImage(mark, TileMarkSize, Modifier.testTag("mark-${service.id}"))
                Spacer(Modifier.width(TileGap))
            }
            BasicText(
                service.name,
                style = TileType.copy(color = SoulColdColors.TextPrimary),
                maxLines = 2,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = TileType.fontSize),
            )
        }
        if (chosen) Glyph(SoulColdIcons.Check, Modifier.align(Alignment.TopEnd).padding(8.dp), size = 14.dp, tint = SoulColdColors.Accent, exact = true)
    }
}

internal fun askToPaste(popups: PopupHost, model: ImportModel) {
    popups.showCentred(width = 520.dp, scrim = true) { close ->
        var text by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        Row(
            Modifier.fillMaxWidth().padding(end = Space.L),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { MenuTitle(PASTE_A_LIST) }
            IconAction(SoulColdIcons.Close, SoulColdStrings.t("action.close"), close, size = 32.dp, iconSize = IconSize.Toolbar)
        }
        PopupPadding {
            Txt(PASTE_LINE, DesktopType.meta, SoulColdColors.TextMuted, maxLines = 2)
            GlassField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = SoulColdStrings.t("imports.desktop.paste_name", "list" to PASTED_LIST_NAME))
            GlassField(text, { text = it }, Modifier.fillMaxWidth(), placeholder = SoulColdStrings.t("imports.desktop.paste_example"), lines = 9)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                GlazeCapsule(null, SoulColdStrings.t("action.cancel"), close)
                GlazeCapsule(SoulColdIcons.Add, ADD_THE_LIST, {
                    close()
                    model.sendText(text, name.trim())
                }, lit = true, enabled = text.isNotBlank())
            }
        }
    }
}
