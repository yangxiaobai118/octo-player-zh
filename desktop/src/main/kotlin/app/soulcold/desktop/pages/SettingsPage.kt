package app.soulcold.desktop.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.soulcold.animated.AnimatedArtSetting
import app.soulcold.covers.PLAYLIST_COVERS_SETTING
import app.soulcold.covers.PlaylistCoverStyle
import app.soulcold.covers.playlistCoverStyleHelp
import app.soulcold.covers.playlistCoverStyleName
import app.soulcold.design.ControlHeight
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.GlassField
import app.soulcold.desktop.settings.ConnectPrefs
import app.soulcold.design.GlazeCapsule
import app.soulcold.design.LocalReduceMotion
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.RowHeight
import app.soulcold.design.SettingsSize
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.desktop.AppState
import app.soulcold.desktop.hotkeys.GlobalShortcutGroup
import app.soulcold.desktop.lyrics.BLUETOOTH_OUTPUT_TIMING_MS
import app.soulcold.desktop.lyrics.OUTPUT_TIMING_LIMIT_MS
import app.soulcold.desktop.lyrics.WIRED_OUTPUT_TIMING_MS
import app.soulcold.desktop.lyrics.outputTimingAbout
import app.soulcold.desktop.lyrics.outputTimingOf
import app.soulcold.desktop.lyrics.signedTiming
import app.soulcold.desktop.lyrics.timingWords
import app.soulcold.desktop.nav.SettingsKey
import app.soulcold.desktop.nav.Visit
import app.soulcold.desktop.nav.settingsPages
import app.soulcold.desktop.nav.shortcutList
import app.soulcold.desktop.server.Connection
import app.soulcold.desktop.server.SOULCOLD_LYRICS
import app.soulcold.desktop.setAutoplay
import app.soulcold.desktop.setLibraryOnly
import app.soulcold.desktop.settings.AmbienceMotion
import app.soulcold.desktop.settings.AmbienceStyle
import app.soulcold.desktop.settings.AppSettings
import app.soulcold.desktop.settings.Appearance
import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.MaxTextScale
import app.soulcold.desktop.settings.WashPrefs
import app.soulcold.desktop.settings.animatedArtSetting
import app.soulcold.desktop.system.DiscordRows
import app.soulcold.desktop.system.MiniPlayerGroup
import app.soulcold.desktop.system.SystemRows
import app.soulcold.desktop.system.TaskbarAndStartupRows
import app.soulcold.desktop.system.hasDiscord
import app.soulcold.desktop.ui.LocalSoftwareDrawing
import app.soulcold.discovery.LIBRARY_ONLY_HELP
import app.soulcold.discovery.LIBRARY_ONLY_SETTING
import app.soulcold.i18n.AppLanguage
import app.soulcold.i18n.LANGUAGE_CHOICE_OFFERED
import app.soulcold.i18n.LocalSoulColdStrings
import app.soulcold.i18n.OFFERED_LANGUAGES
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.server.serverOffers
import app.soulcold.server.librarySongsFoundOnlineGroup
import kotlin.math.roundToInt

// Settings: one page at a time, picked in Settings' list in the sidebar's
// place (SettingsNav.kt), the one shown kept in the app's SettingsUi. Each
// page is a title, a line about it and its titled cards. Every change is
// saved at once.

// The Radio page's key, for a link straight to it.
const val RADIO_SECTION = SettingsKey.Radio

@Composable
fun SettingsPage(app: AppState, visit: Visit) {
    val settings by app.settings.state.collectAsState()
    val pages = settingsPages(app.os == DesktopOs.Windows, hasDiscord())
    val page = pages.firstOrNull { it.key == app.settingsUi.page } ?: pages.first()
    key(page.key) {
        SettingsPageView(app, visit, page.key, page.name, settingsLede(app, page.key)) {
            when (page.key) {
                SettingsKey.Playback -> PlaybackCards(app, settings)
                SettingsKey.Sound -> SoundCards(app)
                SettingsKey.Radio -> RadioRows(app, settings)
                SettingsKey.Lyrics -> LyricsCards(app, settings)
                SettingsKey.Servers -> ServerRows(app)
                SettingsKey.Quality -> AudioQualityRows(app, settings)
                SettingsKey.Offline -> OfflineRows(app, settings)
                SettingsKey.Listening -> ListeningCards(app, settings)
                SettingsKey.Look -> AppearanceCards(app, settings)
                SettingsKey.Home -> HomeSectionsGroup(app, settings.appearance.homeSections)
                SettingsKey.System -> {
                    SystemRows(app)
                    TaskbarAndStartupRows(app)
                    MiniPlayerGroup(app)
                }
                SettingsKey.Keys -> {
                    GlobalShortcutGroup(app)
                    KeyRows(app)
                }
                SettingsKey.Discord -> DiscordRows(app)
                SettingsKey.About -> AboutRows(app, settings)
            }
        }
    }
}

// The line under each page's title: what the page is for.
@Composable
private fun settingsLede(app: AppState, key: String): String? = when (key) {
    SettingsKey.Playback -> SoulColdStrings.t("settings.lede.playback")
    SettingsKey.Sound -> soundLede(app)
    SettingsKey.Radio -> SoulColdStrings.t("settings.lede.radio")
    SettingsKey.Lyrics -> SoulColdStrings.t("settings.lede.lyrics")
    SettingsKey.Servers -> SoulColdStrings.t("settings.lede.servers")
    SettingsKey.Quality -> SoulColdStrings.t("settings.lede.quality")
    SettingsKey.Offline -> SoulColdStrings.t("settings.lede.offline")
    SettingsKey.Listening -> SoulColdStrings.t("settings.lede.listening")
    SettingsKey.Look -> SoulColdStrings.t("settings.appearance_lede")
    SettingsKey.Home -> SoulColdStrings.t("settings.home_lede")
    SettingsKey.System -> SoulColdStrings.t(if (app.os == DesktopOs.Windows) "settings.lede.system_windows" else "settings.lede.system")
    SettingsKey.Keys -> SoulColdStrings.t("settings.keys_lede")
    SettingsKey.Discord -> SoulColdStrings.t("settings.discord_lede")
    SettingsKey.About -> SoulColdStrings.t("settings.lede.about")
    else -> null
}

// What the server brings beyond the music, in plain words.
internal fun serverOffers(connection: Connection): String? =
    serverOffers(lyrics = connection.lyricsByIdOn || connection.supports(SOULCOLD_LYRICS), adds = connection.acquires, mode = connection.outsideMusic)

// What follows the queue's end, songs found online, then, with the sound
// engine, how songs blend and how fast they play.
@Composable
private fun PlaybackCards(app: AppState, settings: AppSettings) {
    val strings = LocalSoulColdStrings.current
    SettingsCard(strings["settings.when_queue_ends"], SoulColdIcons.Queue, id = "when-the-queue-ends") {
        SwitchRow(strings["settings.autoplay"], strings["settings.autoplay_help"], settings.playback.autoplay, stable = "Autoplay") { on ->
            app.setAutoplay(on)
        }
    }
    val foundOnline = librarySongsFoundOnlineGroup(app.outsideMusic)
    SettingsCard(strings["settings.songs_found_online"], SoulColdIcons.Globe, id = "songs-found-online", footer = foundOnline.note.takeIf { foundOnline.showsSwitch }) {
        if (foundOnline.showsSwitch) {
            SwitchRow(strings["settings.library_only"], strings["settings.library_only_help"], settings.libraryOnlyChoice, stable = LIBRARY_ONLY_SETTING) { on -> app.setLibraryOnly(on) }
        } else {
            SettingRow(foundOnline.note.orEmpty(), null, dim = true)
        }
    }
    CrossfadeAndSpeed(app)
    RemoteControlCard(app, settings)
}

// Remote control: this computer among the person's devices. Playing
// separately and the name the others see belong to it, so they show only
// while it is on.
@Composable
private fun RemoteControlCard(app: AppState, settings: AppSettings) {
    val strings = LocalSoulColdStrings.current
    val prefs = settings.playback.connect
    fun change(edit: (ConnectPrefs) -> ConnectPrefs) = app.settings.update { it.copy(playback = it.playback.copy(connect = edit(it.playback.connect))) }
    SettingsCard(strings["connect.setting_group"], SoulColdIcons.Devices, id = REMOTE_CONTROL_CARD) {
        SwitchRow(strings["connect.setting_title"], strings["connect.setting_note"], prefs.enabled, id = REMOTE_CONTROL_ROW) { on -> change { it.copy(enabled = on) } }
        if (prefs.enabled) {
            SwitchRow(strings["connect.play_separately"], strings["connect.play_separately_note"], !prefs.pauseWhenElsewhere, id = PAUSE_ELSEWHERE_ROW) { on ->
                change { it.copy(pauseWhenElsewhere = !on) }
            }
            SettingRow(strings["connect.setting_name"], strings["connect.setting_name_note_computer"], id = DEVICE_NAME_ROW) {
                GlassField(
                    prefs.deviceName,
                    { typed -> change { it.copy(deviceName = typed.take(DEVICE_NAME_MAX)) } },
                    Modifier.width(FrameSize.SettingField),
                    placeholder = app.accounts.security.deviceName(),
                )
            }
        }
    }
}

internal const val REMOTE_CONTROL_CARD = "devices"
internal const val REMOTE_CONTROL_ROW = "remote-control"
internal const val PAUSE_ELSEWHERE_ROW = "pause-when-another-device-plays"
internal const val DEVICE_NAME_ROW = "device-name"
private const val DEVICE_NAME_MAX = 64

// The accent and the text size, the window's background, the full player,
// playlist covers, then how much moves. The theme's card goes first, ahead
// of these. Each tuning row shows only while it has something to change;
// hidden, it hands an ask for it to the row that shows it.
@Composable
private fun AppearanceCards(app: AppState, settings: AppSettings) {
    val look = settings.appearance
    fun appearance(edit: (Appearance) -> Appearance) = app.settings.update { it.copy(appearance = edit(it.appearance)) }
    fun wash(edit: (WashPrefs) -> WashPrefs) = appearance { it.copy(wash = edit(it.wash)) }
    val chosen = ambienceOf(look)
    val showing by app.palette.collectAsState()
    val strings = LocalSoulColdStrings.current
    val selectedLanguage = AppLanguage.fromCode(look.language)
    val systemLocale = SoulColdLocale.resolve(AppLanguage.defaultSystemLanguageTag())
    SettingsCard(strings["settings.theme"], SoulColdIcons.Switches, id = "theme") { ThemeRows(app, settings) }
    if (LANGUAGE_CHOICE_OFFERED) {
        SettingsCard(strings["lang.title"], SoulColdIcons.Globe, id = "language") {
            ChoiceRow(
                strings["lang.row_title"],
                strings["lang.helper"],
                OFFERED_LANGUAGES,
                selectedLanguage,
                { strings.choiceLabel(it, systemLocale) },
                stable = "Language",
            ) { lang ->
                SoulColdStrings.setLanguage(lang)
                appearance { it.copy(language = lang.code) }
            }
        }
    }
    SettingsCard(strings["settings.accent_and_text"], SoulColdIcons.Appearance, id = "accent-and-text") {
        AccentRow(look.accent, showing.theme) { accent -> appearance { it.copy(accent = accent) } }
        val system = if (app.os == DesktopOs.Windows) "Windows" else strings["settings.text_size_system"]
        ChoiceRow(
            strings["settings.text_size"],
            strings["settings.text_size_help", "system" to system, "max" to (MaxTextScale * 100).roundToInt()],
            TextSizes,
            look.textSize.takeIf { it in TextSizes } ?: 0,
            { size -> if (size == 0) strings["settings.text_size_like", "system" to system] else "$size%" },
            stable = "Text size",
        ) { size -> appearance { it.copy(textSize = size) } }
    }
    SettingsCard(strings["settings.window_background"], SoulColdIcons.Backdrop, id = "window-background") {
        PictureChoiceRow(
            strings["ambience.title"],
            ambienceHelp(chosen),
            listOf(null, AmbienceStyle.Glow, AmbienceStyle.Immersive),
            chosen,
            ::ambienceName,
            { style -> appearance { withAmbience(it, style) } },
            stable = "Ambience",
        ) { AmbiencePicture(it) }
        if (chosen != null) {
            SliderRow(
                strings["ambience.strength"],
                null,
                "${(look.glowStrength * 100).roundToInt()}%",
                look.glowStrength,
                { value -> appearance { it.copy(glowStrength = value) } },
                stable = "Strength",
            )
        } else {
            HiddenRow("strength", by = "ambience")
        }
        if (chosen == AmbienceStyle.Immersive) {
            val detail = when {
                LocalSoftwareDrawing.current -> strings["ambience.motion_software"]
                LocalReduceMotion.current -> strings["ambience.motion_reduced"]
                else -> motionHelp(look.ambienceMotion)
            }
            ChoiceRow(
                strings["ambience.movement"],
                detail,
                AmbienceMotion.entries,
                look.ambienceMotion,
                ::motionName,
                stable = "Movement",
            ) { motion ->
                appearance { it.copy(ambienceMotion = motion) }
            }
        } else {
            HiddenRow("movement", by = "ambience")
        }
    }
    SettingsCard(strings["settings.full_player"], SoulColdIcons.Enlarge, id = "full-player") {
        val animated = look.animatedArtSetting
        val animatedHelp = when {
            animated == AnimatedArtSetting.Off -> animated.about
            LocalReduceMotion.current -> strings["ambience.motion_reduced"]
            else -> animated.about
        }
        PictureChoiceRow(
            AnimatedArtSetting.TITLE,
            animatedHelp,
            AnimatedArtSetting.entries,
            animated,
            AnimatedArtSetting::label,
            { choice -> appearance { it.copy(animatedArt = choice.key) } },
            stable = "Animated art",
        ) { AnimatedArtPicture(it) }
        SliderRow(
            strings["settings.background_brightness"],
            strings["background.brightness_cap_help"],
            "${look.wash.brightnessCap}%",
            (look.wash.brightnessCap - 20) / 80f,
            { x -> wash { it.copy(brightnessCap = (20 + x * 80).roundToInt()) } },
            live = false,
            stable = "Brightness cap",
        )
    }
    SettingsCard(strings["settings.covers"], SoulColdIcons.Playlists, id = "covers") {
        PictureChoiceRow(
            strings["settings.playlist_covers"],
            playlistCoverStyleHelp(look.playlistCovers),
            PlaylistCoverStyle.entries,
            look.playlistCovers,
            ::playlistCoverStyleName,
            { style -> appearance { it.copy(playlistCovers = style) } },
            stable = PLAYLIST_COVERS_SETTING,
        ) { PlaylistCoverPicture(it) }
    }
    SettingsCard(strings["settings.motion"], SoulColdIcons.Wave, id = "motion") {
        SwitchRow(
            strings["background.moving_full_player"],
            strings["background.moving_full_player_help"],
            look.wash.moving,
            stable = MOVING_BACKGROUND,
        ) { on ->
            wash { it.copy(moving = on) }
        }
        if (look.wash.moving && !look.calmMotion) {
            SliderRow(
                strings["settings.background_speed"],
                null,
                "${look.wash.speed}%",
                (look.wash.speed - 5) / 95f,
                { x -> wash { it.copy(speed = (5 + x * 95).roundToInt()) } },
                live = false,
                stable = "Drift speed",
            )
            SwitchRow(
                strings["settings.background_use_bpm"],
                strings["background.use_bpm_help"],
                look.wash.useBpm,
                stable = "Move with the beat",
            ) { on ->
                wash { it.copy(useBpm = on) }
            }
        } else {
            val by = settingsSlug(if (look.wash.moving) CALM_MOTION else MOVING_BACKGROUND)
            HiddenRow("drift-speed", by)
            HiddenRow("move-with-the-beat", by)
        }
        SwitchRow(
            strings["settings.calm_motion"],
            strings["background.calm_motion_help"],
            look.calmMotion,
            stable = CALM_MOTION,
        ) { on ->
            appearance { it.copy(calmMotion = on) }
        }
    }
}

private const val MOVING_BACKGROUND = "Moving full player background"
private const val CALM_MOTION = "Calm motion"

// The text sizes to choose from: the system's, then SoulCold's own steps.
private val TextSizes = listOf(0, 100, 115, 130)

// The window's ambience as one choice, null being off.
internal fun ambienceOf(look: Appearance): AmbienceStyle? = if (look.ambientGlow) look.ambience else null

// The ambience chosen, kept as the switch and the look it had before, so
// turning it back on returns the same look.
internal fun withAmbience(look: Appearance, style: AmbienceStyle?): Appearance =
    if (style == null) look.copy(ambientGlow = false) else look.copy(ambientGlow = true, ambience = style)

// What the server hears of what plays here, and the queue between devices.
@Composable
private fun ListeningCards(app: AppState, settings: AppSettings) {
    val listening = settings.listening
    SettingsCard("Across your devices", SoulColdIcons.Device) {
        SwitchRow(
            "Tell the server what you play",
            "Updates play counts, scrobbles, and automatic download-on-play. Off pauses all three.",
            listening.reportPlays,
        ) { on -> app.settings.update { it.copy(listening = it.listening.copy(reportPlays = on)) } }
        SwitchRow(
            "Carry the queue between devices",
            "Pick up on your phone where you left off here, and back.",
            listening.syncQueue,
        ) { on -> app.settings.update { it.copy(listening = it.listening.copy(syncQueue = on)) } }
    }
}

// Where lyrics come from and how they bloom, then their timing.
@Composable
private fun LyricsCards(app: AppState, settings: AppSettings) {
    val strings = LocalSoulColdStrings.current
    SettingsCard(strings["lyrics.title"], SoulColdIcons.Lyrics, id = "lyrics") {
        SwitchRow(
            strings["lyrics.find_online"],
            strings["lyrics.find_online_help"],
            settings.lyrics.online,
            stable = "Find lyrics online",
        ) { on ->
            app.settings.update { it.copy(lyrics = it.lyrics.copy(online = on)) }
            app.lyrics.state.value.song?.let { song -> app.lyrics.sources.refresh(song.id) }
        }
        SwitchRow(
            strings["lyrics.bloom_fast"],
            strings["lyrics.bloom_fast_help"],
            settings.lyrics.bloomFast,
            stable = "Bloom fast singing",
        ) { on -> app.settings.update { it.copy(lyrics = it.lyrics.copy(bloomFast = on)) } }
    }
    SettingsCard(strings["lyrics.timing_section"], SoulColdIcons.Timer, id = "timing") { OutputTimingRow(app, settings) }
}

// The lyrics timing on the output playing now: its automatic one, said so,
// until moved; Earlier and Later a twentieth of a second a click. Either way
// the row is the timing row, so an ask for it finds it.
@Composable
private fun OutputTimingRow(app: AppState, settings: AppSettings) {
    val player by app.player.state.collectAsState()
    val bluetooth by app.lyrics.bluetooth.collectAsState()
    val device = player.playingOn
    if (device == null) {
        InfoRow(
            LYRICS_TIMING,
            "Each output keeps its own. Until moved, lyrics show ${timingWords(WIRED_OUTPUT_TIMING_MS)} on speakers or a cable and ${timingWords(BLUETOOTH_OUTPUT_TIMING_MS)} on Bluetooth. Play a song to move it for the output in use.",
            "Automatic",
        )
        return
    }
    val timing = outputTimingOf(settings.lyrics.outputOffsets[device.id], bluetooth)
    SettingRow("$LYRICS_TIMING on ${device.name}", outputTimingAbout(bluetooth, timing.automatic), stable = "$LYRICS_TIMING on <device>", id = settingsSlug(LYRICS_TIMING)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
            if (!timing.automatic) RowAction("Use automatic", { app.lyrics.resetOutput(device.id) })
            GlazeCapsule(null, "Earlier", { app.lyrics.stepOutput(device.id, -1) }, enabled = timing.ms > -OUTPUT_TIMING_LIMIT_MS, height = ControlHeight.M)
            Txt(signedTiming(timing.ms), DesktopType.body.copy(fontFeatureSettings = "tnum"), SoulColdColors.TextSecondary, Modifier.width(SettingsSize.Reading), align = TextAlign.Center)
            GlazeCapsule(null, "Later", { app.lyrics.stepOutput(device.id, 1) }, enabled = timing.ms < OUTPUT_TIMING_LIMIT_MS, height = ControlHeight.M)
        }
    }
}

private const val LYRICS_TIMING = "Lyrics timing"

// SoulCold's own keys, each with its keys, in short lines.
@Composable
private fun KeyRows(app: AppState) {
    SettingsCard("SoulCold's keys", SoulColdIcons.Keyboard) {
        shortcutList(app.mac).forEach { (what, keys) ->
            Row(
                Modifier
                    .settingsRow(what, stable = "[each of SoulCold's keys]")
                    .fillMaxWidth()
                    .heightIn(min = RowHeight.Regular)
                    .padding(horizontal = RowInset, vertical = Space.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt(what, DesktopType.body, modifier = Modifier.weight(1f).padding(end = Space.Xl), maxLines = 2)
                Txt(keys, DesktopType.meta.copy(fontFeatureSettings = "tnum"), SoulColdColors.TextSecondary, maxLines = 2)
            }
        }
    }
}

// The ambience choices by name, null being off.
private fun ambienceName(style: AmbienceStyle?): String = when (style) {
    null -> SoulColdStrings.t("ambience.off")
    AmbienceStyle.Glow -> SoulColdStrings.t("ambience.glow")
    AmbienceStyle.Immersive -> SoulColdStrings.t("ambience.immersive")
}

// When each ambience choice is the one to pick.
private fun ambienceHelp(style: AmbienceStyle?): String = when (style) {
    null -> SoulColdStrings.t("ambience.off_help")
    AmbienceStyle.Glow -> SoulColdStrings.t("ambience.glow_help")
    AmbienceStyle.Immersive -> SoulColdStrings.t("ambience.immersive_help")
}

private fun motionName(motion: AmbienceMotion): String = when (motion) {
    AmbienceMotion.Still -> SoulColdStrings.t("ambience.motion_still")
    AmbienceMotion.Gentle -> SoulColdStrings.t("ambience.motion_gentle")
    AmbienceMotion.Full -> SoulColdStrings.t("ambience.motion_full")
}

// When each movement is the one to pick.
private fun motionHelp(motion: AmbienceMotion): String = when (motion) {
    AmbienceMotion.Still -> SoulColdStrings.t("ambience.motion_still_help")
    AmbienceMotion.Gentle -> SoulColdStrings.t("ambience.motion_gentle_help")
    AmbienceMotion.Full -> SoulColdStrings.t("ambience.motion_full_help")
}

// The version the build stamped, or "Development build" when run from source
// without it.
fun appVersion(): String = System.getProperty("soulcold.version")?.takeIf(String::isNotBlank) ?: SoulColdStrings.t("about.dev_build")
