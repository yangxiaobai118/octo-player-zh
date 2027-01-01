package app.soulcold.desktop.pages

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.IconSize
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SettingsSize
import app.soulcold.design.DesktopType
import app.soulcold.design.FocusRing
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.LocalPopups
import app.soulcold.design.MenuTitle
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.PopupPadding
import app.soulcold.design.RowHeight
import app.soulcold.design.SeparatorColor
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.design.hoverLift
import app.soulcold.desktop.AppState
import app.soulcold.desktop.home.DesktopHomeSections
import app.soulcold.home.DefaultHomeSections
import app.soulcold.home.HOME_SECTIONS_NOTE
import app.soulcold.home.HOME_SECTIONS_TITLE
import app.soulcold.home.HomeSectionEntry
import app.soulcold.home.RESET_HOME_SECTIONS
import app.soulcold.home.RESET_HOME_SECTIONS_ASK
import app.soulcold.home.RESET_HOME_SECTIONS_DETAIL
import app.soulcold.home.encodeHomeSections
import app.soulcold.home.homeSectionOrder
import app.soulcold.home.homeSectionsSummary
import app.soulcold.home.moveListedHomeSection
import app.soulcold.home.toggleHomeSection
import sh.calvin.reorderable.ReorderableColumn

// Settings' Home page: Home's shelves in their order, each row's handle
// dragging it to a new place and its switch showing or hiding it on Home.
// Every change is saved and reaches Home at once. Only the shelves this app
// draws are listed; the others keep their places in the saved order, which
// the phone shares. A quiet word on the card's title line puts the usual
// order back, after asking.
@Composable
internal fun HomeSectionsGroup(app: AppState, stored: String?) {
    val entries = remember(stored) { homeSectionOrder(stored) }
    val listed = entries.filter { it.section in DesktopHomeSections }
    fun save(next: List<HomeSectionEntry>) = app.settings.update { it.copy(appearance = it.appearance.copy(homeSections = encodeHomeSections(next))) }
    val popups = LocalPopups.current
    Column(Modifier.fillMaxWidth()) {
        val changed = entries != DefaultHomeSections
        // Reset's words end on the rows' value edge; its own padding reaches
        // past it, as its height reaches above and below the title's line.
        SettingsCard("Shelves", SoulColdIcons.Home, trailing = {
            TextAction(RESET_HOME_SECTIONS, modifier = Modifier.offset(x = Space.L), onClick = {
                popups.showCentred { close ->
                    MenuTitle(RESET_HOME_SECTIONS_ASK)
                    PopupPadding {
                        Txt(RESET_HOME_SECTIONS_DETAIL, DesktopType.body, SoulColdColors.TextPrimary, maxLines = 3)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.M, Alignment.End)) {
                            GlazeCapsule(null, "Cancel", close)
                            GlazeCapsule(null, "Reset", {
                                close()
                                app.settings.update { it.copy(appearance = it.appearance.copy(homeSections = null)) }
                            }, lit = true)
                        }
                    }
                }
            }, enabled = changed)
        }) {
            SettingRow(HOME_SECTIONS_TITLE, homeSectionsSummary(entries))
            ReorderableColumn(
                list = listed,
                onSettle = { from, to -> save(moveListedHomeSection(entries, DesktopHomeSections, from, to)) },
                modifier = Modifier.fillMaxWidth(),
            ) { index, entry, dragging ->
                key(entry.section) {
                    ReorderableItem {
                        val fill by animateColorAsState(SoulColdColors.Accent.copy(alpha = if (dragging) 0.12f else 0f), label = "lift")
                        Column(Modifier.background(fill)) {
                            if (index > 0) Hairline()
                            SectionRow(entry, { shown -> save(toggleHomeSection(entries, entry.section, shown)) }, Modifier.draggableHandle())
                        }
                    }
                }
            }
        }
        Txt(HOME_SECTIONS_NOTE, DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(start = RowInset, end = RowInset, top = Space.S), maxLines = 3)
    }
}

// One shelf: the handle that drags it, its name as Home shows it (dimmed
// while hidden), and the switch that shows or hides it. The whole row flips
// the switch.
@Composable
private fun SectionRow(entry: HomeSectionEntry, change: (Boolean) -> Unit, handle: Modifier) {
    Row(
        Modifier
            .settingsRow(entry.section.title, stable = "[each Home shelf]", id = "shelf-${settingsSlug(entry.section.title)}")
            .fillMaxWidth()
            .hoverLift()
            .toggleable(value = entry.shown, interactionSource = null, indication = FocusRing(Corner.RowShape), role = Role.Switch, onValueChange = change)
            .heightIn(min = RowHeight.Roomy)
            .padding(start = Space.S, end = RowInset, top = Space.S, bottom = Space.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Handle(handle)
        Txt(entry.section.title, DesktopType.body, if (entry.shown) SoulColdColors.TextPrimary else SoulColdColors.TextMuted, Modifier.weight(1f))
        SoulColdSwitch(entry.shown, change, Modifier.focusProperties { canFocus = false }.semantics { hideFromAccessibility() })
    }
}

// Two short lines to grab a row by.
@Composable
private fun Handle(modifier: Modifier) {
    val ink = SoulColdColors.TextMuted
    Box(
        modifier.size(ControlHeight.M).pointerHoverIcon(PointerIcon.Hand).semantics { contentDescription = "Reorder" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(width = IconSize.Table, height = SettingsSize.HandleLines)) {
            val stroke = SettingsSize.HandleStroke.toPx()
            listOf(stroke / 2, size.height - stroke / 2).forEach { y ->
                drawLine(ink, Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
            }
        }
    }
}

// One physical pixel between rows, in line with the words.
@Composable
private fun Hairline() {
    val onePixel = with(LocalDensity.current) { 1.toDp() }
    Box(Modifier.padding(horizontal = RowInset).fillMaxWidth().height(onePixel).background(SeparatorColor))
}
