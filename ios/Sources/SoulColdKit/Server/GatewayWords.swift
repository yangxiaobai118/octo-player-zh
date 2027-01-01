import Foundation
import SoulColdWords

/// Every word the iPhone app says about a sign-in page in front of a server. Android and the
/// desktop say the same; both are checked against fixtures/gateway/words.json. Each word is a
/// `gateway.*` key, read in the language of the moment; the brands keep their own names.
public enum GatewayWords {
    public static var sectionLabel: String { SoulColdStrings.t("gateway.label_section") }
    public static var caption: String { SoulColdStrings.t("gateway.label_caption") }
    public static var clientIdLabel: String { SoulColdStrings.t("gateway.label_client_id") }
    public static var clientSecretLabel: String { SoulColdStrings.t("gateway.label_client_secret") }
    public static var joinHint: String { SoulColdStrings.t("gateway.join_hint") }
    public static var shareLine: String { SoulColdStrings.t("gateway.share_line") }
    public static var playFailure: String { SoulColdStrings.t("gateway.play_failure") }
    public static var needsHttps: String { SoulColdStrings.t("gateway.needs_https") }
    public static var rowNeedsHttps: String { SoulColdStrings.t("gateway.row_needs_https") }
    public static var bothPassword: String { SoulColdStrings.t("gateway.problem_both_password") }
    public static var bothToken: String { SoulColdStrings.t("gateway.problem_both_token") }
    public static var colon: String { SoulColdStrings.t("gateway.problem_colon") }
    public static var control: String { SoulColdStrings.t("gateway.problem_control") }
    public static var reservedRow: String { SoulColdStrings.t("gateway.problem_reserved_row") }
    /// The line under Sign in while the sign-in page's group calls out a failure: a button that
    /// brings the group back into view. A no-break space keeps its last two words together, so a
    /// wrapped line never ends on one word.
    public static var pointer: String { SoulColdStrings.t("gateway.pointer") }

    public static func name(_ gateway: Gateway) -> String {
        switch gateway {
        case .authentik: "Authentik"
        case .authelia: "Authelia"
        case .cloudflareAccess: "Cloudflare Access"
        case .passwordPrompt: SoulColdStrings.t("gateway.name_password_prompt")
        case .signInPage: SoulColdStrings.t("gateway.name_sign_in_page")
        }
    }

    /// The same, short enough for a server's row in the list.
    public static func row(_ gateway: Gateway, loginSent: Bool) -> String {
        switch (gateway, loginSent) {
        case (.authentik, false): SoulColdStrings.t("gateway.row.authentik.in_front")
        case (.authelia, false): SoulColdStrings.t("gateway.row.authelia.in_front")
        case (.cloudflareAccess, false): SoulColdStrings.t("gateway.row.cloudflare_access.in_front")
        case (.passwordPrompt, false): SoulColdStrings.t("gateway.row.password_prompt.in_front")
        case (.signInPage, false): SoulColdStrings.t("gateway.row.sign_in_page.in_front")
        case (.authentik, true): SoulColdStrings.t("gateway.row.authentik.refused")
        case (.authelia, true): SoulColdStrings.t("gateway.row.authelia.refused")
        case (.cloudflareAccess, true): SoulColdStrings.t("gateway.row.cloudflare_access.refused")
        case (.passwordPrompt, true): SoulColdStrings.t("gateway.row.password_prompt.refused")
        case (.signInPage, true): SoulColdStrings.t("gateway.row.sign_in_page.refused")
        }
    }

    /// What answered in the server's place, and what to do. `loginSent`: the app's own sign-in
    /// for it went along, and it said no.
    public static func failure(_ gateway: Gateway, loginSent: Bool) -> String {
        switch (gateway, loginSent) {
        case (.authentik, false): SoulColdStrings.t("gateway.failure.authentik.in_front")
        case (.authelia, false): SoulColdStrings.t("gateway.failure.authelia.in_front")
        case (.cloudflareAccess, false): SoulColdStrings.t("gateway.failure.cloudflare_access.in_front")
        case (.passwordPrompt, false): SoulColdStrings.t("gateway.failure.password_prompt.in_front")
        case (.signInPage, false): SoulColdStrings.t("gateway.failure.sign_in_page.in_front")
        case (.authentik, true): SoulColdStrings.t("gateway.refused_authentik")
        case (.authelia, true): SoulColdStrings.t("gateway.refused_authelia")
        case (.cloudflareAccess, true): SoulColdStrings.t("gateway.refused_cloudflare_access")
        case (.passwordPrompt, true): SoulColdStrings.t("gateway.refused_password_prompt")
        case (.signInPage, true): SoulColdStrings.t("gateway.refused_sign_in_page")
        }
    }

    /// A failure's words as the sign-in page group's own error note shows them, under the fields
    /// it names: "under Advanced" there reads "above", kept with "fields" so it never ends a
    /// wrapped note alone. Every failure that sends the person under Advanced ends with one of the
    /// two `gateway.tail.*_under_advanced` sentences, in every language.
    public static func inGroup(_ text: String) -> String {
        text.replacingOccurrences(of: SoulColdStrings.t("gateway.otherwise_fill_under_advanced"), with: SoulColdStrings.t("gateway.otherwise_fill_above"))
            .replacingOccurrences(of: SoulColdStrings.t("gateway.fill_under_advanced"), with: SoulColdStrings.t("gateway.fill_above"))
    }

    /// How to fill in the fields for that gateway.
    public static func hint(_ gateway: Gateway) -> String {
        switch gateway {
        case .authentik: SoulColdStrings.t("gateway.hint_authentik")
        case .authelia: SoulColdStrings.t("gateway.hint_authelia")
        case .cloudflareAccess: SoulColdStrings.t("gateway.hint_cloudflare_access")
        case .passwordPrompt: SoulColdStrings.t("gateway.hint_password_prompt")
        case .signInPage: SoulColdStrings.t("gateway.hint_sign_in_page")
        }
    }

    /// The note under the sign-in page group when a kind is picked and no sign-in page was met: how
    /// to get a service token. Nil when there is nothing to add.
    public static func tip(_ kind: GatewayKind) -> String? {
        kind == .cloudflareToken ? hint(.cloudflareAccess) : nil
    }

    public static func kindLabel(_ kind: GatewayKind) -> String {
        switch kind {
        case .none: SoulColdStrings.t("gateway.kind_none")
        case .password: SoulColdStrings.t("gateway.kind_password")
        case .cloudflareToken: SoulColdStrings.t("gateway.kind_service_token")
        }
    }

    /// The line under a kind in the choice: what each is for. None has none.
    public static func kindHelper(_ kind: GatewayKind) -> String? {
        switch kind {
        case .none: nil
        case .password: SoulColdStrings.t("gateway.kind_password_helper")
        case .cloudflareToken: "Cloudflare Access"
        }
    }

    /// The names of a kind's two field rows: Cloudflare's own for a service token, the met sign-in
    /// page's own when it is one whose words are known, and otherwise names that never read like
    /// the server's own username and password.
    public static func fieldLabels(_ kind: GatewayKind, detected: Gateway?) -> (first: String, second: String) {
        if kind == .cloudflareToken { return (clientIdLabel, clientSecretLabel) }
        switch detected {
        case .authentik?: return (SoulColdStrings.t("gateway.field_authentik_username"), SoulColdStrings.t("gateway.field_app_password"))
        case .authelia?: return (SoulColdStrings.t("gateway.field_authelia_username"), SoulColdStrings.t("gateway.field_authelia_password"))
        default: return (SoulColdStrings.t("gateway.field_page_username"), SoulColdStrings.t("gateway.field_page_password"))
        }
    }

    /// The words for an error a sign-in page in front of the server caused, or nil when none did.
    public static func failureFor(_ error: Error) -> String? {
        let known = SubsonicError(error)
        return known.gateway.map { failure($0, loginSent: known.loginSent) }
    }
}
