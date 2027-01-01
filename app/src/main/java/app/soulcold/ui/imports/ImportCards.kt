// The cards and sheets of Bring your music on the phone: the heads-up sheet a service tile opens
// before anything leaves the app (where it goes, the four steps on TuneMyMusic, what to bring back,
// and Open TuneMyMusic or Not now), the Keep copies here card in each of its states, and the sheet
// for picking which lists keep copies. Words come from the shared model and the catalog.
package app.soulcold.ui.imports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassSheet
import app.soulcold.design.GlazeButton
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.SoulColdType
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.ImportListSummary
import app.soulcold.ui.common.AnswerButtons
import app.soulcold.ui.common.BrandMarkImage
import app.soulcold.ui.settings.rows.SettingsGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.clearAndSetSemantics

const val HEADS_UP_OPEN_TAG = "import-headsup-open"
const val HEADS_UP_NOT_NOW_TAG = "import-headsup-not-now"
const val KEEP_CARD_TAG = "import-keep-card"

@Composable
fun HeadsUpSheet(step: ImportStep, onOpen: () -> Unit, onNotNow: () -> Unit) {
    val heads = step as? ImportStep.HeadsUp
    var shown by remember { mutableStateOf(heads) }
    if (heads != null) shown = heads
    GlassSheet(visible = heads != null, onDismiss = onNotNow, tall = true, scrolls = false) {
        shown?.let { HeadsUpContent(importGuide(it.service, GuidePlatform.Android), it, onOpen, onNotNow) }
    }
}

@Composable
fun ColumnScope.HeadsUpContent(guide: ImportGuide, heads: ImportStep.HeadsUp, onOpen: () -> Unit, onNotNow: () -> Unit) {
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            brandMark(heads.service.id)?.let { BrandMarkImage(it, side = 32.dp) }
            Text(guide.title, style = SoulColdType.headline, color = SoulColdColors.TextPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        }
        Text(guide.line, style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(SoulColdStrings.t("imports.page.on_tunemymusic"), style = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold), color = SoulColdColors.TextSecondary)
            guide.steps.forEachIndexed { index, words -> NumberedStep(index + 1, words) }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SoulColdColors.TextPrimary.copy(alpha = 0.04f)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(guide.back, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(SoulColdColors.TextPrimary.copy(alpha = 0.08f)))
    AnswerButtons(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        first = { AccentButton(guide.open, onClick = onOpen, size = ButtonSize.Medium, fill = SoulColdColors.Accent, modifier = it.testTag(HEADS_UP_OPEN_TAG), wrap = true) },
        second = { GlazeButton(guide.notNow, onNotNow, size = ButtonSize.Medium, modifier = it.testTag(HEADS_UP_NOT_NOW_TAG), wrap = true) },
    )
}

@Composable
private fun NumberedStep(number: Int, words: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(22.dp).background(SoulColdColors.AccentTonal, CircleShape), contentAlignment = Alignment.Center) {
            Text(grouped(number), style = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold), color = SoulColdColors.TextPrimary)
        }
        Text(words, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary, modifier = Modifier.weight(1f))
    }
}

@Composable
fun KeepCardView(card: KeepCard, keepAll: () -> Unit, pickLists: () -> Unit, pause: () -> Unit, resume: () -> Unit, stop: () -> Unit, working: Boolean) {
    SettingsGroup(Modifier.padding(vertical = 8.dp).testTag(KEEP_CARD_TAG)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(KEEP_CARD_TITLE, style = SoulColdType.body, color = SoulColdColors.TextPrimary, modifier = Modifier.semantics { heading() })
            if (card is KeepCard.Progress) {
                card.statusWords()?.let { Text(it, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary) }
                KeepMeter(card.fraction())
            }
            Text(card.line(), style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            when (card) {
                is KeepCard.Ready -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentButton(card.keepAllLabel(), keepAll, Modifier.fillMaxWidth(), enabled = !working, size = ButtonSize.Medium, wrap = true)
                    GlazeButton(KEEP_PICK_LISTS, pickLists, Modifier.fillMaxWidth(), size = ButtonSize.Small, wrap = true)
                }
                is KeepCard.Approval -> AccentButton(card.askLabel(), keepAll, Modifier.fillMaxWidth(), enabled = !working, size = ButtonSize.Medium, wrap = true)
                is KeepCard.Progress -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlazeButton(if (card.paused) KEEP_RESUME else KEEP_PAUSE, if (card.paused) resume else pause, Modifier.weight(1f), enabled = !working, size = ButtonSize.Small, wrap = true)
                    GlazeButton(KEEP_STOP, stop, Modifier.weight(1f), enabled = !working, size = ButtonSize.Small, wrap = true)
                }
                is KeepCard.Asked -> GlazeButton(KEEP_STOP, stop, Modifier.fillMaxWidth(), enabled = !working, size = ButtonSize.Small, wrap = true)
                is KeepCard.Full, is KeepCard.Done, is KeepCard.Off -> Unit
            }
        }
    }
}

@Composable
private fun KeepMeter(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(SoulColdColors.TextMuted.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(4.dp).background(SoulColdColors.Accent))
    }
}

@Composable
fun PickListsSheet(visible: Boolean, lists: List<ImportListSummary>, working: Boolean, cleanOnly: Boolean = false, onKeep: (ImportListSummary, Boolean) -> Unit, onDone: () -> Unit) {
    GlassSheet(visible = visible, onDismiss = onDone, tall = true, scrolls = false) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(KEEP_PICK_LISTS, style = SoulColdType.headline, color = SoulColdColors.TextPrimary, modifier = Modifier.semantics { heading() })
            Text(SoulColdStrings.t("imports.page.pick_line"), style = SoulColdType.bodySmall, color = SoulColdColors.TextSecondary)
            lists.filter { it.matchedUtc != null && !it.gone }.forEach { list ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(value = list.getMissing, enabled = !working, role = Role.Switch) { onKeep(list, it) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(list.name, style = SoulColdType.body, color = SoulColdColors.TextPrimary, maxLines = 2)
                        Text(list.countsLine(cleanOnly), style = SoulColdType.caption, color = SoulColdColors.TextMuted)
                    }
                    SoulColdSwitch(list.getMissing, { onKeep(list, it) }, Modifier.clearAndSetSemantics {}, enabled = !working)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp)) {
            AccentButton(SoulColdStrings.t("action.done"), onDone, Modifier.fillMaxWidth(), size = ButtonSize.Medium, fill = SoulColdColors.Accent, wrap = true)
        }
    }
}
