package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.soulcold.design.AccentSwatch
import app.soulcold.design.AccentSwatches
import app.soulcold.design.DesktopType
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdTooltip
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.FixedAccents
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.accentHelp
import app.soulcold.theme.themedAccent

// The accent picker: a circle for each accent and one for the playing
// cover's, the chosen one checked and ringed, each named on hover, and a
// line naming the chosen one and saying what it colors.
@Composable
internal fun AccentRow(chosen: AccentChoice, active: ThemeChoice, onPick: (AccentChoice) -> Unit) {
    val strings = LocalSoulColdStrings.current
    Column(Modifier.settingsRow(ACCENT_COLOR).fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L)) {
        Txt(strings["settings.accent_color"], RowTitleWords, SoulColdColors.TextPrimary)
        AccentSwatches(
            swatches = AccentChoice.entries.map { choice ->
                AccentSwatch(choice.label, choice.argb?.let { Color(themedAccent(active, choice, null)) }, selected = choice == chosen)
            },
            onPick = { onPick(AccentChoice.entries[it]) },
            spectrum = FixedAccents.drop(1).map { Color(it.argb!!) },
            modifier = Modifier.fillMaxWidth().padding(top = Space.S),
            wrap = { label, content -> SoulColdTooltip(label) { content() } },
        )
        Txt("${chosen.label}: ${accentHelp(chosen, active)}", DesktopType.meta, SoulColdColors.TextMuted, Modifier.padding(top = Space.Xs), maxLines = 3)
    }
}

const val ACCENT_COLOR = "Accent color"
