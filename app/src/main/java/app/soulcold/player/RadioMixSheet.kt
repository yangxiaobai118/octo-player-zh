package app.soulcold.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.soulcold.catalog.TrackEntity
import app.soulcold.design.AccentButton
import app.soulcold.design.ButtonSize
import app.soulcold.design.GlassSheet
import app.soulcold.design.LocalSoulColdSurfaces
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.Spinner
import app.soulcold.radio.ActiveRadioSession
import app.soulcold.server.OutsideMusic
import app.soulcold.radio.clampDiscoveryPercent
import app.soulcold.radio.effectiveDiscoveryPercent
import app.soulcold.radio.radioDiscoveryLabel
import app.soulcold.ui.settings.DiscoverySliderControl

private val NoticeShape = RoundedCornerShape(12.dp)

internal fun radioMixBarLabel(percent: Int): String {
    val clamped = clampDiscoveryPercent(percent)
    val label = radioDiscoveryLabel(clamped)
    val value = if (label.endsWith("%")) label else "$label ($clamped%)"
    return "Radio mix · $value"
}

@Composable
fun RadioMixSheet(
    visible: Boolean,
    session: ActiveRadioSession<TrackEntity>?,
    globalPercent: Int,
    libraryOnly: Boolean,
    mode: OutsideMusic,
    onRetune: (Int) -> Unit,
    onSaveDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(visible, session) {
        if (visible && session == null) onDismiss()
    }
    var lastSession by remember { mutableStateOf(session) }
    if (session != null) lastSession = session

    GlassSheet(visible = visible && session != null, onDismiss = onDismiss) {
        val shown = session ?: lastSession ?: return@GlassSheet
        val effective = effectiveDiscoveryPercent(globalPercent, shown.overridePercent, libraryOnly)
        val overridden = !libraryOnly && shown.overridePercent != null
        val statusText = when {
            libraryOnly -> "Library only"
            overridden -> "This radio: $effective%"
            else -> "Default mix"
        }
        val light = LocalSoulColdSurfaces.current.light
        val statusFill = if (overridden) {
            SoulColdColors.AccentTonal
        } else if (light) {
            SoulColdColors.BackgroundTertiary
        } else {
            SoulColdColors.TextPrimary.copy(alpha = 0.08f)
        }
        val statusInk = if (overridden) SoulColdColors.AccentWords else SoulColdColors.TextSecondary

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Radio mix",
                        style = SoulColdType.section,
                        color = SoulColdColors.TextPrimary,
                        maxLines = 1,
                    )
                    if (shown.sourceName.isNotBlank()) {
                        Text(
                            text = shown.sourceName,
                            style = SoulColdType.caption,
                            color = SoulColdColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (shown.isRetuning) {
                    Spinner(size = 14.dp, color = SoulColdColors.TextMuted)
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(statusFill, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusText,
                        style = SoulColdType.caption.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        color = statusInk,
                        maxLines = 1,
                    )
                }
            }

            DiscoverySliderControl(
                percent = effective,
                libraryOnly = libraryOnly,
                mode = mode,
                onCommit = onRetune,
                title = "Discovery",
                settled = shown.retuneGen to shown.isRetuning,
            )

            shown.shownNotice?.let { notice ->
                val noticeFill = if (light) SoulColdColors.BackgroundTertiary else SoulColdColors.TextPrimary.copy(alpha = 0.06f)
                val noticeEdge = if (light) SoulColdColors.Edge else SoulColdColors.TextPrimary.copy(alpha = 0.10f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NoticeShape)
                        .background(noticeFill, NoticeShape)
                        .border(1.dp, noticeEdge, NoticeShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painterResource(SoulColdIcons.Info),
                        contentDescription = null,
                        tint = SoulColdColors.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = notice,
                        style = SoulColdType.caption,
                        color = SoulColdColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val canSaveDefault = shown.overridePercent != null && shown.overridePercent != globalPercent && !libraryOnly
            if (canSaveDefault) {
                AccentButton(
                    text = "Save as default",
                    onClick = onSaveDefault,
                    size = ButtonSize.Medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
