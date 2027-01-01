package app.soulcold.desktop.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.soulcold.design.CardEdge
import app.soulcold.design.CardFill
import app.soulcold.design.ControlHeight
import app.soulcold.design.Corner
import app.soulcold.design.DesktopType
import app.soulcold.design.FocusRing
import app.soulcold.design.FrameSize
import app.soulcold.design.LineSlider
import app.soulcold.design.LocalSoulColdSurfaces
import app.soulcold.design.LocalTabStops
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdInk
import app.soulcold.design.SliderLook
import app.soulcold.design.Space
import app.soulcold.design.TextAction
import app.soulcold.design.Txt
import app.soulcold.design.tabStop
import app.soulcold.radio.RadioDiscoveryMode
import app.soulcold.radio.SettingsDiscoveryConflict
import app.soulcold.radio.clampDiscoveryPercent
import app.soulcold.radio.discoveryRatioCopy
import app.soulcold.radio.discoveryRowLook
import app.soulcold.server.OutsideMusic
import app.soulcold.server.effectiveLibraryOnly
import app.soulcold.radio.snapDiscoveryPercent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val STEP_DEBOUNCE_MS = 250L

@Composable
fun DiscoverySliderControl(
    percent: Int,
    libraryOnly: Boolean,
    mode: OutsideMusic,
    where: String,
    onCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = "Discovery",
    showHeader: Boolean = true,
    conflict: SettingsDiscoveryConflict? = null,
    onApplyNow: (() -> Unit)? = null,
    settled: Any? = null,
) {
    val scope = rememberCoroutineScope()
    val locked = effectiveLibraryOnly(libraryOnly, mode)
    val rowsOff = LocalRowsOff.current
    var draftPercent by remember { mutableIntStateOf(clampDiscoveryPercent(percent)) }
    var debounceJob by remember { mutableStateOf<Job?>(null) }
    val sliderInteraction = remember { MutableInteractionSource() }
    val dragging by sliderInteraction.collectIsDraggedAsState()

    LaunchedEffect(percent, settled) {
        if (!dragging) draftPercent = clampDiscoveryPercent(percent)
    }

    val shownPercent = if (locked) 0 else draftPercent
    val look = discoveryRowLook(shownPercent, libraryOnly = libraryOnly, mode = mode, where = where)
    val ratioText = if (locked) look.helper else discoveryRatioCopy(draftPercent)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        if (showHeader) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (title != null) {
                    Txt(
                        title,
                        RowTitleWords,
                        if (locked) SoulColdColors.TextMuted else SoulColdColors.TextPrimary,
                    )
                }
                Txt(
                    look.value,
                    DesktopType.meta.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium),
                    if (locked) SoulColdColors.TextMuted else SoulColdColors.TextSecondary,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .alpha(if (locked) SoulColdInk.DisabledAlpha else 1f)
                .then(if (rowsOff) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            LineSlider(
                fraction = { shownPercent / 100f },
                onSeek = {
                    if (!locked) draftPercent = snapDiscoveryPercent((it * 100f).roundToInt())
                },
                modifier = Modifier.fillMaxWidth(),
                live = true,
                steps = 20,
                wheelStep = if (!locked && !rowsOff) 0.05f else null,
                look = SliderLook.Jewel,
                fill = SoulColdColors.Accent,
                interactionSource = sliderInteraction,
                label = if (!locked && !rowsOff) (title ?: "Discovery") else null,
                reading = { "$shownPercent%" },
                valueLabel = if (!locked) { f -> "${snapDiscoveryPercent((f * 100f).roundToInt())}%" } else null,
                onRelease = {
                    if (!locked) {
                        debounceJob?.cancel()
                        onCommit(draftPercent)
                    }
                },
                onCancel = {
                    debounceJob?.cancel()
                    draftPercent = clampDiscoveryPercent(percent)
                },
                onStep = {
                    if (!locked) {
                        debounceJob?.cancel()
                        debounceJob = scope.launch {
                            delay(STEP_DEBOUNCE_MS)
                            onCommit(draftPercent)
                        }
                    }
                },
            )
            if (locked) {
                Box(
                    Modifier
                        .matchParentSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            }
                        },
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .then(if (rowsOff) Modifier.clearAndSetSemantics { } else Modifier),
            horizontalArrangement = Arrangement.spacedBy(Space.Xs),
        ) {
            RadioDiscoveryMode.entries.forEach { mode ->
                DiscoveryModePill(
                    label = mode.label,
                    selected = shownPercent == mode.percent,
                    enabled = !locked,
                    onClick = {
                        debounceJob?.cancel()
                        draftPercent = mode.percent
                        onCommit(mode.percent)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        BasicText(
            text = ratioText,
            style = DesktopType.meta.copy(color = SoulColdColors.TextMuted),
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (conflict != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(Corner.ControlShape)
                    .background(CardFill, Corner.ControlShape)
                    .border(FrameSize.Hairline, CardEdge, Corner.ControlShape)
                    .padding(horizontal = Space.M, vertical = Space.S),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                Txt(
                    conflict.message,
                    DesktopType.meta,
                    SoulColdColors.TextSecondary,
                    Modifier.weight(1f),
                    maxLines = 2,
                )
                onApplyNow?.let { apply ->
                    TextAction(
                        "Apply now",
                        apply,
                        style = DesktopType.meta.copy(fontWeight = FontWeight.SemiBold),
                        insetY = Space.Xs,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveryModePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val light = LocalSoulColdSurfaces.current.light
    val fill = when {
        selected && enabled && hovered -> SoulColdColors.AccentHover
        selected && enabled -> SoulColdColors.Accent
        selected -> SoulColdColors.TextPrimary.copy(alpha = 0.10f)
        light -> SoulColdColors.SurfaceRaised
        else -> SoulColdColors.TextPrimary.copy(alpha = if (hovered && enabled) 0.12f else 0.06f)
    }
    val edge = when {
        selected && enabled -> Color.Transparent
        light && hovered && enabled -> SoulColdColors.Edge
        light -> SoulColdColors.Edge.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val ink = when {
        selected && enabled -> SoulColdColors.OnAccent
        !enabled -> SoulColdColors.TextMuted
        hovered -> SoulColdColors.TextPrimary
        else -> SoulColdColors.TextSecondary
    }
    Box(
        modifier
            .height(ControlHeight.S)
            .alpha(if (enabled) 1f else SoulColdInk.DisabledAlpha)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .border(FrameSize.Hairline, edge, CircleShape)
            .hoverable(interaction)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .tabStop(LocalTabStops.current && enabled)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interaction,
                indication = FocusRing(CircleShape),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Space.Xs),
        contentAlignment = Alignment.Center,
    ) {
        Txt(
            label,
            DesktopType.meta.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            ink,
            control = true,
        )
    }
}
