import Foundation
import SoulColdWords
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// What signing up from an invite came to: the member's username and the password they chose,
/// to sign in with like any typed one; a certificate the device does not trust yet; or why it
/// did not work, whether the server could not be reached at all, and the sign-in page in front
/// of the server when one answered (`loginSent`: the app's sign-in for it went along).
public enum JoinOutcome: Sendable, Equatable, CustomStringConvertible {
    case signedUp(username: String, password: String, at: URL?)
    case untrusted(host: String)
    case failed(String, unreachable: Bool, gateway: Gateway? = nil, loginSent: Bool = false)

    public var description: String {
        switch self {
        case .signedUp(let username, _, let at): "SignedUp(username=\(username), at=\(at?.absoluteString ?? "null"))"
        case .untrusted(let host): "Untrusted(host=\(host))"
        case .failed(let message, _, _, _): "Failed(\(message))"
        }
    }
}

public let minPassword = 8
public let maxPassword = 1024

/// What an invite still needs before it is accepted, or nil when it can go.
public func inviteProblem(displayName: String, password: String, again: String) -> String? {
    if displayName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { return SoulColdStrings.t("join.type_name") }
    if password.utf16.count < minPassword { return SoulColdStrings.pGrouped("join.password_min", count: minPassword) }
    if password.utf16.count > maxPassword { return SoulColdStrings.t("join.password_long") }
    if password != again { return SoulColdStrings.t("join.password_differ") }
    return nil
}

/// How strong a password looks, in plain words, while it is typed. Nil before anything is typed.
public func passwordStrength(_ password: String) -> String? {
    if password.isEmpty { return nil }
    let length = password.utf16.count
    if length < minPassword { return SoulColdStrings.pGrouped("join.strength_short", count: minPassword) }
    let scalars = password.unicodeScalars
    let kinds = [
        scalars.contains { $0.properties.isLowercase },
        scalars.contains { $0.properties.isUppercase },
        scalars.contains { $0.properties.numericType == .decimal },
        scalars.contains { !$0.properties.isAlphabetic && $0.properties.numericType != .decimal },
    ].filter { $0 }.count
    if length >= 16 || (length >= 12 && kinds >= 3) { return SoulColdStrings.t("join.strength_strong") }
    if length >= 12 || kinds >= 3 { return SoulColdStrings.t("join.strength_good") }
    return SoulColdStrings.t("join.strength_weak")
}

/// Accepts an invite on this device: the new member's name and the password they choose go to
/// the family page, which makes the account. The caller then signs in with that username and
/// password. `client` is made for the invite's address with the sign-in form's headers,
/// certificates and sign-in page fields, and the home address in its scope. `home`, from the
/// link, is tried when that address can't be reached at all (no connection, or its certificate
/// failed), never after the server or a sign-in page turned the invite down.
public func joinWithInvite(client: SubsonicClient, token: String, displayName: String, password: String,
                           home: URL? = nil) async -> JoinOutcome {
    let first = await joining(client, token: token, displayName: displayName, password: password)
    let unreached: Bool = switch first {
    case .failed(_, let unreachable, _, _): unreachable
    case .untrusted: true
    case .signedUp: false
    }
    guard let home, home != client.baseURL, unreached else { return first }
    let second = await joining(client.at(home), token: token, displayName: displayName, password: password)
    if case .signedUp = second { return second }
    if case .untrusted = second, !{ if case .untrusted = first { true } else { false } }() { return second }
    return first
}

private func joining(_ client: SubsonicClient, token: String, displayName: String, password: String) async -> JoinOutcome {
    let address = client.baseURL
    let refused = SoulColdStrings.t("join.refused")
    do {
        let username = try await FamilyWeb(client: client).join(token: token, password: password, displayName: displayName)
        if username.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            return .failed(SoulColdStrings.t("join.no_username"), unreachable: false)
        }
        return .signedUp(username: username, password: password, at: address)
    } catch {
        let failure = SubsonicError(error)
        if let gateway = failure.gateway {
            return .failed(GatewayWords.failure(gateway, loginSent: failure.loginSent), unreachable: false, gateway: gateway,
                           loginSent: failure.loginSent)
        }
        switch failure {
        case .wrongCredentials:
            return .failed(ServerWords.of(error)?.shown("join.refused") ?? refused, unreachable: false)
        case .unreachable(_, let certificate):
            return certificate ? .untrusted(host: address.host ?? "")
                : .failed(SoulColdStrings.t("join.unreachable"), unreachable: true)
        case .notSubsonic(_, let status, _, _):
            if status == 404 { return .failed(SoulColdStrings.t("join.no_family_signup"), unreachable: false) }
            return .failed(SoulColdStrings.t("join.not_soulcold"), unreachable: false)
        default:
            return .failed(ServerWords.of(error)?.shown("join.refused") ?? refused, unreachable: false)
        }
    }
}
