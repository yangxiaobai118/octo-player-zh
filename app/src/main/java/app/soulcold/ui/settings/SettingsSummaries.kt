package app.soulcold.ui.settings

import app.soulcold.ambient.AmbientPrefs
import app.soulcold.ambient.AmbientStrength
import app.soulcold.connection.Place
import app.soulcold.device.Access
import app.soulcold.device.MusicFolder
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.listening.ListenBrainzPrefs
import app.soulcold.server.OutsideMusic
import app.soulcold.offline.CacheSize
import app.soulcold.offline.OfflinePrefs
import app.soulcold.playback.BetweenSongs
import app.soulcold.playback.StreamQuality
import app.soulcold.playback.speedLabel
import app.soulcold.player.PlayerPrefs
import app.soulcold.player.StreamPrefs
import app.soulcold.radio.radioDiscoverySummary
import app.soulcold.server.CopyRunState
import app.soulcold.server.copyStatus
import app.soulcold.theme.MATERIAL_LOOK
import app.soulcold.theme.MaterialColorSettings
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.materialColorSummaryName

// The one line under each category on the front page, saying how it is set
// now. Parts are joined with a middle dot, and the most telling come first.

private const val DOT = " · "
private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

// At most this many parts, so the line stays one line.
private const val MOST_PARTS = 3

private fun line(vararg parts: String?): String = parts.filterNotNull().take(MOST_PARTS).joinToString(DOT)

private fun count(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "%,d $many".format(n)

// A streaming size as the settings show it.
internal val StreamQuality.label: String get() = kbps?.let { "$it ${SoulColdStrings.t("unit.kbps")}" } ?: SoulColdStrings.t("quality.original")

// A cache size as the settings show it.
internal val CacheSize.label: String get() = if (this == CacheSize.Off) SoulColdStrings.t("common.off") else "${bytes shr 30} ${SoulColdStrings.t("unit.gb")}"

// What plays between songs, as the front page says it: "Automix",
// "Crossfade 8 s" or "Gapless".
fun betweenSongsSummary(prefs: PlayerPrefs): String = when (prefs.betweenSongs) {
    BetweenSongs.Gapless -> SoulColdStrings.t("between_songs.gapless")
    BetweenSongs.Crossfade -> SoulColdStrings.t("playback.crossfade_seconds", "seconds" to prefs.crossfadeSeconds)
    BetweenSongs.Automix -> SoulColdStrings.t("between_songs.automix")
}

fun playbackSummary(prefs: PlayerPrefs): String = line(
    betweenSongsSummary(prefs),
    speedLabel(prefs.speed).takeIf { !prefs.paceIsDefault },
    SoulColdStrings.t("settings.autoplay").takeIf { prefs.autoplay },
    SoulColdStrings.t("settings.skip_silence").takeIf { prefs.skipSilence },
)

// Radio's two parts, with how song radio is tuned when it is not as it came,
// on a server in `mode`.
fun radioSummary(prefs: PlayerPrefs, mode: OutsideMusic): String = line(
    radioDiscoverySummary(prefs.radioDiscoveryPercent, prefs.libraryOnly(mode)),
    SoulColdStrings.t("radio.live_radio"),
)

fun appearanceSummary(
    theme: ThemeChoice,
    ambient: AmbientPrefs,
    liveBackground: Boolean,
    material: Boolean = false,
    materialColor: MaterialColorSettings? = null,
): String = line(
    if (material) MATERIAL_LOOK else theme.label,
    if (material) materialColor?.let(::materialColorSummaryName) else when (ambient.strength) {
        AmbientStrength.Off -> SoulColdStrings.t("settings.ambient_no_glow")
        AmbientStrength.Subtle -> SoulColdStrings.t("settings.ambient_subtle_glow")
        AmbientStrength.Rich -> SoulColdStrings.t("settings.ambient_rich_glow")
    },
    SoulColdStrings.t("settings.background_live").takeIf { liveBackground },
)

fun librarySummary(access: Access, songs: Int, folders: List<MusicFolder>): String {
    if (access != Access.Granted) return SoulColdStrings.t("library.no_phone_access")
    val left = folders.count { !it.included }
    val songsText = SoulColdStrings.pGrouped("count.songs", songs)
    val foldersText = if (left > 0) {
        SoulColdStrings.t("library.folders_left_out", "folders" to SoulColdStrings.pGrouped("count.folders", left))
    } else null
    return line(songsText, foldersText)
}

// The phone's part of the account card, short enough for its one line.
fun phoneLine(access: Access, songs: Int): String = if (access == Access.Granted) {
    SoulColdStrings.t("library.on_this_phone", "songs" to SoulColdStrings.pGrouped("count.songs", songs))
} else {
    SoulColdStrings.t("library.allow_phone_music")
}

// How long ago something happened, in words: "Just now", "5 min ago".
fun timeAgo(at: Long, now: Long): String {
    val gone = (now - at).coerceAtLeast(0)
    return when {
        gone < MINUTE_MS -> SoulColdStrings.t("time.just_now")
        gone < HOUR_MS -> SoulColdStrings.t("time.min_ago", "count" to (gone / MINUTE_MS))
        gone < DAY_MS -> SoulColdStrings.t("time.hr_ago", "count" to (gone / HOUR_MS))
        gone < 2 * DAY_MS -> SoulColdStrings.t("time.yesterday")
        else -> SoulColdStrings.t("time.days_ago", "count" to (gone / DAY_MS))
    }
}

// When the library was last copied from the server, in words.
fun syncedAgo(at: Long, now: Long): String =
    SoulColdStrings.t("server.synced_ago", "ago" to timeAgo(at, now).replaceFirstChar { it.lowercase() })

// How the server is doing, for the account card and its category: syncing,
// or where it is reached from and how fresh the copy is. Place is null when
// the server has only one address.
// While a copy runs (`run`), how far it is: "Syncing, 15%".
fun serverStatus(syncing: Boolean, place: Place?, syncedAt: Long?, now: Long, run: CopyRunState? = null): String {
    if (run != null) return copyStatus(run)
    if (syncing) return SoulColdStrings.t("server.syncing")
    return line(
        when (place) {
            Place.Home -> SoulColdStrings.t("server.connected_home")
            Place.Away -> SoulColdStrings.t("server.connected_away")
            null -> null
        },
        syncedAt?.let { syncedAgo(it, now) } ?: SoulColdStrings.t("server.not_synced"),
    )
}

fun streamingSummary(stream: StreamPrefs, offline: OfflinePrefs): String = line(
    "Wi-Fi ${stream.wifi.label}",
    "${SoulColdStrings.t("streaming.mobile")} ${stream.mobile.label}",
    if (offline.cacheSize == CacheSize.Off) SoulColdStrings.t("streaming.no_cache") else SoulColdStrings.t("streaming.cache_amount", "size" to offline.cacheSize.label),
)

fun lyricsSummary(online: Boolean, keepScreenOn: Boolean): String = line(
    SoulColdStrings.t(if (online) "lyrics.found_online" else "lyrics.from_music_only"),
    SoulColdStrings.t("lyrics.screen_stays_on").takeIf { keepScreenOn },
)

fun scrobblingSummary(prefs: ListenBrainzPrefs): String = when {
    !prefs.enabled -> SoulColdStrings.t("common.off")
    !prefs.connected -> SoulColdStrings.t("scrobbling.not_connected")
    prefs.needsAttention -> SoulColdStrings.t("scrobbling.needs_token")
    prefs.user.isNullOrBlank() -> prefs.serverName
    else -> SoulColdStrings.t("scrobbling.as_user", "server" to prefs.serverName, "user" to prefs.user)
}

const val BACKUP_SUMMARY = "Settings, playlists, likes and favorites"

fun aboutSummary(version: String, updateReady: String? = null): String = if (updateReady != null) {
    SoulColdStrings.t("about.update_ready", "version" to updateReady)
} else {
    SoulColdStrings.t("about.version_value", "version" to version)
}
