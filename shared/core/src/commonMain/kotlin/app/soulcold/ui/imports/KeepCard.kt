// Play now, keep later, as the phone and the desktop show it: the Keep copies here card (its
// state from the server's totals, in the same order the Family web page decides it), the notice
// while keeping waits for an approver, the result card after a send, the one-line note for an
// account set to clean songs only (abilities.cleanOnly: songs from the web never play there), and
// what a song row offers. Every state holds facts; its words are read when it is shown. Never
// "ready to play": a match alone does not prove a song plays.
package app.soulcold.ui.imports

import app.soulcold.i18n.SoulColdStrings
import app.soulcold.server.OutsideMusic
import app.soulcold.subsonic.AddToLibrary
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.ImportListSummary
import app.soulcold.subsonic.ImportOverview
import app.soulcold.subsonic.ImportTotals
import app.soulcold.subsonic.ImportTrack
import app.soulcold.subsonic.TrickleStatus
import app.soulcold.subsonic.TrickleState
import app.soulcold.ui.family.gigabytes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.ceil

sealed interface KeepCard {
    data class Ready(val keepable: Int, val totals: ImportTotals, val perHour: Int) : KeepCard

    data class Approval(val approver: String?) : KeepCard

    data class Asked(val approver: String?, val askedUtc: String) : KeepCard

    data class Progress(val saving: Int, val kept: Int, val etaHoursLeft: Int?, val paused: Boolean, val status: TrickleStatus?) : KeepCard

    data class Full(val totals: ImportTotals, val owner: String?) : KeepCard

    data class Done(val onServer: Int, val noCopy: Int) : KeepCard

    data class Off(val why: OffReason, val owner: String?) : KeepCard
}

enum class OffReason { OutsideOff, StreamOnly, KeepingOff, KeepingOffNoWeb }

fun FamilyMe?.cleanOnly(): Boolean = this?.abilities?.cleanOnly == true

fun keepCard(overview: ImportOverview, mode: OutsideMusic, me: FamilyMe?): KeepCard? {
    val totals = overview.totals ?: return null
    val trickle = overview.trickle
    val owner = me?.ownerName?.trim()?.takeIf(String::isNotEmpty)
    val approver = overview.approval?.by?.trim()?.takeIf(String::isNotEmpty)
    if (totals.keepable == 0 && totals.saving == 0) {
        if (overview.lists.none { it.getMissing }) return null
        return KeepCard.Done(totals.onServer, totals.noCopy)
    }
    if (mode == OutsideMusic.Off) return KeepCard.Off(OffReason.OutsideOff, owner)
    if (mode == OutsideMusic.StreamOnly) return if (me.cleanOnly()) null else KeepCard.Off(OffReason.StreamOnly, owner)
    if (me?.abilities?.addToLibrary == AddToLibrary.SaveOnly) return null
    if (trickle.perHour <= 0) return KeepCard.Off(if (me.cleanOnly()) OffReason.KeepingOffNoWeb else OffReason.KeepingOff, owner)
    if (totals.saving > 0) {
        val quiet = trickle.stage == TrickleState.Running || trickle.stage == TrickleState.Idle || trickle.state.isEmpty()
        return KeepCard.Progress(
            saving = totals.saving,
            kept = trickle.done,
            etaHoursLeft = totals.etaHoursLeft.takeIf { trickle.stage != TrickleState.Paused },
            paused = trickle.stage == TrickleState.Paused,
            status = if (quiet) null else trickle,
        )
    }
    if (totals.spaceFull) return KeepCard.Full(totals, owner)
    val approval = overview.approval
    if (approval != null && approval.needed) {
        val asked = approval.askedUtc
        return if (asked != null) KeepCard.Asked(approver, asked) else KeepCard.Approval(approver)
    }
    return KeepCard.Ready(totals.keepable, totals, trickle.perHour)
}

val KEEP_CARD_TITLE: String get() = SoulColdStrings.t("imports.keep.title")
val KEEP_PICK_LISTS: String get() = SoulColdStrings.t("imports.keep.pick_lists")
val KEEP_STOP: String get() = SoulColdStrings.t("imports.keep.stop")
val KEEP_PAUSE: String get() = SoulColdStrings.t("imports.keep.pause")
val KEEP_RESUME: String get() = SoulColdStrings.t("imports.keep.resume")

fun etaWords(hours: Int): String {
    val h = hours.coerceAtLeast(1)
    return if (h < 48) SoulColdStrings.pGrouped("imports.time.hours", h) else SoulColdStrings.pGrouped("imports.time.days", ceil(h / 24.0).toInt())
}

fun KeepCard.line(zone: ZoneId = ZoneId.systemDefault()): String = when (this) {
    is KeepCard.Ready -> listOfNotNull(
        when {
            totals.keepsInSharedLibrary -> SoulColdStrings.t("imports.keep.shared")
            totals.spaceLimitBytes > 0 -> SoulColdStrings.pGrouped(
                "imports.keep.own",
                totals.roomFor ?: 0,
                "used" to gigabytes(totals.spaceUsedBytes),
                "limit" to gigabytes(totals.spaceLimitBytes),
            )
            else -> SoulColdStrings.t("imports.keep.own_no_limit")
        },
        totals.etaHoursIfAll?.let { SoulColdStrings.pGrouped("imports.keep.eta", perHour, "eta" to etaWords(it)) },
    ).joinToString(" ")
    is KeepCard.Approval -> SoulColdStrings.t("imports.keep.approval", "approver" to (approver ?: SoulColdStrings.t("imports.owner_start")))
    is KeepCard.Asked -> SoulColdStrings.t("imports.keep.asked", "approver" to (approver ?: SoulColdStrings.t("imports.owner")), "date" to day(askedUtc, zone))
    is KeepCard.Progress -> SoulColdStrings.t("imports.keep.progress", "saving" to grouped(saving)) +
        (etaHoursLeft?.let { SoulColdStrings.t("imports.count.separator") + SoulColdStrings.t("imports.keep.progress_eta", "eta" to etaWords(it)) } ?: "")
    is KeepCard.Full -> SoulColdStrings.t(
        "imports.keep.full",
        "used" to gigabytes(totals.spaceUsedBytes),
        "limit" to gigabytes(totals.spaceLimitBytes),
        "owner" to (owner ?: SoulColdStrings.t("imports.owner")),
    )
    is KeepCard.Done -> if (noCopy > 0) {
        SoulColdStrings.t("imports.keep.done", "onServer" to grouped(onServer), "noCopy" to grouped(noCopy))
    } else {
        SoulColdStrings.t("imports.keep.done_all", "onServer" to grouped(onServer))
    }
    is KeepCard.Off -> when (why) {
        OffReason.OutsideOff -> SoulColdStrings.t("imports.keep.outside_off")
        OffReason.StreamOnly -> SoulColdStrings.t("imports.keep.stream_only")
        OffReason.KeepingOff -> SoulColdStrings.t("imports.keep.keeping_off") + " " +
            SoulColdStrings.t("imports.keep.keeping_off_ask", "owner" to (owner ?: SoulColdStrings.t("imports.owner")))
        OffReason.KeepingOffNoWeb -> SoulColdStrings.t("imports.keep.keeping_off_no_web") + " " +
            SoulColdStrings.t("imports.keep.keeping_off_ask", "owner" to (owner ?: SoulColdStrings.t("imports.owner")))
    }
}

fun KeepCard.Ready.keepAllLabel(): String = SoulColdStrings.pGrouped("imports.keep.keep_all", keepable)

fun KeepCard.Approval.askLabel(): String = SoulColdStrings.t("imports.keep.ask", "approver" to (approver ?: SoulColdStrings.t("imports.owner")))

fun KeepCard.Progress.statusWords(): String? = status?.title()

fun KeepCard.Progress.fraction(): Float = if (kept + saving <= 0) 0f else kept.toFloat() / (kept + saving)

fun approvalNotice(overview: ImportOverview, mode: OutsideMusic, me: FamilyMe?): String? {
    val card = keepCard(overview, mode, me)
    if (card !is KeepCard.Approval && card !is KeepCard.Asked) return null
    if (overview.lists.isEmpty()) return null
    val web = !me.cleanOnly() && mode != OutsideMusic.Off && overview.lists.any { it.streamWithoutDownloading }
    val approver = overview.approval?.by?.trim()?.takeIf(String::isNotEmpty) ?: SoulColdStrings.t("imports.owner_start")
    return if (web) SoulColdStrings.t("imports.keep.sent", "approver" to approver) else SoulColdStrings.t("imports.keep.sent_no_web", "approver" to approver)
}

fun kidNote(me: FamilyMe?, mode: OutsideMusic): String? =
    if (me.cleanOnly() && mode != OutsideMusic.Off) SoulColdStrings.t("imports.note.kid") else null

data class ResultCard(val title: String, val line: String)

fun resultCard(sent: ImportStep.Sent, overview: ImportOverview?, mode: OutsideMusic, me: FamilyMe?): ResultCard? {
    val lists = overview?.lists.orEmpty().filter { it.id in sent.listIds }
    if (lists.isEmpty()) return null
    val merged = ImportListSummary(
        total = lists.sumOf { it.total },
        have = lists.sumOf { it.have },
        missing = lists.sumOf { it.missing },
        queued = lists.sumOf { it.queued },
        downloading = lists.sumOf { it.downloading },
        done = lists.sumOf { it.done },
        notFound = lists.sumOf { it.notFound },
        skipped = lists.sumOf { it.skipped },
        streamWithoutDownloading = lists.all { it.streamWithoutDownloading },
    )
    if (merged.total <= 0) return null
    val onServer = merged.have + merged.done
    val rest = merged.total - onServer
    val streams = merged.streamWithoutDownloading && !me.cleanOnly() && mode != OutsideMusic.Off
    val line = if (streams && rest > 0) {
        SoulColdStrings.t("imports.result.line", "a" to grouped(onServer), "b" to grouped(rest))
    } else {
        merged.countsLine(cleanOnly = !streams)
    }
    return ResultCard(SoulColdStrings.pGrouped("imports.result.title", merged.total), line)
}

fun ImportListSummary.playsFromWeb(me: FamilyMe?, mode: OutsideMusic): Boolean =
    streamWithoutDownloading && !me.cleanOnly() && mode != OutsideMusic.Off

fun ImportListSummary.listStreamSwitchShown(me: FamilyMe?, mode: OutsideMusic): Boolean =
    !gone && matchedUtc != null && mode != OutsideMusic.Off && !me.cleanOnly()

fun ImportTrack.playable(list: ImportListSummary, me: FamilyMe?, mode: OutsideMusic): Boolean =
    songId != null && (libraryId != null || list.playsFromWeb(me, mode))

fun rowKeepLabel(me: FamilyMe?, mode: OutsideMusic, approver: String?): String? = when (me?.abilities?.addToLibrary) {
    null -> if (mode.savesOutside) SoulColdStrings.t("imports.row.keep_copy") else null
    AddToLibrary.Direct -> SoulColdStrings.t("imports.row.keep_copy")
    AddToLibrary.Request -> SoulColdStrings.t("imports.row.ask_copy", "approver" to (approver?.trim()?.takeIf(String::isNotEmpty) ?: SoulColdStrings.t("imports.owner")))
    AddToLibrary.SaveOnly -> null
}

val ROW_PLAY: String get() = SoulColdStrings.t("imports.row.play")
val OPEN_THE_LIST: String get() = SoulColdStrings.t("imports.open_list")
val PLAY_THEM_NOW: String get() = SoulColdStrings.t("imports.play_them_now")

private fun day(utc: String, zone: ZoneId): String = runCatching {
    val locale = Locale.forLanguageTag(SoulColdStrings.currentLocale.code)
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(Instant.parse(utc).atZone(zone))
}.getOrDefault(utc)
