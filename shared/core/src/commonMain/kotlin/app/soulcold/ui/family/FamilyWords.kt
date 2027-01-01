package app.soulcold.ui.family

import app.soulcold.connection.shown
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.i18n.formatGroupedNumber
import app.soulcold.server.OutsideMusic
import app.soulcold.songfix.SongFixWords
import app.soulcold.subsonic.AddToLibrary
import app.soulcold.subsonic.FamilyAbilities
import app.soulcold.subsonic.FamilyDevice
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.FamilyMember
import app.soulcold.subsonic.FamilyPreset
import app.soulcold.subsonic.FamilyPlace
import app.soulcold.subsonic.FamilyRequest
import app.soulcold.subsonic.FamilyRequestKind
import app.soulcold.subsonic.FamilyRequestOutcome
import app.soulcold.subsonic.FamilyRequestState
import app.soulcold.subsonic.FamilyRole
import app.soulcold.subsonic.RequestQuality
import app.soulcold.subsonic.familyRole
import java.util.Locale

// The family's words, the same on the phone and the desktop, read from the
// catalog (family.*) when they are shown.
val FAMILY: String get() = SoulColdStrings.t("family.title")
val MY_PLAN: String get() = SoulColdStrings.t("family.section.plan")
val YOUR_LOGIN: String get() = SoulColdStrings.t("family.section.login")
val USE_IN_ANY_APP: String get() = SoulColdStrings.t("family.login.use_in_any_app")
val CHANGE_PASSWORD: String get() = SoulColdStrings.t("family.login.change_password")
val SIGN_OUT_EVERYWHERE: String get() = SoulColdStrings.t("family.login.sign_out_everywhere")
val SIGN_OUT_EVERYWHERE_LINE: String get() = SoulColdStrings.t("family.login.sign_out_everywhere_line")
val REMOVE_FROM_LIST: String get() = SoulColdStrings.t("family.devices.remove_from_list")
val RESET_PASSWORD: String get() = SoulColdStrings.t("family.member.reset_password")
val PASSWORD_LINE: String get() = SoulColdStrings.t("family.login.password_line")
val OPEN_IN_SOULCOLD: String get() = SoulColdStrings.t("family.login.open_in_soulcold")
val HOME_ONLY_LOGIN: String get() = SoulColdStrings.t("family.login.home_only")
val SAVED: String get() = SoulColdStrings.t("family.section.saved")
val REQUESTS: String get() = SoulColdStrings.t("family.section.requests")
val DEVICES: String get() = SoulColdStrings.t("family.section.devices")
val MEMBERS: String get() = SoulColdStrings.t("family.section.members")
val REQUESTS_WAITING: String get() = SoulColdStrings.t("family.section.inbox")
val GETTING_STARTED: String get() = SoulColdStrings.t("family.section.start")
val LEAVE_THE_FAMILY: String get() = SoulColdStrings.t("family.section.leave")
val REQUEST_A_COPY: String get() = SoulColdStrings.t("family.request.request_a_copy")
val SAVE: String get() = SoulColdStrings.t("family.request.save")
val REMOVE_FROM_MY_LIBRARY: String get() = SoulColdStrings.t("family.library.remove_from_mine")
val OFFLINE_COPIES_OFF: String get() = SoulColdStrings.t("family.plan.offline_off_account")
val ADD_SOMEONE: String get() = SoulColdStrings.t("family.members.add_someone")
val NO_MEMBERS_YET: String get() = SoulColdStrings.t("family.members.none_yet")
val SEE_ALL: String get() = SoulColdStrings.t("family.plan.see_all")
val WHAT_YOU_CAN_DO: String get() = SoulColdStrings.t("family.plan.what_you_can_do")

fun roleLabel(role: FamilyRole): String = when (role) {
    FamilyRole.Owner -> SoulColdStrings.t("family.role.owner")
    FamilyRole.CoAdmin -> SoulColdStrings.t("family.role.co_admin")
    FamilyRole.Member -> SoulColdStrings.t("family.role.member")
    FamilyRole.Listener -> SoulColdStrings.t("family.role.listener")
    FamilyRole.Kid -> SoulColdStrings.t("family.role.kid")
    FamilyRole.Unmanaged -> SoulColdStrings.t("family.role.unmanaged")
}

// A role by the server's name for it: this app's words for the roles it
// knows, and the server's own name, spaced out, for one it does not
// ("FamilyGuest" reads "Family Guest").
fun roleLabel(name: String): String =
    familyRole(name)?.let(::roleLabel) ?: name.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").trim().ifEmpty { roleLabel(FamilyRole.Member) }

fun qualityLabel(quality: RequestQuality): String = when (quality) {
    RequestQuality.Best -> SoulColdStrings.t("family.quality.best")
    RequestQuality.Flac -> SoulColdStrings.t("family.quality.flac")
    RequestQuality.Mp3 -> SoulColdStrings.t("family.quality.mp3")
}

// What each quality means, under its name in the request sheet.
fun qualityDetail(quality: RequestQuality): String = when (quality) {
    RequestQuality.Best -> SoulColdStrings.t("family.quality.best_detail")
    RequestQuality.Flac -> SoulColdStrings.t("family.quality.flac_detail")
    RequestQuality.Mp3 -> SoulColdStrings.t("family.quality.mp3_detail")
}

// One thing an account can or cannot do, in plain words. `on` is false for
// what is held back, so a screen can draw it quieter.
data class AbilityLine(val text: String, val on: Boolean = true)

// The My plan card: abilityLines, with its first line saying what the
// server does with songs found online while it does not save them, and the
// request and approval lines left out then.
fun familyPlanLines(can: FamilyAbilities, mode: OutsideMusic): List<AbilityLine> {
    val lines = abilityLines(can)
    val first = when (mode) {
        OutsideMusic.StreamOnly -> SoulColdStrings.t("family.plan.stream_only")
        OutsideMusic.Off -> SoulColdStrings.t("family.plan.outside_off")
        OutsideMusic.StreamAndSave, OutsideMusic.Unreported -> return lines
    }
    val requestLines = if (can.addToLibrary == AddToLibrary.Request) 3 else 0
    val approves = approvesRequestsLine()
    return listOf(AbilityLine(first)) + lines.drop(1 + requestLines).filter { it != approves }
}

private fun approvesRequestsLine() = AbilityLine(SoulColdStrings.t("family.ability.approves_requests"))

fun allowedPlanLines(can: FamilyAbilities, mode: OutsideMusic): List<AbilityLine> = familyPlanLines(can, mode).filter { it.on }

fun spaceLine(me: FamilyMe): String =
    if (me.abilities.storageLimitGb > 0) {
        SoulColdStrings.t("family.plan.space_of", "size" to usedOf(me.storageUsedBytes, me.abilities.storageLimitGb))
    } else {
        SoulColdStrings.t("family.plan.space_used", "size" to gigabytes(me.storageUsedBytes))
    }

// Everything this account may do, in the order a person cares
// about: adding music, listening, devices, then the rest.
fun abilityLines(can: FamilyAbilities): List<AbilityLine> = buildList {
    add(
        when (can.addToLibrary) {
            AddToLibrary.Direct -> AbilityLine(
                if (can.musicGoesToShared) SoulColdStrings.t("family.ability.add_direct_shared") else SoulColdStrings.t("family.ability.add_direct_own"),
            )
            AddToLibrary.Request -> AbilityLine(
                if (can.musicGoesToShared) SoulColdStrings.t("family.ability.add_request_shared") else SoulColdStrings.t("family.ability.add_request_own"),
            )
            AddToLibrary.SaveOnly -> AbilityLine(SoulColdStrings.t("family.ability.add_save_only"))
        },
    )
    if (can.addToLibrary == AddToLibrary.Request) {
        add(
            AbilityLine(
                when (can.requestQuality) {
                    RequestQuality.Best -> SoulColdStrings.t("family.ability.copies_best")
                    RequestQuality.Flac -> SoulColdStrings.t("family.ability.copies_flac")
                    RequestQuality.Mp3 -> SoulColdStrings.t("family.ability.copies_mp3")
                },
            ),
        )
        add(AbilityLine(if (can.autoApprove) SoulColdStrings.t("family.ability.approved_at_once") else SoulColdStrings.t("family.ability.wait_for_approval")))
        add(
            AbilityLine(
                if (can.weeklyRequestLimit > 0) {
                    SoulColdStrings.pGrouped("family.ability.requests_a_week", can.weeklyRequestLimit)
                } else {
                    SoulColdStrings.t("family.ability.no_request_limit")
                },
            ),
        )
    }
    if (can.instantFromFamily) add(AbilityLine(SoulColdStrings.t("family.ability.instant_from_family")))
    // Their own library's size says nothing when their songs go to the
    // shared one.
    if (!can.musicGoesToShared) {
        add(
            AbilityLine(
                if (can.storageLimitGb > 0) {
                    SoulColdStrings.t("family.ability.room", "size" to gigabyteLimit(can.storageLimitGb))
                } else {
                    SoulColdStrings.t("family.ability.no_room_limit")
                },
            ),
        )
    }
    // Quality is each person's own choice (Audio quality); only a limit the
    // family set is a line here. An away limit of 0 is the same as at home,
    // and so is one no lower.
    if (can.streamCap > 0) add(AbilityLine(SoulColdStrings.t("family.ability.stream_cap", "kbps" to grouped(can.streamCap)), on = false))
    val awayLower = can.awayCap > 0 && (can.streamCap == 0 || can.awayCap < can.streamCap)
    when {
        !can.away -> add(AbilityLine(SoulColdStrings.t("family.ability.away_off"), on = false))
        awayLower -> add(AbilityLine(SoulColdStrings.t("family.ability.away_cap", "kbps" to grouped(can.awayCap)), on = false))
        else -> add(AbilityLine(SoulColdStrings.t("family.ability.away_on")))
    }
    add(
        AbilityLine(
            if (can.devicesAtOnce > 0) SoulColdStrings.pGrouped("family.ability.devices_at_once", can.devicesAtOnce) else SoulColdStrings.t("family.ability.any_devices"),
        ),
    )
    add(AbilityLine(if (can.offlineCopies) SoulColdStrings.t("family.ability.offline_on") else SoulColdStrings.t("family.ability.offline_off"), can.offlineCopies))
    add(AbilityLine(if (can.downloadFiles) SoulColdStrings.t("family.ability.download_on") else SoulColdStrings.t("family.ability.download_off"), can.downloadFiles))
    add(AbilityLine(if (can.share) SoulColdStrings.t("family.ability.share_on") else SoulColdStrings.t("family.ability.share_off"), can.share))
    add(AbilityLine(if (can.importPlaylists) SoulColdStrings.t("family.ability.bring_on") else SoulColdStrings.t("family.ability.bring_off"), can.importPlaylists))
    add(
        AbilityLine(
            if (can.familyPlaylistsEdit) SoulColdStrings.t("family.ability.playlists_edit") else SoulColdStrings.t("family.ability.playlists_listen"),
            can.familyPlaylistsEdit,
        ),
    )
    if (can.cleanOnly) add(AbilityLine(SoulColdStrings.t("family.ability.clean_only")))
    if (can.approveRequests) add(approvesRequestsLine())
    if (can.manageFamily) add(AbilityLine(SoulColdStrings.t("family.ability.manages")))
}

fun grouped(count: Int): String = formatGroupedNumber(count.toLong(), SoulColdStrings.currentLocale)

// "5.4 GB": a size in decimal gigabytes, one place after the point below 100,
// with the decimal mark and unit of the language shown.
fun gigabytes(bytes: Long): String {
    val gb = bytes / 1_000_000_000.0
    val locale = Locale.forLanguageTag(SoulColdStrings.currentLocale.code)
    val gbUnit = SoulColdStrings.t("unit.gb")
    return when {
        bytes <= 0 -> "0 $gbUnit"
        gb < 0.1 -> "${String.format(locale, "%.0f", bytes / 1_000_000.0)} ${SoulColdStrings.t("unit.mb")}"
        gb < 100 -> "${trimZero(String.format(locale, "%.1f", gb))} $gbUnit"
        else -> "${String.format(locale, "%.0f", gb)} $gbUnit"
    }
}

private fun trimZero(text: String) = text.removeSuffix(".0").removeSuffix(",0")

private fun gigabyteLimit(gb: Int): String = "${grouped(gb)} ${SoulColdStrings.t("unit.gb")}"

// "5.4 of 10 GB used", or with no limit "5.4 GB used".
fun storageLine(usedBytes: Long, limitGb: Int): String =
    SoulColdStrings.t("family.storage.used", "size" to if (limitGb > 0) usedOf(usedBytes, limitGb) else gigabytes(usedBytes))

// "5.4 of 10 GB": the part before "used", also for the full library line.
fun usedOf(usedBytes: Long, limitGb: Int): String {
    val used = gigabytes(usedBytes)
    val unit = " ${SoulColdStrings.t("unit.gb")}"
    return SoulColdStrings.t("family.storage.of", "used" to used.removeSuffix(unit), "limit" to gigabyteLimit(limitGb))
}

// A member whose songs go to the shared library: what My plan says in
// place of their library's size and meter, and what a manager's member
// list says in place of their storage.
val MUSIC_TO_SHARED: String get() = SoulColdStrings.t("family.plan.music_to_shared")
val MEMBER_MUSIC_TO_SHARED: String get() = SoulColdStrings.t("family.member.music_to_shared")

// My plan's library row: where the member's songs go and, for their own
// library, how much of it is used and how full it is (null with no limit).
data class LibraryRow(val title: String, val value: String?, val share: Float?)

fun libraryRow(me: FamilyMe): LibraryRow =
    if (me.abilities.musicGoesToShared) {
        LibraryRow(MUSIC_TO_SHARED, null, null)
    } else {
        LibraryRow(
            SoulColdStrings.t("family.plan.your_library"),
            storageLine(me.storageUsedBytes, me.abilities.storageLimitGb),
            storageShare(me.storageUsedBytes, me.abilities.storageLimitGb),
        )
    }

// A member's storage as a manager's list shows it.
fun memberStorageLine(member: FamilyMember): String =
    if (member.musicGoesToShared) MEMBER_MUSIC_TO_SHARED else storageLine(member.storageUsedBytes, member.storageLimitGb)

// What the request sheet says when the library is full: requests still
// go, and an approver can still let them in.
fun storageFullLine(usedBytes: Long, limitGb: Int): String = SoulColdStrings.t("family.request.library_full", "size" to usedOf(usedBytes, limitGb))

// How full the library is, 0 to 1, or null with no limit.
fun storageShare(usedBytes: Long, limitGb: Int): Float? =
    if (limitGb <= 0) null else (usedBytes / (limitGb * 1_000_000_000.0)).coerceIn(0.0, 1.0).toFloat()

fun storageFull(usedBytes: Long, limitGb: Int): Boolean = limitGb > 0 && usedBytes >= limitGb * 1_000_000_000L

// "3 of 10 requests used this week", or with no limit "3 requests this week".
fun weeklyLine(used: Int, limit: Int): String =
    if (limit > 0) {
        SoulColdStrings.pGrouped("family.requests.weekly_of", limit, "used" to grouped(used))
    } else {
        SoulColdStrings.pGrouped("family.requests.weekly", used)
    }

// What became of a request, in a few words.
fun requestStateLine(request: FamilyRequest): String = when (request.state) {
    FamilyRequestState.Pending -> SoulColdStrings.t("family.request.pending")
    FamilyRequestState.Approved -> SoulColdStrings.t("family.request.approved")
    FamilyRequestState.Declined -> SoulColdStrings.t("family.request.declined")
    FamilyRequestState.Cancelled -> SoulColdStrings.t("family.request.cancelled")
    FamilyRequestState.Failed -> failureWords(request)?.let { SoulColdStrings.t("family.request.failed_why", "reason" to it) }
        ?: SoulColdStrings.t("family.request.failed")
    FamilyRequestState.Done -> outcomeLine(request.outcome)
}

fun failureWords(request: FamilyRequest): String? = request.failure?.let { words -> shown(words) { "" } }?.takeIf(String::isNotBlank)

fun outcomeLine(outcome: FamilyRequestOutcome?): String = when (outcome) {
    FamilyRequestOutcome.AlreadyShared -> SoulColdStrings.t("family.request.already_shared")
    FamilyRequestOutcome.AddedFromFamily -> SoulColdStrings.t("family.request.added_from_family")
    FamilyRequestOutcome.Downloaded -> SoulColdStrings.t("family.request.downloaded")
    null -> SoulColdStrings.t("family.request.in_library")
}

// What a request asks for: "Song", "Album" and so on, with its quality.
fun requestKindLine(request: FamilyRequest): String {
    if (request.kind == FamilyRequestKind.Fix) {
        val detail = SongFixWords.fixRequestIssueLabel(request.fix)
        return if (detail.isNotEmpty()) "${SongFixWords.SONG_FIX_REQUEST_KIND} · $detail" else SongFixWords.SONG_FIX_REQUEST_KIND
    }
    val kind = when (request.kind) {
        FamilyRequestKind.Song -> SoulColdStrings.t("family.request.kind_song")
        FamilyRequestKind.Album -> SoulColdStrings.t("family.request.kind_album")
        FamilyRequestKind.Upgrade -> SoulColdStrings.t("family.request.kind_upgrade")
        FamilyRequestKind.Import -> SoulColdStrings.t("family.request.kind_import")
        FamilyRequestKind.PlaylistAdd -> SoulColdStrings.t("family.request.kind_playlist")
        FamilyRequestKind.Fix -> SongFixWords.SONG_FIX_REQUEST_KIND
    }
    return "$kind · ${qualityLabel(request.quality)}"
}

// The request's title and artist as one line. A request for every list at
// once has words for its title, in the reader's language when the server
// has them.
fun requestTitle(request: FamilyRequest): String = shown(request.titleWords) {
    listOf(request.title, request.artist).filter(String::isNotBlank).joinToString(" · ").ifEmpty { request.target }
}

// A device's second line: the app, home or away, and what it plays.
fun deviceLine(device: FamilyDevice): String = buildList {
    add(device.app.ifBlank { SoulColdStrings.t("family.devices.a_music_app") })
    add(if (device.place == FamilyPlace.Away) SoulColdStrings.t("family.devices.away") else SoulColdStrings.t("family.devices.home"))
    device.playing?.let { playing ->
        add(
            when {
                playing.title.isNotBlank() && playing.artist.isNotBlank() ->
                    SoulColdStrings.t("family.devices.playing_by", "title" to playing.title, "artist" to playing.artist)
                else -> SoulColdStrings.t("family.devices.playing", "title" to playing.title.ifBlank { playing.artist })
            },
        )
    }
}.joinToString(" · ")

// A member's line for a manager: role, devices, playing, waiting requests.
fun memberLine(member: FamilyMember): String = buildList {
    add(roleLabel(member.roleName))
    if (member.suspended) add(SoulColdStrings.t("family.member.paused"))
    add(SoulColdStrings.pGrouped("family.member.devices", member.devices))
    if (member.playingNow) add(SoulColdStrings.t("family.member.playing_now"))
    if (member.pendingRequests > 0) add(SoulColdStrings.pGrouped("family.member.requests_waiting", member.pendingRequests))
}.joinToString(" · ")

fun memberRemovalLine(member: FamilyMember): String? = when {
    member.removing -> SoulColdStrings.t("family.member.being_removed")
    member.removeProblem != null -> SoulColdStrings.t(
        "family.member.removing_stopped",
        "reason" to shown(member.removeProblem) { SoulColdStrings.t("family.remove.busy") },
    )
    else -> null
}

fun membersSummary(members: Int, playingNow: Int): String = listOfNotNull(
    SoulColdStrings.pGrouped("family.members.count", members),
    if (playingNow > 0) SoulColdStrings.pGrouped("family.members.playing_now", playingNow) else null,
).joinToString(", ")

fun devicesSummary(count: Int): String = SoulColdStrings.pGrouped("family.devices.count", count)

fun savedSummary(saved: SavedOutside): String =
    if (saved.isEmpty) {
        SoulColdStrings.t("family.saved.none")
    } else {
        listOfNotNull(
            saved.songs.size.takeIf { it > 0 }?.let { SoulColdStrings.pGrouped("family.saved.songs", it) },
            saved.albums.size.takeIf { it > 0 }?.let { SoulColdStrings.pGrouped("family.saved.albums", it) },
        ).joinToString(", ")
    }

fun requestsSummary(requests: List<FamilyRequest>): String {
    val waiting = requests.count { it.state == FamilyRequestState.Pending }
    return when {
        requests.isEmpty() -> SoulColdStrings.t("family.requests.none")
        waiting > 0 -> SoulColdStrings.pGrouped("family.requests.waiting", waiting)
        else -> SoulColdStrings.pGrouped("family.requests.count", requests.size)
    }
}

fun inboxSummary(waiting: Int): String =
    if (waiting == 0) SoulColdStrings.t("family.inbox.none") else SoulColdStrings.pGrouped("family.requests.waiting", waiting)

// "Alex, Listener": who this plan is for.
fun planTitle(me: FamilyMe): String = SoulColdStrings.t("family.plan.title", "name" to me.displayName.ifBlank { me.username }, "role" to roleLabel(me.roleName))

fun presetName(preset: FamilyPreset): String = when (preset) {
    FamilyPreset.CoAdmin -> SoulColdStrings.t("family.role.co_admin")
    FamilyPreset.Member -> SoulColdStrings.t("family.role.member")
    FamilyPreset.Listener -> SoulColdStrings.t("family.role.listener")
    FamilyPreset.Kid -> SoulColdStrings.t("family.role.kid")
}

// What a new member of each kind may do, in a line, before they are added.
fun presetLine(preset: FamilyPreset): String = when (preset) {
    FamilyPreset.CoAdmin -> SoulColdStrings.t("family.preset.co_admin_line")
    FamilyPreset.Member -> SoulColdStrings.t("family.preset.member_line")
    FamilyPreset.Listener -> SoulColdStrings.t("family.preset.listener_line")
    FamilyPreset.Kid -> SoulColdStrings.t("family.preset.kid_line")
}
