package app.soulcold.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdSwitch
import app.soulcold.design.SoulColdType
import app.soulcold.design.raisedPanel

// A titled card with lines, as the Sound page draws its parts. The settings
// pages use the rows in `rows/` instead.

private val CardShape = RoundedCornerShape(20.dp)

@Composable
internal fun Card(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .raisedPanel(CardShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = SoulColdType.section, color = SoulColdColors.TextPrimary)
        content()
    }
}

@Composable
internal fun SwitchLine(
    label: String,
    detail: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = SoulColdType.bodySmall, color = if (enabled) SoulColdColors.TextPrimary else SoulColdColors.TextMuted)
            Text(detail, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
        }
        SoulColdSwitch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

// A setting and its current choice; tapping it opens the options.
@Composable
internal fun ChoiceLine(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary)
            Text(value, style = SoulColdType.caption, color = SoulColdColors.TextMuted)
        }
        Icon(painterResource(SoulColdIcons.Chevron), contentDescription = null, tint = SoulColdColors.TextMuted, modifier = Modifier.size(20.dp))
    }
}
