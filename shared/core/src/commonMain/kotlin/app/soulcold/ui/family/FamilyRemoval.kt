// Removing someone from the family (managers) and leaving it (members), as every app shows it:
// each sheet's state (choices, the typed name that confirms, whether the call runs, and an error
// shown inside the sheet) and its words. A manager may remove anyone but themselves, and only the
// owner may remove a co-admin. Typing the username confirms, compared case-insensitively after
// trimming. While the call runs the sheet cannot close. The server may answer 202 when moving
// songs takes longer than ten seconds: the member then shows as being removed until it is done.
// After leaving, the app takes the account off this device and its sign-in screen says so.
package app.soulcold.ui.family

import app.soulcold.connection.Said
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.FamilyMe
import app.soulcold.subsonic.FamilyMember
import app.soulcold.subsonic.FamilyRole
import app.soulcold.subsonic.MemberFiles

fun mayRemove(me: FamilyMe?, member: FamilyMember): Boolean =
    me != null &&
        !member.username.equals(me.username, ignoreCase = true) &&
        !member.removing &&
        (me.role == FamilyRole.Owner || member.role != FamilyRole.CoAdmin)

fun typedMatches(typed: String, username: String): Boolean = username.isNotBlank() && typed.trim().equals(username, ignoreCase = true)

data class RemoveSheet(
    val member: FamilyMember,
    val files: MemberFiles = MemberFiles.Keep,
    val keepAccount: Boolean = false,
    val typed: String = "",
    val working: Boolean = false,
    val error: Said? = null,
    val id: Int = 0,
) {
    val name: String get() = member.displayName.ifBlank { member.username }
    val canConfirm: Boolean get() = !working && typedMatches(typed, member.username)
    val title: String get() = SoulColdStrings.t("family.remove.title", "name" to name)
    val line: String get() = SoulColdStrings.t("family.remove.sub")
    val filesTitle: String get() = SoulColdStrings.t("family.remove.their_songs")
    val keepAccountTitle: String get() = SoulColdStrings.t("family.remove.keep_account")
    val keepAccountLine: String get() = SoulColdStrings.t("family.remove.keep_account_help")
    val typeLabel: String get() = SoulColdStrings.t("family.remove.type_to_confirm", "username" to member.username)
    val button: String get() = SoulColdStrings.t("family.remove.button", "name" to name)
    val errorText: String? get() = error?.text()
}

val REMOVE_FROM_FAMILY: String get() = SoulColdStrings.t("family.member.remove")
val CANCEL: String get() = SoulColdStrings.t("family.common.cancel")

fun filesTitle(files: MemberFiles): String = when (files) {
    MemberFiles.Keep -> SoulColdStrings.t("family.remove.keep")
    MemberFiles.Promote -> SoulColdStrings.t("family.remove.promote")
    MemberFiles.Delete -> SoulColdStrings.t("family.remove.delete")
}

fun filesLine(files: MemberFiles): String = when (files) {
    MemberFiles.Keep -> SoulColdStrings.t("family.remove.keep_help")
    MemberFiles.Promote -> SoulColdStrings.t("family.remove.promote_help")
    MemberFiles.Delete -> SoulColdStrings.t("family.remove.delete_help")
}

fun removedLine(name: String): String = SoulColdStrings.t("family.remove.gone", "name" to name)

fun stillMovingLine(name: String): String = SoulColdStrings.t("family.remove.moving", "name" to name)

data class LeaveSheet(
    val username: String,
    val ownerName: String? = null,
    val deviceDownloads: Boolean = false,
    val typed: String = "",
    val working: Boolean = false,
    val error: Said? = null,
    val id: Int = 0,
) {
    val canConfirm: Boolean get() = !working && typedMatches(typed, username)
    val title: String get() = SoulColdStrings.t("family.leave.sheet_title")
    val lines: List<String>
        get() = listOfNotNull(
            SoulColdStrings.t("family.leave.desc"),
            SoulColdStrings.t("family.leave.line_deleted"),
            ownerName?.trim()?.takeIf(String::isNotEmpty)?.let { SoulColdStrings.t("family.leave.stay_with", "owner" to it) }
                ?: SoulColdStrings.t("family.leave.stay_with_owner"),
            SoulColdStrings.t("family.leave.line_copies"),
            if (deviceDownloads) SoulColdStrings.t("family.leave.line_downloads") else null,
            SoulColdStrings.t("family.leave.line_again"),
        )
    val typeLabel: String get() = SoulColdStrings.t("family.leave.type_to_confirm", "username" to username)
    val button: String get() = SoulColdStrings.t("family.leave.title")
    val errorText: String? get() = error?.text()
}

data class Left(val accountId: String?, val host: String) {
    val line: String get() = leftLine(host)
}

fun leftLine(host: String): String = SoulColdStrings.t("family.leave.left", "host" to host)
