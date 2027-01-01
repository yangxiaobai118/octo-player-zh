package app.soulcold.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdType
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.AppLook
import app.soulcold.theme.LocalMaterialArtSeed
import app.soulcold.theme.MATERIAL_LOOK
import app.soulcold.theme.MaterialColorSettings
import app.soulcold.theme.ResolvedPalette
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.isSystemDark
import app.soulcold.theme.rememberMaterialKit
import app.soulcold.ui.settings.rows.NoteRow
import app.soulcold.theme.ThemeStore
import app.soulcold.theme.activeTheme
import app.soulcold.theme.matchHelp
import app.soulcold.theme.resolvePalette
import app.soulcold.ui.settings.rows.RowFrame
import app.soulcold.ui.settings.rows.SwitchRow

private const val ROOMY_TEXT_SCALE = 1.3f

/** Three theme cards to a row, or two once text is set more than 30% larger, so each name keeps room for its longest word. */
internal fun themeCardsPerRow(fontScale: Float): Int = if (fontScale > ROOMY_TEXT_SCALE) 2 else 3

private val CardShape = RoundedCornerShape(12.dp)
private val MiniPageHeight = 56.dp
private val SmallestName = 9.sp
private val NameStep = 0.5.sp

// Appearance's theme card: a small page for each theme, three to a row (two with large text), the
// one showing ringed in the accent with its name on an accent strip and a
// check, and under them the switch that follows the phone's light and dark.
// `onNameLayout` hears how each name was laid out.
@Composable
fun ThemePicker(
    store: ThemeStore,
    deviceDark: Boolean,
    onNameLayout: (ThemeChoice, TextLayoutResult) -> Unit = { _, _ -> },
    onMaterialNameLayout: (TextLayoutResult) -> Unit = {},
) {
    val settings by store.settings.collectAsState()
    val look by store.look.collectAsState()
    val materialColor by store.materialColor.collectAsState()
    val materialArt = LocalMaterialArtSeed.current
    val material = look == AppLook.Material
    val active = activeTheme(settings, deviceDark).takeIf { !material }
    val perRow = themeCardsPerRow(LocalDensity.current.fontScale)
    Column {
        RowFrame(SettingsIndex.Theme) {
            Column(Modifier.weight(1f)) {
                Text(SettingsIndex.Theme.title, style = SoulColdType.body, color = SoulColdColors.TextPrimary)
                Column(
                    Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeChoice.entries.chunked(perRow).forEach { row ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { theme ->
                                ThemeCard(
                                    theme = theme,
                                    selected = theme == active,
                                    tag = when {
                                        material || !settings.match -> null
                                        theme == settings.light -> SoulColdStrings.t("theme.day")
                                        theme == settings.dark -> SoulColdStrings.t("theme.night")
                                        else -> null
                                    },
                                    onPick = { store.pick(theme, deviceDark) },
                                    onNameLayout = onNameLayout,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                            val offered = AppLook.materialOffered && row.last() == ThemeChoice.entries.last()
                            if (offered) {
                                val previewDark = if (material || settings.match) deviceDark else isSystemDark(fallback = deviceDark)
                                MaterialCard(
                                    selected = material,
                                    color = materialColor,
                                    artSeed = materialArt,
                                    onPick = { store.pickLook(AppLook.Material) },
                                    deviceDark = previewDark,
                                    onNameLayout = onMaterialNameLayout,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                            repeat(perRow - row.size - (if (offered) 1 else 0)) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        if (material) NoteRow(SoulColdStrings.t("theme.material_help")) else SwitchRow(
            SettingsIndex.MatchSystem,
            checked = settings.match,
            onChange = { store.setMatch(it, deviceDark) },
            helper = matchHelp(settings),
        )
    }
}

// A check drawn as a stroke, the way the accent swatches draw theirs.
@Composable
private fun CheckMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val check = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.28f)
        }
        drawPath(check, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun MaterialCard(
    selected: Boolean,
    color: MaterialColorSettings,
    artSeed: Int?,
    onPick: () -> Unit,
    deviceDark: Boolean,
    onNameLayout: (TextLayoutResult) -> Unit,
    modifier: Modifier,
) {
    val kit = rememberMaterialKit(color, artSeed, deviceDark)
    PreviewCard(MATERIAL_LOOK, kit.palette, selected, tag = null, onPick, onNameLayout = onNameLayout, modifier)
}

// One theme: its page in its own colors with a card on it and three dots
// (accent, second and third colors), and its name under.
@Composable
private fun ThemeCard(
    theme: ThemeChoice,
    selected: Boolean,
    tag: String?,
    onPick: () -> Unit,
    onNameLayout: (ThemeChoice, TextLayoutResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = remember(theme) { resolvePalette(theme, AccentChoice.SoulCold, null, false) }
    PreviewCard(theme.label, palette, selected, tag, onPick, { onNameLayout(theme, it) }, modifier)
}

@Composable
private fun PreviewCard(
    name: String,
    palette: ResolvedPalette,
    selected: Boolean,
    tag: String?,
    onPick: () -> Unit,
    onNameLayout: (TextLayoutResult) -> Unit,
    modifier: Modifier,
) {
    val ring = if (selected) SoulColdColors.Accent else SoulColdColors.Edge
    Column(
        modifier
            .clip(CardShape)
            .border(if (selected) 2.dp else 1.dp, ring, CardShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = name },
    ) {
        Box(Modifier.fillMaxWidth().height(MiniPageHeight).background(Color(palette.page))) {
            Box(
                Modifier
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(palette.card))
                    .border(1.dp, Color(palette.edge), RoundedCornerShape(6.dp)),
            ) {
                if (tag != null) {
                    Text(
                        tag,
                        style = SoulColdType.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color(palette.text),
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                    )
                }
            }
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(palette.accents.accent, palette.complement, palette.third).forEach { dot ->
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(dot)))
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(if (selected) SoulColdColors.Accent else SoulColdColors.SurfaceRaised)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val checkSize = if (LocalDensity.current.fontScale > ROOMY_TEXT_SCALE) 18.dp else 14.dp
            if (selected) CheckMark(SoulColdColors.OnAccent, Modifier.size(checkSize))
            val labelStyle = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold)
            Text(
                name,
                style = labelStyle,
                color = if (selected) SoulColdColors.OnAccent else SoulColdColors.TextPrimary,
                maxLines = 2,
                autoSize = WholeWordsAutoSize(smallest = SmallestName, largest = SoulColdType.caption.fontSize, step = NameStep),
                onTextLayout = onNameLayout,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * A name's size: the largest from [largest] down to [smallest], in [step]s, at which it fits its
 * lines with no word split across two, so a long name wraps at a space instead of shrinking or
 * breaking mid-word. [smallest] when no size does.
 */
internal data class WholeWordsAutoSize(val smallest: TextUnit, val largest: TextUnit, val step: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var size = largest.value
        while (size > smallest.value) {
            if (performLayout(constraints, text, size.sp).keepsWordsWhole()) return size.sp
            size -= step.value
        }
        return smallest
    }
}

/** Whether the text fits its width and lines with every line ending at a space or a hyphen. */
internal fun TextLayoutResult.keepsWordsWhole(): Boolean {
    if (didOverflowWidth || didOverflowHeight) return false
    val words = layoutInput.text.text
    return (0 until lineCount - 1).all { line ->
        val end = getLineEnd(line)
        end <= 0 || end >= words.length || words[end - 1].isWhitespace() || words[end - 1] == '-' || words[end].isWhitespace()
    }
}
