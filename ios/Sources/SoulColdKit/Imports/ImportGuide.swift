import Foundation
import SoulColdWords

// The heads-up sheet a service's tile opens before TuneMyMusic: where it goes, the four steps
// that name the service, what to bring back and how on this phone, and its two buttons. The
// words are the shared `imports.guide.*` ones every SoulCold surface uses.

/// The steps for one service, in the language shown.
public struct ImportGuide: Sendable, Equatable {
    public var serviceId: String
    public var title: String
    public var line: String
    public var steps: [String]
    public var back: String
    public var open: String
    public var notNow: String

    public init(_ service: ImportServiceLink) {
        let names = ["service": service.name, "tile": service.shownTile]
        serviceId = service.id
        title = SoulColdStrings.t("imports.guide.title", names)
        line = SoulColdStrings.t("imports.guide.line", names)
        steps = [
            SoulColdStrings.t("imports.guide.step_pick", names),
            SoulColdStrings.t("imports.guide.step_sign_in", names),
            SoulColdStrings.t("imports.guide.step_export", names),
            SoulColdStrings.t("imports.guide.step_save", names),
        ]
        back = SoulColdStrings.t("imports.guide.back_ios", names)
        open = SoulColdStrings.t("imports.guide.open", names)
        notNow = SoulColdStrings.t("imports.guide.not_now", names)
    }
}
