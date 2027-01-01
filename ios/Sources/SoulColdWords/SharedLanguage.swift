import Foundation

/// The app's resolved language, kept in the app group so the share extension speaks it too.
public enum SharedLanguage {
    public static let key = "soulcold.language"

    public static func save(_ locale: SoulColdLocale, to defaults: UserDefaults?) {
        guard let defaults, defaults.string(forKey: key) != locale.code else { return }
        defaults.set(locale.code, forKey: key)
    }

    public static func read(from defaults: UserDefaults?) -> SoulColdLocale {
        defaults?.string(forKey: key).flatMap(SoulColdLocale.init(rawValue:)) ?? .en
    }
}
