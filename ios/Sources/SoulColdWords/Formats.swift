import Foundation

// Numbers, sizes, days and clock times in the app's language, never the device's own locale.

public func formatCount(_ value: Int, locale: SoulColdLocale? = nil) -> String {
    formatGroupedNumber(Int64(value), locale: locale ?? SoulColdStrings.shared.currentLocale)
}

public func formatSize(_ bytes: Int64, locale: SoulColdLocale? = nil) -> String {
    let shown = locale ?? SoulColdStrings.shared.currentLocale
    let words = SoulColdStrings.shared.forLocale(shown)
    let gb = Double(bytes) / 1_000_000_000
    if bytes <= 0 { return "0\u{00A0}" + words.get("unit.gb") }
    if gb < 0.1 { return decimal(Double(bytes) / 1_000_000, places: 0, shown) + "\u{00A0}" + words.get("unit.mb") }
    return decimal(gb, places: gb < 100 ? 1 : 0, shown) + "\u{00A0}" + words.get("unit.gb")
}

public func formatDay(_ date: Date, locale: SoulColdLocale? = nil, zone: TimeZone = .current) -> String {
    let formatter = DateFormatter()
    formatter.locale = foundationLocale(locale ?? SoulColdStrings.shared.currentLocale)
    formatter.dateStyle = .medium
    formatter.timeStyle = .none
    formatter.timeZone = zone
    return formatter.string(from: date)
}

public func formatClock(_ date: Date, zone: TimeZone = .current) -> String {
    let formatter = DateFormatter()
    formatter.locale = Locale(identifier: "en_US_POSIX")
    formatter.dateFormat = "HH:mm"
    formatter.timeZone = zone
    return formatter.string(from: date)
}

/// The Foundation locale a date is written in, for each catalog the app ships.
private func foundationLocale(_ locale: SoulColdLocale) -> Locale {
    switch locale {
    case .en: Locale(identifier: "en_US")
    case .ru: Locale(identifier: "ru_RU")
    case .zh: Locale(identifier: "zh_CN")
    }
}

private func decimal(_ value: Double, places: Int, _ locale: SoulColdLocale) -> String {
    var text = String(format: places == 0 ? "%.0f" : "%.1f", locale: Locale(identifier: "en_US_POSIX"), value)
    if text.hasSuffix(".0") { text.removeLast(2) }
    return locale == .ru ? text.replacingOccurrences(of: ".", with: ",") : text
}
