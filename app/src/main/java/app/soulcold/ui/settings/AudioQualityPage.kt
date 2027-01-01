package app.soulcold.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.soulcold.data.SessionRepository
import app.soulcold.data.SessionState
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.family.FamilyHub
import app.soulcold.family.family
import app.soulcold.player.PlayerSettings
import app.soulcold.player.StreamPrefs
import app.soulcold.playback.DownloadFormat
import app.soulcold.playback.STREAM_FORMAT_HELP
import app.soulcold.playback.STREAM_FORMAT_MP3_ONLY
import app.soulcold.playback.StreamQuality
import app.soulcold.playback.startsPartway
import app.soulcold.playback.streamDetail
import app.soulcold.playback.streamFormatFrom
import app.soulcold.subsonic.DeviceQualityMode
import app.soulcold.subsonic.StreamQuality as FamilyStreamQuality
import app.soulcold.ui.common.Choice
import app.soulcold.ui.common.ChoiceRequest
import app.soulcold.ui.common.LocalChoiceSheet
import app.soulcold.ui.family.ORIGINAL_LABEL
import app.soulcold.ui.family.QUALITY_AT_HOME
import app.soulcold.ui.family.QualityOption
import app.soulcold.ui.family.QUALITY_AWAY
import app.soulcold.ui.family.QUALITY_ON_THIS_DEVICE
import app.soulcold.ui.family.appPicksQuality
import app.soulcold.ui.family.appQualityNote
import app.soulcold.ui.family.awayLimit
import app.soulcold.ui.family.deviceModeLine
import app.soulcold.ui.family.deviceModeName
import app.soulcold.ui.family.familyLimitLines
import app.soulcold.ui.family.homeLimit
import app.soulcold.ui.family.originalBlockedBy
import app.soulcold.ui.family.qualityName
import app.soulcold.ui.family.qualityOptions
import app.soulcold.ui.settings.rows.ChoiceRow
import app.soulcold.ui.settings.rows.NoteRow
import app.soulcold.ui.settings.rows.SettingsGroup
import app.soulcold.ui.settings.rows.SettingsPageFrame
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AudioQualityViewModel @Inject constructor(
    val hub: FamilyHub,
    private val sessions: SessionRepository,
    private val settings: PlayerSettings,
) : ViewModel() {
    val prefs: StateFlow<StreamPrefs> = settings.streamPrefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StreamPrefs())

    // Whether the server in use has Family on.
    val familyOn: Boolean get() = (sessions.state.value as? SessionState.SignedIn)?.session?.family == true

    val startsPartway: Boolean
        get() = (sessions.state.value as? SessionState.SignedIn)?.session?.let { startsPartway(it.extensions, it.isSoulCold) } ?: true

    fun setFormat(format: DownloadFormat) {
        viewModelScope.launch { settings.setStreamFormat(format) }
    }

    fun load() {
        viewModelScope.launch { hub.plan() }
    }

    fun setWifi(quality: StreamQuality) {
        viewModelScope.launch { settings.setStreamWifi(quality) }
    }

    fun setMobile(quality: StreamQuality) {
        viewModelScope.launch { settings.setStreamMobile(quality) }
    }
}

// Audio quality: with Family on, the account's own quality at home and
// away (kept on the server for every app), the family's limits in plain
// words, and who picks this phone's quality. Then this app's own quality on
// Wi-Fi and on mobile data, which applies without a family or when this
// phone is left to the app.
@Composable
fun AudioQualityPage(onBack: () -> Unit, highlight: String?, vm: AudioQualityViewModel = hiltViewModel()) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val sheet = LocalChoiceSheet.current
    val familyOn = vm.familyOn
    LaunchedEffect(familyOn) { if (familyOn) vm.load() }
    val model = vm.hub.model
    val me = model.me
    SettingsPageFrame(SettingsPage.AudioQuality.title, onBack, highlight) {
        if (familyOn && me != null) {
            val quality = me.quality
            SettingsGroup(title = "Your account, on every app", icon = SoulColdIcons.Account) {
                familyLimitLines(quality).forEach { NoteRow(it, color = SoulColdColors.SignalOrange) }
                ChoiceRow(SettingsIndex.AccountHome, value = qualityName(quality.home), answers = qualityOptions(homeLimit(quality)).map { qualityName(it.quality) }, onClick = {
                    val options = qualityOptions(homeLimit(quality))
                    sheet.show(ChoiceRequest(QUALITY_AT_HOME, options.map { it.choice(homeLimit(quality)) }, options.indexOfFirst { it.quality == quality.home }) {
                        model.setQuality(home = options[it].quality)
                    })
                })
                ChoiceRow(SettingsIndex.AccountAway, value = qualityName(quality.away), answers = qualityOptions(awayLimit(quality)).map { qualityName(it.quality) }, onClick = {
                    val options = qualityOptions(awayLimit(quality))
                    sheet.show(ChoiceRequest(QUALITY_AWAY, options.map { it.choice(awayLimit(quality)) }, options.indexOfFirst { it.quality == quality.away }) {
                        model.setQuality(away = options[it].quality)
                    })
                })
            }
            model.deviceMode?.let { mode ->
                SettingsGroup(title = QUALITY_ON_THIS_DEVICE, icon = SoulColdIcons.Phone) {
                    ChoiceRow(SettingsIndex.DeviceQuality, value = deviceModeName(mode), answers = DeviceQualityMode.entries.map(::deviceModeName), onClick = {
                        val modes = DeviceQualityMode.entries
                        sheet.show(ChoiceRequest(QUALITY_ON_THIS_DEVICE, modes.map { Choice(deviceModeName(it), deviceModeLine(it)) }, modes.indexOf(mode)) {
                            model.setDeviceMode(modes[it])
                        })
                    })
                }
            }
        }
        val applies = appPicksQuality(familyOn, model.deviceMode)
        // A family limit holds this app's choices too: none can be Original.
        val wifiLimit = if (familyOn && me != null) homeLimit(me.quality) else 0
        val mobileLimit = if (familyOn && me != null) awayLimit(me.quality) else 0
        SettingsGroup(title = if (familyOn) "This app's quality" else "Streaming", icon = SoulColdIcons.Wifi) {
            if (!applies) NoteRow(appQualityNote(deviceShown = familyOn && me != null && model.deviceMode != null))
            StreamRows(prefs, vm.startsPartway, wifiLimit, mobileLimit, vm::setWifi, vm::setMobile, vm::setFormat)
        }
    }
}

@Composable
internal fun StreamRows(
    prefs: StreamPrefs,
    startsPartway: Boolean,
    wifiLimit: Int,
    mobileLimit: Int,
    setWifi: (StreamQuality) -> Unit,
    setMobile: (StreamQuality) -> Unit,
    setFormat: (DownloadFormat) -> Unit,
) {
    val sheet = LocalChoiceSheet.current
    val qualities = StreamQuality.entries
    val formats = DownloadFormat.entries
    val sent = streamFormatFrom(prefs.sentAs, startsPartway)
    ChoiceRow(SettingsIndex.StreamWifi, value = prefs.wifi.downloadLabel(sent), answers = qualities.map { it.downloadLabel(sent) }, onClick = {
        sheet.show(ChoiceRequest(SettingsIndex.StreamWifi.title, qualities.map { it.choice(wifiLimit, sent) }, qualities.indexOf(prefs.wifi)) { setWifi(qualities[it]) })
    })
    ChoiceRow(SettingsIndex.StreamMobile, value = prefs.mobile.downloadLabel(sent), answers = qualities.map { it.downloadLabel(sent) }, onClick = {
        sheet.show(ChoiceRequest(SettingsIndex.StreamMobile.title, qualities.map { it.choice(mobileLimit, sent) }, qualities.indexOf(prefs.mobile)) { setMobile(qualities[it]) })
    })
    ChoiceRow(
        SettingsIndex.StreamFormat,
        value = prefs.sentAs.label,
        helper = if (sent == prefs.sentAs) STREAM_FORMAT_HELP else STREAM_FORMAT_MP3_ONLY,
        answers = formats.map { it.label },
        onClick = {
            sheet.show(ChoiceRequest(SettingsIndex.StreamFormat.title, formats.map { Choice(it.label, it.streamDetail) }, formats.indexOf(prefs.sentAs)) { setFormat(formats[it]) })
        },
    )
}

// A family quality as its sheet lists it: Original says what it is, a
// bitrate above the family's limit says it plays at the limit, and Original
// under a limit cannot be picked and says why.
private fun QualityOption.choice(limit: Int): Choice = when {
    blocked != null -> Choice(ORIGINAL_LABEL, blocked, enabled = false)
    quality == FamilyStreamQuality.Original -> Choice(ORIGINAL_LABEL)
    limited -> Choice(name, "Plays at $limit kbps, your family's limit")
    else -> Choice(name, line)
}

// A size as its sheet lists it, with roughly how much data an hour uses.
// Under a family limit Original cannot be picked and says why.
private fun StreamQuality.choice(familyLimit: Int, sent: DownloadFormat): Choice {
    val kbps = kbps ?: return originalBlockedBy(familyLimit)?.let { Choice(ORIGINAL_LABEL, it, enabled = false) } ?: Choice(ORIGINAL_LABEL)
    return Choice(label, "${sent.label}, about ${Math.round(kbps * 0.45)} MB an hour")
}
