package app.soulcold.ui.imports

import app.soulcold.connection.shown
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.i18n.formatGroupedNumber
import app.soulcold.subsonic.ImportListSummary
import app.soulcold.subsonic.ImportOverview
import app.soulcold.subsonic.ImportSource
import app.soulcold.subsonic.ImportTrack
import app.soulcold.subsonic.ImportTrackState
import app.soulcold.subsonic.TrickleState
import app.soulcold.subsonic.TrickleStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Imports as the phone and the desktop both show them: the words for each
// state and what a list's line says, read from the catalog (imports.*) when
// they are shown. The server does the reading, matching and fetching; the
// apps draw what it says and pass on what was tapped.

// How often to ask how things are going while songs are on their way, and
// otherwise while the view is open.
const val IMPORTS_BUSY_POLL_MS = 3_000L
const val IMPORTS_IDLE_POLL_MS = 20_000L

// Whether anything is moving on the server, so the view asks again soon.
fun ImportOverview.moving(): Boolean = trickle.queued > 0 || trickle.downloading > 0

val KEEP_AS_PLAYLIST: String get() = SoulColdStrings.t("imports.keep_as_playlist")
val KEEP_COPIES_SWITCH: String get() = SoulColdStrings.t("imports.switch.keep")
val PLAY_FROM_WEB_SWITCH: String get() = SoulColdStrings.t("imports.switch.stream")

fun grouped(count: Int): String = formatGroupedNumber(count.toLong(), SoulColdStrings.currentLocale)

// One song's state, by whether its list plays from the web.
fun ImportTrackState.label(streaming: Boolean): String = if (streaming) {
    when (this) {
        ImportTrackState.Have -> SoulColdStrings.t("imports.state.have.streaming")
        ImportTrackState.Missing -> SoulColdStrings.t("imports.state.missing.streaming")
        ImportTrackState.Queued -> SoulColdStrings.t("imports.state.queued.streaming")
        ImportTrackState.Downloading -> SoulColdStrings.t("imports.state.downloading.streaming")
        ImportTrackState.Done -> SoulColdStrings.t("imports.state.done.streaming")
        ImportTrackState.NotFound -> SoulColdStrings.t("imports.state.not_found.streaming")
        ImportTrackState.Skipped -> SoulColdStrings.t("imports.state.skipped.streaming")
        ImportTrackState.Unknown -> SoulColdStrings.t("imports.state.unknown")
    }
} else {
    when (this) {
        ImportTrackState.Have -> SoulColdStrings.t("imports.state.have.not_streaming")
        ImportTrackState.Missing -> SoulColdStrings.t("imports.state.missing.not_streaming")
        ImportTrackState.Queued -> SoulColdStrings.t("imports.state.queued.not_streaming")
        ImportTrackState.Downloading -> SoulColdStrings.t("imports.state.downloading.not_streaming")
        ImportTrackState.Done -> SoulColdStrings.t("imports.state.done.not_streaming")
        ImportTrackState.NotFound -> SoulColdStrings.t("imports.state.not_found.not_streaming")
        ImportTrackState.Skipped -> SoulColdStrings.t("imports.state.skipped.not_streaming")
        ImportTrackState.Unknown -> SoulColdStrings.t("imports.state.unknown")
    }
}

// Where a list came from, who made it when someone else did, and that a
// list from a Spotify account sign-in no longer updates.
fun ImportListSummary.originLine(): String = listOfNotNull(
    when (origin) {
        ImportSource.SpotifyLiked, ImportSource.SpotifyPlaylist -> SoulColdStrings.t("imports.origin_spotify")
        ImportSource.Link -> SoulColdStrings.t("imports.origin_link")
        ImportSource.File -> SoulColdStrings.t("imports.origin_file")
        ImportSource.Unknown -> null
    },
    by?.let { SoulColdStrings.t("imports.origin_by", "owner" to it) },
    if (origin.fromSignIn) SoulColdStrings.t("imports.origin_not_updating") else null,
).joinToString(SoulColdStrings.t("imports.count.separator"))

// What a list has, in the words of fixtures/import-words.json: all of it
// here; or, for a list that plays from the web, what is here and what plays
// from the web; or what is here of all of it and what is not here yet; then
// what is being kept, and, for a list that does not play from the web, what
// had no copy. `cleanOnly` reads every list as one that does not play from
// the web, since songs from the web never play on such an account.
fun ImportListSummary.countsLine(cleanOnly: Boolean = false): String {
    val streams = streamWithoutDownloading && !cleanOnly
    val onServer = have + done
    val web = missing + notFound
    val keeping = queued + downloading
    if (total > 0 && onServer >= total) return SoulColdStrings.t("imports.count.all", "total" to grouped(total))
    val parts = if (streams) {
        listOfNotNull(
            SoulColdStrings.t("imports.count.streaming", "onServer" to grouped(onServer)),
            if (web > 0) SoulColdStrings.t("imports.count.web", "web" to grouped(web)) else null,
        )
    } else {
        listOfNotNull(
            SoulColdStrings.t("imports.count.not_streaming", "onServer" to grouped(onServer), "total" to grouped(total)),
            if (missing > 0) SoulColdStrings.t("imports.count.not_here", "notHere" to grouped(missing)) else null,
        )
    } + listOfNotNull(
        if (keeping > 0) SoulColdStrings.t("imports.count.keeping", "keeping" to grouped(keeping)) else null,
        if (!streams && notFound > 0) SoulColdStrings.t("imports.count.no_copy", "notFound" to grouped(notFound)) else null,
    )
    return parts.joinToString(SoulColdStrings.t("imports.count.separator"))
}

// Removing a list is asked first: the question, and what goes and what
// stays. The server keeps the songs it fetched and the playlist it made.
val REMOVE_LIST: String get() = SoulColdStrings.t("imports.remove_title")

fun ImportListSummary.removeLine(): String = when {
    getMissing && playlistId != null -> SoulColdStrings.t("imports.remove_line_keeping_playlist", "list" to name)
    getMissing -> SoulColdStrings.t("imports.remove_line_keeping", "list" to name)
    playlistId != null -> SoulColdStrings.t("imports.remove_line_playlist", "list" to name)
    else -> SoulColdStrings.t("imports.remove_line", "list" to name)
}

// What the trickle is doing, as a heading. A state this app does not know yet
// reads as the server's own words, or as work while songs wait, never as
// nothing to fetch.
fun TrickleStatus.title(): String = when (stage) {
    TrickleState.Idle -> SoulColdStrings.t("imports.trickle.idle")
    TrickleState.Unknown -> shown(label) {
        if (queued > 0 || downloading > 0) SoulColdStrings.t("imports.trickle.working") else SoulColdStrings.t("imports.trickle.idle")
    }
    TrickleState.Running -> if (downloading > 0) SoulColdStrings.t("imports.trickle.fetching") else SoulColdStrings.t("imports.trickle.next_turn")
    TrickleState.Paused -> SoulColdStrings.t("imports.trickle.paused")
    TrickleState.Off -> SoulColdStrings.t("imports.trickle.off")
    TrickleState.Yielding -> SoulColdStrings.t("imports.trickle.yielding")
    TrickleState.WaitingForSoulseek -> SoulColdStrings.t("imports.trickle.soulseek")
    TrickleState.WaitingForMusicDatabase -> SoulColdStrings.t("imports.trickle.musicbrainz")
    TrickleState.WaitingForMornyeCheck -> SoulColdStrings.t("imports.trickle.mornye_check")
    TrickleState.WaitingForMornye -> SoulColdStrings.t("imports.trickle.mornye")
    TrickleState.WaitingForMusicFolder -> SoulColdStrings.t("imports.trickle.music_folder")
    TrickleState.SavesOff -> SoulColdStrings.t("imports.trickle.saves_off")
}

// The trickle's line under it: why it waits (when it does), the pace, when the next song starts, and the counts, each count held to its word and the counts kept together as one group.
fun TrickleStatus.line(zone: ZoneId = ZoneId.systemDefault()): String {
    val parts = ArrayList<String>()
    when (stage) {
        TrickleState.Yielding -> parts += SoulColdStrings.t("imports.trickle.yielding_line")
        TrickleState.WaitingForSoulseek -> parts += SoulColdStrings.t("imports.trickle.soulseek_line")
        TrickleState.WaitingForMornyeCheck -> parts += SoulColdStrings.t("imports.trickle.mornye_check_line")
        TrickleState.WaitingForMornye -> parts += SoulColdStrings.t("imports.trickle.mornye_line")
        TrickleState.WaitingForMusicDatabase -> parts += SoulColdStrings.t("imports.trickle.musicbrainz_line")
        TrickleState.WaitingForMusicFolder -> parts += SoulColdStrings.t("imports.trickle.music_folder_line")
        else -> Unit
    }
    if (stage == TrickleState.Off) parts += SoulColdStrings.t("imports.trickle.off_line")
    else parts += SoulColdStrings.pGrouped("imports.trickle.pace", perHour)
    if (stage == TrickleState.Running && downloading == 0) nextUtc?.let { parts += SoulColdStrings.t("imports.trickle.next_at", "time" to time(it, zone)) }
    val tally = listOfNotNull(
        if (queued > 0) SoulColdStrings.t("imports.tally.waiting", "count" to grouped(queued)) else null,
        if (downloading > 0) SoulColdStrings.t("imports.tally.fetching", "count" to grouped(downloading)) else null,
        if (done > 0) SoulColdStrings.t("imports.tally.fetched", "count" to grouped(done)) else null,
        if (notFound > 0) SoulColdStrings.t("imports.tally.not_found", "count" to grouped(notFound)) else null,
        if (skipped > 0) SoulColdStrings.t("imports.tally.skipped", "count" to grouped(skipped)) else null,
    ).joinToString(SoulColdStrings.t("imports.tally.separator"))
    if (tally.isNotEmpty()) parts += "$tally."
    return parts.joinToString(" ")
}

// The next songs as shown: while every one waits for MusicBrainz the heading says so once, so
// their rows leave out the same words.
fun TrickleStatus.shownNext(): List<ImportTrack> =
    if (stage == TrickleState.WaitingForMusicDatabase) next.map { it.copy(detail = null) } else next

private fun time(utc: String, zone: ZoneId): String = runCatching {
    DateTimeFormatter.ofPattern("HH:mm").format(Instant.parse(utc).atZone(zone))
}.getOrDefault(utc)
