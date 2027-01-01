// The heads-up sheet a service tile opens before anything leaves the app: where it goes, the
// four steps on TuneMyMusic for that service, what to bring back and how on this platform, and
// its two buttons. The words are imports.guide.* in the catalog, equal to the server's
// docs/import-guide{,.ru}.json (pinned in fixtures/). `{service}` is the service's name and
// `{tile}` the words on TuneMyMusic's tile for it, the name when the server sends none.
package app.soulcold.ui.imports

import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.ImportServiceLink

enum class GuidePlatform { Android, Desktop }

data class ImportGuide(
    val title: String,
    val line: String,
    val steps: List<String>,
    val back: String,
    val open: String,
    val notNow: String,
)

fun importGuide(service: ImportServiceLink, platform: GuidePlatform): ImportGuide {
    val tile = service.tile.trim().ifEmpty { service.name }
    return ImportGuide(
        title = SoulColdStrings.t("imports.guide.title", "service" to service.name),
        line = SoulColdStrings.t("imports.guide.line"),
        steps = listOf(
            SoulColdStrings.t("imports.guide.step_pick", "tile" to tile),
            SoulColdStrings.t("imports.guide.step_sign_in", "service" to service.name),
            SoulColdStrings.t("imports.guide.step_export"),
            SoulColdStrings.t("imports.guide.step_save"),
        ),
        back = when (platform) {
            GuidePlatform.Android -> SoulColdStrings.t("imports.guide.back_android")
            GuidePlatform.Desktop -> SoulColdStrings.t("imports.guide.back_desktop")
        },
        open = SoulColdStrings.t("imports.guide.open"),
        notNow = SoulColdStrings.t("imports.guide.not_now"),
    )
}
