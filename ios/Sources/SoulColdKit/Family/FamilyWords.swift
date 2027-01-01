import Foundation
import SoulColdWords

// The family's words, the same on the phone and the desktop, each read from the catalog in the
// language of the moment.
public enum FamilyText {
    public static var family: String { SoulColdStrings.t("nav.family") }
    public static var myPlan: String { SoulColdStrings.t("family.section.plan") }
    public static var yourLogin: String { SoulColdStrings.t("family.ios.section.login") }
    public static var useInAnotherApp: String { SoulColdStrings.t("family.section.login") }
    public static var gettingStarted: String { SoulColdStrings.t("family.section.start") }
    public static var leaveTheFamily: String { SoulColdStrings.t("family.section.leave") }
    public static var useInAnyApp: String { SoulColdStrings.t("family.login.use_in_any_app") }
    public static var changePassword: String { SoulColdStrings.t("family.login.change_password") }
    public static var signOutEverywhere: String { SoulColdStrings.t("family.login.sign_out_everywhere") }
    public static var signOutEverywhereLine: String { SoulColdStrings.t("family.login.sign_out_everywhere_line") }
    public static var removeFromList: String { SoulColdStrings.t("family.devices.remove_from_list") }
    public static var resetPassword: String { SoulColdStrings.t("family.member.reset_password") }
    public static var passwordLine: String { SoulColdStrings.t("family.login.password_line") }
    public static var openInSoulCold: String { SoulColdStrings.t("family.login.open_in_soulcold") }
    public static var homeOnlyLogin: String { SoulColdStrings.t("family.login.home_only") }
    public static var saved: String { SoulColdStrings.t("family.section.saved") }
    public static var requests: String { SoulColdStrings.t("family.section.requests") }
    public static var devices: String { SoulColdStrings.t("family.section.devices") }
    public static var members: String { SoulColdStrings.t("family.section.members") }
    public static var requestsWaiting: String { SoulColdStrings.t("family.section.inbox") }
    public static var requestACopy: String { SoulColdStrings.t("family.request.request_a_copy") }
    public static var save: String { SoulColdStrings.t("family.request.save") }
    public static var removeFromMyLibrary: String { SoulColdStrings.t("family.library.remove_from_mine") }
    public static var offlineCopiesOff: String { SoulColdStrings.t("family.plan.offline_off_account") }
}

public func roleLabel(_ role: FamilyRole) -> String {
    switch role {
    case .owner: SoulColdStrings.t("family.role.owner")
    case .coAdmin: SoulColdStrings.t("family.role.co_admin")
    case .member: SoulColdStrings.t("family.role.member")
    case .listener: SoulColdStrings.t("family.role.listener")
    case .kid: SoulColdStrings.t("family.role.kid")
    case .unmanaged: SoulColdStrings.t("family.role.unmanaged")
    }
}

/// A role by the server's name for it: this app's words for the roles it knows, and the
/// server's own name, spaced out, for one it does not ("FamilyGuest" reads "Family Guest").
public func roleLabel(name: String) -> String {
    if let role = familyRole(name) { return roleLabel(role) }
    var out = ""
    var previous: Character?
    for character in name {
        if let previous, previous.isASCII, previous.isLowercase, character.isASCII, character.isUppercase { out.append(" ") }
        out.append(character)
        previous = character
    }
    let trimmed = out.trimmingCharacters(in: .whitespacesAndNewlines)
    return trimmed.isEmpty ? SoulColdStrings.t("family.role.member") : trimmed
}

public func qualityLabel(_ quality: RequestQuality) -> String {
    switch quality {
    case .best: SoulColdStrings.t("family.quality.best")
    case .flac: "FLAC"
    case .mp3: "MP3"
    }
}

/// What each quality means, under its name in the request sheet.
public func qualityDetail(_ quality: RequestQuality) -> String {
    switch quality {
    case .best: SoulColdStrings.t("family.quality.best_detail")
    case .flac: SoulColdStrings.t("family.quality.flac_detail")
    case .mp3: SoulColdStrings.t("family.quality.mp3_detail")
    }
}

/// One thing an account can or cannot do, in plain words. `on` is false for what is held back.
public struct AbilityLine: Sendable, Equatable, Hashable {
    public var text: String
    public var on: Bool

    public init(_ text: String, on: Bool = true) {
        self.text = text
        self.on = on
    }
}

/// The My plan card: `abilityLines`, with its first line saying what the server does with songs
/// found online while it does not save them, and the request and approval lines left out then.
public func familyPlanLines(_ can: FamilyAbilities, mode: OutsideMusic) -> [AbilityLine] {
    let lines = abilityLines(can)
    let first: String
    switch mode {
    case .streamOnly: first = SoulColdStrings.t("family.plan.stream_only")
    case .off: first = SoulColdStrings.t("family.plan.outside_off")
    case .streamAndSave, .unreported: return lines
    }
    let requestLines = can.addToLibrary == .request ? 3 : 0
    let approves = approvesRequestsLine
    return [AbilityLine(first)] + lines.dropFirst(1 + requestLines).filter { $0 != approves }
}

private var approvesRequestsLine: AbilityLine { AbilityLine(SoulColdStrings.t("family.ability.approves_requests")) }

/// Everything this account may do, in the order a person cares about: adding music, listening,
/// devices, then the rest.
public func abilityLines(_ can: FamilyAbilities) -> [AbilityLine] {
    var lines: [AbilityLine] = []
    let shared = can.musicGoesToShared
    switch can.addToLibrary {
    case .direct: lines.append(AbilityLine((shared ? SoulColdStrings.t("family.ability.add_direct_shared") : SoulColdStrings.t("family.ability.add_direct_own"))))
    case .request: lines.append(AbilityLine((shared ? SoulColdStrings.t("family.ability.add_request_shared") : SoulColdStrings.t("family.ability.add_request_own"))))
    case .saveOnly: lines.append(AbilityLine(SoulColdStrings.t("family.ability.add_save_only")))
    }
    if can.addToLibrary == .request {
        switch can.requestQuality {
        case .best: lines.append(AbilityLine(SoulColdStrings.t("family.ability.copies_best")))
        case .flac: lines.append(AbilityLine(SoulColdStrings.t("family.ability.copies_flac")))
        case .mp3: lines.append(AbilityLine(SoulColdStrings.t("family.ability.copies_mp3")))
        }
        lines.append(AbilityLine((can.autoApprove ? SoulColdStrings.t("family.ability.approved_at_once") : SoulColdStrings.t("family.ability.wait_for_approval"))))
        lines.append(AbilityLine(can.weeklyRequestLimit > 0
            ? SoulColdStrings.pGrouped("family.ability.requests_a_week", count: can.weeklyRequestLimit)
            : SoulColdStrings.t("family.ability.no_request_limit")))
    }
    if can.instantFromFamily { lines.append(AbilityLine(SoulColdStrings.t("family.ability.instant_from_family"))) }
    if !can.musicGoesToShared {
        lines.append(AbilityLine(can.storageLimitGb > 0
            ? SoulColdStrings.t("family.ability.room", ["size": wholeGigabytes(can.storageLimitGb)])
            : SoulColdStrings.t("family.ability.no_room_limit")))
    }
    if can.streamCap > 0 { lines.append(AbilityLine(SoulColdStrings.t("family.ability.stream_cap", ["kbps": String(can.streamCap)]), on: false)) }
    let awayLower = can.awayCap > 0 && (can.streamCap == 0 || can.awayCap < can.streamCap)
    if !can.away {
        lines.append(AbilityLine(SoulColdStrings.t("family.ability.away_off"), on: false))
    } else if awayLower {
        lines.append(AbilityLine(SoulColdStrings.t("family.ability.away_cap", ["kbps": String(can.awayCap)]), on: false))
    } else {
        lines.append(AbilityLine(SoulColdStrings.t("family.ability.away_on")))
    }
    lines.append(AbilityLine(can.devicesAtOnce > 0
        ? SoulColdStrings.pGrouped("family.ability.devices_at_once", count: can.devicesAtOnce)
        : SoulColdStrings.t("family.ability.any_devices")))
    lines.append(AbilityLine((can.offlineCopies ? SoulColdStrings.t("family.ability.offline_on") : SoulColdStrings.t("family.ability.offline_off")), on: can.offlineCopies))
    lines.append(AbilityLine((can.downloadFiles ? SoulColdStrings.t("family.ability.download_on") : SoulColdStrings.t("family.ability.download_off")), on: can.downloadFiles))
    lines.append(AbilityLine((can.share ? SoulColdStrings.t("family.ability.share_on") : SoulColdStrings.t("family.ability.share_off")), on: can.share))
    lines.append(AbilityLine((can.importPlaylists ? SoulColdStrings.t("family.plan.bring_on") : SoulColdStrings.t("family.plan.bring_off")), on: can.importPlaylists))
    lines.append(AbilityLine((can.familyPlaylistsEdit ? SoulColdStrings.t("family.ability.playlists_edit") : SoulColdStrings.t("family.ability.playlists_listen")),
                             on: can.familyPlaylistsEdit))
    if can.cleanOnly { lines.append(AbilityLine(SoulColdStrings.t("family.ability.clean_only"))) }
    if can.approveRequests { lines.append(approvesRequestsLine) }
    if can.manageFamily { lines.append(AbilityLine(SoulColdStrings.t("family.ability.manages"))) }
    return lines
}

/// My plan's lead: what the account may do, the held-back lines left for See all.
public func planAllowedLines(_ can: FamilyAbilities, mode: OutsideMusic) -> [AbilityLine] {
    familyPlanLines(can, mode: mode).filter(\.on)
}

/// Whether See all has more to show than the lead.
public func planHasHeldBack(_ can: FamilyAbilities, mode: OutsideMusic) -> Bool {
    familyPlanLines(can, mode: mode).contains { !$0.on }
}

private func wholeGigabytes(_ gigabytes: Int) -> String { formatSize(Int64(gigabytes) * 1_000_000_000) }

/// "5.4 GB": a size in decimal gigabytes, one place after the point below 100, in the language
/// of the moment.
public func gigabytes(_ bytes: Int64) -> String { formatSize(bytes) }

/// "5.4 of 10 GB used", or with no limit "5.4 GB used".
public func storageLine(usedBytes: Int64, limitGb: Int) -> String {
    SoulColdStrings.t("family.storage.used", ["size": limitGb > 0 ? usedOf(usedBytes: usedBytes, limitGb: limitGb) : gigabytes(usedBytes)])
}

/// "5.4 of 10 GB": the part before "used", also for the full library line.
public func usedOf(usedBytes: Int64, limitGb: Int) -> String {
    let used = gigabytes(usedBytes)
    let unit = "\u{00A0}" + SoulColdStrings.t("unit.gb")
    let part = used.hasSuffix(unit) ? String(used.dropLast(unit.count)) : used
    return SoulColdStrings.t("family.storage.of", ["used": part, "limit": wholeGigabytes(limitGb)])
}

/// My plan's first line: how much of the account's own space is used.
public func planSpaceLine(_ me: FamilyMe) -> String {
    let limit = me.abilities.storageLimitGb
    if limit > 0 { return SoulColdStrings.t("family.plan.space", ["space": usedOf(usedBytes: me.storageUsedBytes, limitGb: limit)]) }
    return SoulColdStrings.t("family.plan.space_no_limit", ["used": gigabytes(me.storageUsedBytes)])
}

/// A member whose songs go to the shared library: what My plan says in place of their library's
/// size and meter, and what a manager's member list says in place of their storage.
public var musicToShared: String { SoulColdStrings.t("family.plan.music_to_shared") }
public var memberMusicToShared: String { SoulColdStrings.t("family.member.music_to_shared") }

/// My plan's library row: where the member's songs go and, for their own library, how much of it
/// is used and how full it is (nil with no limit).
public struct LibraryRow: Sendable, Equatable {
    public var title: String
    public var value: String?
    public var share: Double?
}

public func libraryRow(_ me: FamilyMe) -> LibraryRow {
    if me.abilities.musicGoesToShared { return LibraryRow(title: musicToShared, value: nil, share: nil) }
    return LibraryRow(title: SoulColdStrings.t("family.plan.your_library"),
                      value: storageLine(usedBytes: me.storageUsedBytes, limitGb: me.abilities.storageLimitGb),
                      share: storageShare(usedBytes: me.storageUsedBytes, limitGb: me.abilities.storageLimitGb))
}

/// A member's storage as a manager's list shows it.
public func memberStorageLine(_ member: FamilyMember) -> String {
    member.musicGoesToShared ? memberMusicToShared : storageLine(usedBytes: member.storageUsedBytes, limitGb: member.storageLimitGb)
}

/// What the request sheet says when the library is full.
public func storageFullLine(usedBytes: Int64, limitGb: Int) -> String {
    SoulColdStrings.t("family.request.library_full", ["size": usedOf(usedBytes: usedBytes, limitGb: limitGb)])
}

/// How full the library is, 0 to 1, or nil with no limit.
public func storageShare(usedBytes: Int64, limitGb: Int) -> Double? {
    guard limitGb > 0 else { return nil }
    return min(1, max(0, Double(usedBytes) / (Double(limitGb) * 1_000_000_000)))
}

public func storageFull(usedBytes: Int64, limitGb: Int) -> Bool {
    limitGb > 0 && usedBytes >= Int64(limitGb) * 1_000_000_000
}

/// "3 of 10 requests used this week", or with no limit "3 requests this week".
public func weeklyLine(used: Int, limit: Int) -> String {
    limit > 0
        ? SoulColdStrings.pGrouped("family.requests.weekly_of", count: limit, ["used": formatCount(used)])
        : SoulColdStrings.pGrouped("family.requests.weekly", count: used)
}

/// What became of a request, in a few words.
public func requestStateLine(_ request: FamilyRequest) -> String {
    switch request.state {
    case .pending: SoulColdStrings.t("family.request.pending")
    case .approved: SoulColdStrings.t("family.request.approved")
    case .declined: SoulColdStrings.t("family.request.declined")
    case .cancelled: SoulColdStrings.t("family.request.state.cancelled")
    case .failed:
        if let words = request.failureWords, !words.isBlank, words.speaks(SoulColdStrings.shared.currentLocale) {
            SoulColdStrings.t("family.request.state.failed_why", ["why": words.text])
        } else {
            SoulColdStrings.t("family.request.failed")
        }
    case .done: outcomeLine(request.outcome)
    }
}

public func outcomeLine(_ outcome: FamilyRequestOutcome?) -> String { outcomeSaid(outcome).text() }

/// What a request asks for: "Song", "Album" and so on, with its quality.
public func requestKindLine(_ request: FamilyRequest) -> String {
    if request.kind == .fix {
        if let label = SongFixWords.issueLabel(issue: request.fix?.issue, mismatch: request.fix?.mismatch) {
            return "\(SongFixWords.familyRequestBadge) · \(label)"
        }
        return SongFixWords.familyRequestBadge
    }
    let kind = switch request.kind {
    case .song: SoulColdStrings.t("family.request.kind_song")
    case .album: SoulColdStrings.t("family.request.kind_album")
    case .upgrade: SoulColdStrings.t("family.request.kind_upgrade")
    case .importList: SoulColdStrings.t("family.request.kind_import")
    case .playlistAdd: SoulColdStrings.t("family.request.kind_playlist")
    case .fix: SongFixWords.familyRequestBadge
    }
    return "\(kind) · \(qualityLabel(request.quality))"
}

private func blank(_ text: String) -> Bool { text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

/// The request's title and artist as one line: the server's words for a request it names in a
/// sentence (asking for every list's copies) when they are in the language of the moment.
public func requestTitle(_ request: FamilyRequest) -> String {
    if let words = request.titleWords, !words.isBlank, words.speaks(SoulColdStrings.shared.currentLocale) { return words.text }
    let line = [request.title, request.artist].filter { !blank($0) }.joined(separator: " · ")
    return line.isEmpty ? request.target : line
}

/// A device's second line: the app, home or away, and what it plays.
public func deviceLine(_ device: FamilyDevice) -> String {
    var parts = [blank(device.app) ? SoulColdStrings.t("family.devices.a_music_app") : device.app,
                 (device.place == .away ? SoulColdStrings.t("family.devices.away") : SoulColdStrings.t("family.devices.home"))]
    if let playing = device.playing {
        let named = [playing.title, playing.artist].map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
        if named.count == 2 {
            parts.append(SoulColdStrings.t("family.devices.playing_by", ["title": named[0], "artist": named[1]]))
        } else if let one = named.first {
            parts.append(SoulColdStrings.t("family.devices.playing", ["title": one]))
        }
    }
    return parts.joined(separator: " · ")
}

/// A member's line for a manager: role, devices, playing, waiting requests, and a removal that
/// runs or stopped.
public func memberLine(_ member: FamilyMember) -> String {
    var parts = [roleLabel(name: member.roleName)]
    if member.suspended { parts.append(SoulColdStrings.t("family.member.paused")) }
    parts.append(SoulColdStrings.pGrouped("family.member.devices", count: member.devices))
    if member.playingNow { parts.append(SoulColdStrings.t("family.ios.members.playing_now")) }
    if member.pendingRequests > 0 { parts.append(SoulColdStrings.pGrouped("family.member.requests_waiting", count: member.pendingRequests)) }
    return parts.joined(separator: " · ")
}

/// "Alex, Listener": who this plan is for.
public func planTitle(_ me: FamilyMe) -> String {
    SoulColdStrings.t("family.plan.title", ["name": blank(me.displayName) ? me.username : me.displayName, "role": roleLabel(name: me.roleName)])
}

public func presetName(_ preset: FamilyPreset) -> String {
    switch preset {
    case .coAdmin: SoulColdStrings.t("family.role.co_admin")
    case .member: SoulColdStrings.t("family.role.member")
    case .listener: SoulColdStrings.t("family.role.listener")
    case .kid: SoulColdStrings.t("family.role.kid")
    }
}

/// What a new member of each kind may do, in a line, before they are added.
public func presetLine(_ preset: FamilyPreset) -> String {
    switch preset {
    case .coAdmin: SoulColdStrings.t("family.preset.co_admin_line")
    case .member: SoulColdStrings.t("family.preset.member_line")
    case .listener: SoulColdStrings.t("family.preset.listener_line")
    case .kid: SoulColdStrings.t("family.preset.kid_line")
    }
}

// MARK: Rules

/// What an outside song (one found online) offers this account.
public struct OutsideActions: Sendable, Equatable {
    /// The add action's words, or nil to keep the app's usual ones.
    public var addLabel: String?
    /// Whether "Request a copy" is offered.
    public var offersRequest: Bool
    /// What the add does.
    public var add: OutsideAdd

    fileprivate static let usual = OutsideActions(addLabel: nil, offersRequest: false, add: .download)
}

/// What a song found online offers this account (`me`, nil for an account outside the family) on a
/// server in `mode`: Stream only keeps a family account's Save heart and gives everyone else no add;
/// Off gives no add; Stream and save (and an older server) follows the family plan.
public func outsideActions(_ me: FamilyMe?, mode: OutsideMusic) -> OutsideActions {
    switch mode {
    case .off:
        return OutsideActions(addLabel: nil, offersRequest: false, add: .none)
    case .streamOnly:
        guard me != nil else { return OutsideActions(addLabel: nil, offersRequest: false, add: .none) }
        return OutsideActions(addLabel: FamilyText.save, offersRequest: false, add: .save)
    case .streamAndSave, .unreported:
        return familyOutsideActions(me)
    }
}

private func familyOutsideActions(_ me: FamilyMe?) -> OutsideActions {
    guard let me else { return .usual }
    let can = me.abilities
    switch can.addToLibrary {
    case .direct:
        if !can.musicGoesToShared && storageFull(usedBytes: me.storageUsedBytes, limitGb: can.storageLimitGb) {
            return OutsideActions(addLabel: FamilyText.save, offersRequest: true, add: .save)
        }
        return .usual
    case .request: return OutsideActions(addLabel: FamilyText.save, offersRequest: true, add: .save)
    case .saveOnly: return OutsideActions(addLabel: FamilyText.save, offersRequest: false, add: .save)
    }
}

/// Whether this account may ask the server to find higher quality copies.
/// SaveOnly members cannot add files to the library, so the server refuses upgrades.
public func upgradeAllowed(_ me: FamilyMe?) -> Bool { me?.abilities.addToLibrary != .saveOnly }

/// The same on a server in `mode`: a better copy is a saved file, so never while saves are off.
public func upgradeAllowed(_ me: FamilyMe?, mode: OutsideMusic) -> Bool { mode.savesOutside && upgradeAllowed(me) }

/// Plain-language note when a playlist hides songs kept in a member's private library because
/// "Owner sees member libraries" is off.
public func hiddenPersonalSongsNote(_ count: Int) -> String? {
    guard count > 0 else { return nil }
    return SoulColdStrings.pGrouped("family.rules.hidden_songs", count: count)
}

/// Whether "Remove from my library" can be offered at all: to a member the family manages.
public func offersRemoveFromMyLibrary(_ me: FamilyMe?) -> Bool {
    guard let me else { return false }
    return me.managed && me.role != .owner && me.role != .unmanaged
}

/// Whether "Remove from my library" goes on one song: the member's own songs when the server
/// marks them; every library song on a server that marks none.
public func offersRemoveOn(personal: Bool, serverMarksPersonal: Bool) -> Bool { personal || !serverMarksPersonal }

/// Whether this account may keep offline copies. Without a family, always.
public func offlineCopiesAllowed(_ me: FamilyMe?) -> Bool { me?.abilities.offlineCopies ?? true }

/// Whether `me` may take `member` out of the family: never themselves; a co-admin only the owner.
public func mayRemove(me: FamilyMe?, member: FamilyMember) -> Bool {
    guard let me else { return false }
    if member.username.caseInsensitiveCompare(me.username) == .orderedSame || member.removing { return false }
    return me.role == .owner || member.role != .coAdmin
}

/// One quality in the request sheet, held back when it is above the account's limit.
public struct QualityChoice: Sendable, Equatable, Hashable {
    public var quality: RequestQuality
    public var enabled: Bool
    public var label: String { qualityLabel(quality) }
    public var detail: String { enabled ? qualityDetail(quality) : SoulColdStrings.t("family.quality.not_on_plan") }
}

/// Everything the request sheet shows, from the account's abilities.
public struct RequestSheet: Sendable, Equatable {
    public var choices: [QualityChoice]
    /// The quality picked when the sheet opens: the best the account may ask for.
    public var initial: RequestQuality
    public var quotaLine: String?
    public var quotaUsed: Bool
    public var storageLine: String?
    public var approvalLine: String
}

public func requestSheet(_ me: FamilyMe) -> RequestSheet {
    let can = me.abilities
    let choices = [RequestQuality.best, .flac, .mp3].map { QualityChoice(quality: $0, enabled: $0.allowedUnder(can.requestQuality)) }
    let limit = can.weeklyRequestLimit
    let left = max(0, limit - me.requestsThisWeek)
    let quota: String? = if limit <= 0 {
        nil
    } else if left == 0 {
        SoulColdStrings.pGrouped("family.request.quota_used", count: limit)
    } else {
        SoulColdStrings.pGrouped("family.request.quota_left", count: limit, ["left": formatCount(left)])
    }
    return RequestSheet(
        choices: choices,
        initial: choices.first { $0.enabled }?.quality ?? .mp3,
        quotaLine: quota,
        quotaUsed: limit > 0 && left == 0,
        storageLine: !can.musicGoesToShared && storageFull(usedBytes: me.storageUsedBytes, limitGb: can.storageLimitGb)
            ? storageFullLine(usedBytes: me.storageUsedBytes, limitGb: can.storageLimitGb) : nil,
        approvalLine: (can.autoApprove ? SoulColdStrings.t("family.request.auto_approved") : SoulColdStrings.t("family.request.waits_for_approval")))
}

/// What the sheet says once a request is sent.
public func requestAnswerLine(_ request: FamilyRequest) -> String {
    switch request.state {
    case .done, .approved, .pending: requestAnswerSaid(request).text()
    default: requestStateLine(request)
    }
}

/// What happens to a removed member's own songs, as the server names it.
public enum MemberFiles: String, CaseIterable, Sendable {
    case keep, promote, delete

    public var label: String {
        switch self {
        case .keep: SoulColdStrings.t("family.remove.keep")
        case .promote: SoulColdStrings.t("family.remove.promote")
        case .delete: SoulColdStrings.t("family.remove.delete")
        }
    }

    public var line: String {
        switch self {
        case .keep: SoulColdStrings.t("family.remove.keep_help")
        case .promote: SoulColdStrings.t("family.remove.promote_help")
        case .delete: SoulColdStrings.t("family.remove.files.delete_line")
        }
    }
}

/// Whether what was typed names this person: the same letters, case and spaces at the ends aside.
public func confirmsName(_ typed: String, _ username: String) -> Bool {
    let clean = typed.trimmingCharacters(in: .whitespacesAndNewlines)
    return !clean.isEmpty && clean.caseInsensitiveCompare(username.trimmingCharacters(in: .whitespacesAndNewlines)) == .orderedSame
}

/// The name a person goes by in the family: their display name, else their username.
public func shownName(displayName: String, username: String) -> String {
    blank(displayName) ? username : displayName
}

/// The leave sheet's lines, in order. `ownerName` names who keeps the songs only this member
/// added; `downloadsGo` is whether this device's downloads of the server go too (no other kept
/// account shares its address).
public func leaveLines(ownerName: String?, downloadsGo: Bool) -> [String] {
    let owner = ownerName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    var lines = [
        SoulColdStrings.t("family.leave.desc"),
        SoulColdStrings.t("family.leave.line_deleted"),
        owner.isEmpty ? SoulColdStrings.t("family.leave.stay_with_owner") : SoulColdStrings.t("family.leave.stay_with", ["owner": owner]),
        SoulColdStrings.t("family.leave.line_copies"),
    ]
    if downloadsGo { lines.append(SoulColdStrings.t("family.ios.leave.line_downloads")) }
    lines.append(SoulColdStrings.t("family.leave.line_again"))
    return lines
}

/// What a manager's list says while a removal runs or after it stopped.
public func removalLine(_ member: FamilyMember) -> String? {
    if member.removing { return SoulColdStrings.t("family.members.being_removed") }
    if let problem = member.removeProblem, !problem.isBlank {
        return SoulColdStrings.t("family.members.remove_stopped", ["why": problem.shown("family.remove.failed")])
    }
    return nil
}
