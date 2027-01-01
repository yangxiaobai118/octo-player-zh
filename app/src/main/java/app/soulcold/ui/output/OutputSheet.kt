package app.soulcold.ui.output

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.soulcold.design.SoulColdColors
import app.soulcold.design.OverArt
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.SoulColdType
import app.soulcold.design.SelectedFill
import app.soulcold.output.DeviceShape
import app.soulcold.output.OutputChoice
import app.soulcold.output.OutputDevice
import app.soulcold.output.OutputFamily
import app.soulcold.output.Outputs
import app.soulcold.output.openSystemOutputs
import app.soulcold.player.PlayerSettings
import app.soulcold.connect.AndroidConnect
import app.soulcold.ui.connect.SoulColdDevicesSection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class OutputsViewModel @Inject constructor(private val outputs: Outputs, settings: PlayerSettings, private val connect: AndroidConnect) : ViewModel() {
    val devices: StateFlow<List<OutputDevice>> = outputs.devices
    val current: StateFlow<OutputChoice> = outputs.current
    val searching: StateFlow<Boolean> = outputs.searching
    val renderersOn: StateFlow<Boolean> =
        settings.prefs.map { it.castRenderers }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val families: Set<OutputFamily> get() = outputs.families

    val controlling: StateFlow<String?> = connect.target

    fun startLooking() = outputs.startLooking()
    fun stopLooking() = outputs.stopLooking()
    fun choose(device: OutputDevice) {
        connect.stopControlling()
        outputs.choose(device)
    }

    fun choosePhone() {
        connect.stopControlling()
        outputs.choosePhone()
    }
}

// The list of places music can play: the person's other SoulCold devices
// (SoulCold Connect), this phone and its other outputs, Cast devices, then TVs
// and speakers found as media renderers. The one playing is the darker
// pill. It looks for devices only while it is shown. Choosing a place calls
// `onDone`.
@Composable
fun OutputList(onDone: () -> Unit, model: OutputsViewModel = hiltViewModel()) {
    DisposableEffect(model) {
        model.startLooking()
        onDispose { model.stopLooking() }
    }
    val devices by model.devices.collectAsStateWithLifecycle()
    val current by model.current.collectAsStateWithLifecycle()
    val searching by model.searching.collectAsStateWithLifecycle()
    val renderersOn by model.renderersOn.collectAsStateWithLifecycle()
    val controlling by model.controlling.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        SoulColdDevicesSection(onDone)
        GroupTitle("This phone")
        DeviceRow(
            icon = SoulColdIcons.Phone,
            label = "This phone",
            selected = current is OutputChoice.Phone && controlling == null,
        ) {
            model.choosePhone()
            onDone()
        }
        DeviceRow(icon = SoulColdIcons.Headphones, label = "Other outputs", detail = "Bluetooth, headphones or the speaker", selected = false) {
            openSystemOutputs(context)
            onDone()
        }

        val cast = devices.filter { it.family == OutputFamily.Cast }
        val renderers = devices.filter { it.family == OutputFamily.Renderer }
        if (cast.isNotEmpty()) {
            GroupTitle("Cast")
            cast.forEach { DeviceLine(it, current, model, onDone) }
        }
        if (renderers.isNotEmpty()) {
            GroupTitle("TVs and speakers")
            renderers.forEach { DeviceLine(it, current, model, onDone) }
        }
        if (devices.isEmpty()) {
            val kinds = if (renderersOn && OutputFamily.Renderer in model.families) "TVs and speakers" else "Cast devices"
            QuietLine(
                if (searching) {
                    "Looking for devices"
                } else {
                    "No devices found. $kinds show up here when they are on the same Wi-Fi as this phone."
                },
            )
        } else if (searching) {
            QuietLine("Looking for more devices")
        }
        if (current !is OutputChoice.Phone) QuietLine("Sound settings apply on this phone only")
        if (controlling != null) QuietLine(app.soulcold.i18n.LocalSoulColdStrings.current["connect.sound_here_only"])
    }
}

@Composable
private fun DeviceLine(device: OutputDevice, current: OutputChoice, model: OutputsViewModel, onDismiss: () -> Unit) {
    val connecting = (current as? OutputChoice.Connecting)?.device?.id == device.id
    val playing = (current as? OutputChoice.Casting)?.device?.id == device.id
    DeviceRow(
        icon = when (device.shape) {
            DeviceShape.Tv -> SoulColdIcons.Tv
            DeviceShape.Speaker -> SoulColdIcons.Speaker
            DeviceShape.Group -> SoulColdIcons.SpeakerGroup
        },
        label = device.name,
        detail = if (connecting) "Connecting" else device.detail,
        selected = playing,
    ) {
        model.choose(device)
        onDismiss()
    }
}

private val RowShape = RoundedCornerShape(14.dp)

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = SoulColdType.label,
        color = SoulColdColors.TextSecondary,
        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
    )
}

@Composable
private fun QuietLine(text: String) {
    Text(
        text,
        style = SoulColdType.caption,
        color = SoulColdColors.TextMuted,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

// One place to play: its icon, name and a line about it, in the darker
// pill with a check when it is the one playing.
@Composable
private fun DeviceRow(@DrawableRes icon: Int, label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RowShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (selected) Box(Modifier.matchParentSize().background(SoulColdColors.AccentSelected, RowShape))
        SelectedFill(selected) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (selected) SoulColdColors.TextPrimary else SoulColdColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(label, style = SoulColdType.bodySmall, color = SoulColdColors.TextPrimary)
                    detail?.let { Text(it, style = SoulColdType.caption, color = SoulColdColors.TextMuted) }
                }
                if (selected) {
                    Icon(painterResource(SoulColdIcons.Check), contentDescription = null, tint = SoulColdColors.TextPrimary, modifier = Modifier.size(18.dp))
                } else {
                    Spacer(Modifier.size(18.dp))
                }
            }
        }
    }
}

// A small cast mark for the corner of the mini player while casting.
@Composable
fun CastingMark(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(18.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        OverArt { Icon(painterResource(SoulColdIcons.CastConnected), contentDescription = null, tint = SoulColdColors.TextPrimary, modifier = Modifier.size(11.dp)) }
    }
}
