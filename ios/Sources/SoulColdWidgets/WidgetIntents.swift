import AppIntents
import SoulColdIntents

/// The intents the widgets' buttons take from SoulColdIntents.
struct SoulColdWidgetIntents: AppIntentsPackage {
    static var includedPackages: [any AppIntentsPackage.Type] { [SoulColdIntentsPackage.self] }
}
