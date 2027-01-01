// The Keep copies here card on the desktop, at the top of Your lists and under a send's result: the
// shared KeepCard state (decided in the Family web page's order) in its words, the bar while copies
// are being kept, and the one action each state offers: keep them all, ask the approver, or stop
// and pause or resume. The words are read when the card is drawn.
package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.DesktopType
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.Glyph
import app.soulcold.design.IconSize
import app.soulcold.design.MeterLine
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.ui.imports.ImportModel
import app.soulcold.ui.imports.KEEP_CARD_TITLE
import app.soulcold.ui.imports.KEEP_PAUSE
import app.soulcold.ui.imports.KEEP_PICK_LISTS
import app.soulcold.ui.imports.KEEP_RESUME
import app.soulcold.ui.imports.KEEP_STOP
import app.soulcold.ui.imports.KeepCard
import app.soulcold.ui.imports.askLabel
import app.soulcold.ui.imports.fraction
import app.soulcold.ui.imports.keepAllLabel
import app.soulcold.ui.imports.line
import app.soulcold.ui.imports.statusWords

@Composable
internal fun KeepCopiesCard(model: ImportModel, card: KeepCard, pickLists: (() -> Unit)? = null) {
    val done = card is KeepCard.Done
    Card {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = RowInset, vertical = Space.L).testTag(KEEP_CARD_TAG),
            verticalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                Glyph(if (done) SoulColdIcons.Check else SoulColdIcons.Downloaded, size = IconSize.Inline, tint = if (done) SoulColdColors.SignalGreen else SoulColdColors.Accent)
                Txt(KEEP_CARD_TITLE, DesktopType.emphasis, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 2)
            }
            if (card is KeepCard.Progress) {
                MeterLine(card.fraction())
                card.statusWords()?.let { Txt(it, DesktopType.meta, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE) }
            }
            Txt(card.line(), DesktopType.body, SoulColdColors.TextSecondary, maxLines = Int.MAX_VALUE)
            when (card) {
                is KeepCard.Ready -> ImportButtons {
                    AccentButton(card.keepAllLabel(), model::keepAll, enabled = !model.working, size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
                    pickLists?.let { RowAction(KEEP_PICK_LISTS, it) }
                }
                is KeepCard.Approval -> ImportButtons {
                    AccentButton(card.askLabel(), model::keepAll, enabled = !model.working, size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
                }
                is KeepCard.Progress -> ImportButtons {
                    GlazeCapsule(null, if (card.paused) KEEP_RESUME else KEEP_PAUSE, if (card.paused) model::resume else model::pause, enabled = !model.working)
                    RowAction(KEEP_STOP, model::stopKeeping, enabled = !model.working)
                }
                is KeepCard.Asked -> ImportButtons {
                    RowAction(KEEP_STOP, model::stopKeeping, enabled = !model.working)
                }
                is KeepCard.Full, is KeepCard.Done, is KeepCard.Off -> Unit
            }
        }
    }
}

const val KEEP_CARD_TAG = "keep-card"
