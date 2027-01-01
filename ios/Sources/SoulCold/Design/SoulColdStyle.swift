import SoulColdKit
import SwiftUI
import UIKit

extension EnvironmentValues {
    /// Every color the views below draw in: the theme showing with the accent chosen, or SoulCold's
    /// own surfaces over a cover. Set at the root from `ThemeState`.
    @Entry var soulcoldPalette: ResolvedPalette = SoulColdPalette.soulcold
}

/// One of the palette's colors, resolved from the environment wherever it is drawn, so a view
/// over a cover and a view on the page draw the same name in their own colors.
struct SoulColdTone: ShapeStyle, Sendable, Hashable {
    enum Role: Sendable, Hashable {
        case background, backgroundSecondary, backgroundTertiary, surfaceRaised, sheetFill, edge, hairline
        case panelFill, panelRim
        case textPrimary, textSecondary, textMuted, selectedWords
        case accent, accentHover, accentTonal, accentSelected, accentFill, onAccentFill, onAccent, focusRing, menuPress
        case complement, third, offTrack, highlight
        case glazeFilm, glazeSelected
        case inkPrimary, inkSecondary, inkTertiary, inkQuaternary, inkQuinary
        case errorWords, cautionWords, tagWords, tagFill
    }

    let role: Role

    init(_ role: Role) { self.role = role }

    func resolve(in environment: EnvironmentValues) -> Color { environment.soulcoldPalette.color(role) }
}

extension ResolvedPalette {
    /// The color drawn for `role`.
    func color(_ role: SoulColdTone.Role) -> Color { Color(argb: argb(role)) }

    /// The `0xAARRGGBB` drawn for `role`.
    func argb(_ role: SoulColdTone.Role) -> UInt32 {
        switch role {
        case .background: page
        case .backgroundSecondary: backgroundSecondary
        case .backgroundTertiary: card
        case .surfaceRaised: raised
        case .sheetFill: sheet
        case .edge: edge
        case .hairline: alphaArgb(ink, 80)
        // A card on a light page is solid, or the shadows under it show through and gray it;
        // its top edge is the theme's edge color, since dark ink there reads as a crease.
        case .panelFill: light ? card : backgroundSecondary
        case .panelRim: light ? alphaArgb(edge, 320) : alphaArgb(text, 80)
        case .textPrimary: text
        case .textSecondary: secondary
        case .textMuted: muted
        case .selectedWords: accents.selectedWords
        case .accent: accents.accent
        case .accentHover: accents.hover
        case .accentTonal: accents.tonal
        case .accentSelected: accents.selected
        case .accentFill: accents.fill
        case .onAccentFill: accents.onFill
        case .onAccent: accents.onAccent
        case .focusRing: accents.focusRing
        case .menuPress: accents.menuPress
        case .complement: complement
        case .highlight: theme == .soulcold ? text : complement
        case .third: third
        case .offTrack: offTrack
        case .glazeFilm: glazeFilm
        case .glazeSelected: light ? accents.selected : alphaArgb(0xFF00_0000, 720)
        case .inkPrimary: inkPrimary
        case .inkSecondary: inkSecondary
        case .inkTertiary: inkTertiary
        case .inkQuaternary: inkQuaternary
        case .inkQuinary: inkQuinary
        case .errorWords: errorWords
        case .cautionWords: cautionWords
        case .tagWords: tagWords
        case .tagFill: tagFill
        }
    }

    /// Whether the glass carries an accent other than the theme's own.
    var glassTinted: Bool { accents.glassAccent != theme.base.accent }

    /// The tint laid into SoulCold's glass while the glass takes the accent: on a dark theme the accent
    /// pulled toward black, on a light one the accent's light form, at the same opacity. Untinted,
    /// a dark theme keeps SoulCold's faint dim and a light one is Apple's own glass with no film.
    var glazeFilm: UInt32 {
        guard glassTinted else { return light ? 0 : SoulColdPalette.glazeFilm.argb }
        let dark = glassFilm(accent: RGBA(argb: accents.glassAccent), tinted: true)
        guard light else { return dark.argb }
        return alphaArgb(accents.glassAccent, Int((dark.alpha * 1000).rounded()))
    }

    /// The tint for SoulCold's glass, or nil where the glass is Apple's own with no film.
    var glassTintColor: Color? { glazeFilm == 0 ? nil : Color(argb: glazeFilm) }

    /// A shadow at `alpha`, scaled by how strong this theme's shadows are: black on a dark theme,
    /// the theme's own ink on a light one.
    func shadowColor(_ alpha: Double) -> Color {
        (light ? Color(argb: ink) : Color.black).opacity(alpha * Double(shadow) / 1000)
    }

    /// A dark film's color in this theme: black on a dark theme; on a light one the sheet at half
    /// again the opacity, at most 0.92.
    func filmColor(_ alpha: Double) -> Color {
        light ? Color(argb: sheet).opacity(min(0.92, 0.5 + alpha)) : Color.black.opacity(alpha)
    }

    /// Inside a selected row: the secondary, muted and accent words become the small-words color
    /// tested on the selected fill.
    var onSelectedRow: ResolvedPalette {
        var p = self
        p.secondary = accents.selectedWords
        p.muted = accents.selectedWords
        p.accents.accent = accents.selectedWords
        return p
    }
}

extension RGBA {
    /// The color as `0xAARRGGBB`, each channel rounded to a byte.
    var argb: UInt32 { UInt32(max(0, min(255, (alpha * 255).rounded()))) << 24 | hex }
}

/// Winters' Glass, the palette every SoulCold app shares, in the theme showing. On iPhone the glass
/// itself is Apple's Liquid Glass; these colors are what sits under and in it. Each one resolves
/// where it is drawn; a view that needs a plain `Color` reads `@Environment(\.soulcoldPalette)`.
enum SoulColdColor {
    static let background = SoulColdTone(.background)
    /// A low-alpha wash that tints glass panels.
    static let backgroundSecondary = SoulColdTone(.backgroundSecondary)
    /// The solid surface under cards and glazed controls, and the artwork placeholder tile.
    static let backgroundTertiary = SoulColdTone(.backgroundTertiary)
    /// The accent chosen in Appearance, in the theme's form: selected states, sliders, switches,
    /// focus rings and filled buttons.
    static let accent = SoulColdTone(.accent)
    static let accentHover = SoulColdTone(.accentHover)
    static let surfaceRaised = SoulColdTone(.surfaceRaised)
    static let textPrimary = SoulColdTone(.textPrimary)
    /// Words stay in the theme's own secondary color whatever the accent.
    static let textSecondary = SoulColdTone(.textSecondary)
    /// The quietest words, still 4.5:1 on every layer.
    static let textMuted = SoulColdTone(.textMuted)
    /// Secondary, muted and accent words on a selected row.
    static let selectedWords = SoulColdTone(.selectedWords)
    static let error = Color(SoulColdPalette.error)
    /// An error note's words and glyph: one red for light themes and one for dark, each reading at
    /// 4.5:1 on every surface of its themes.
    static let errorWords = SoulColdTone(.errorWords)
    /// Words that warn (a failed download, a server's no): the signal orange on dark themes and a
    /// deeper orange on light ones, each reading on every surface of its themes.
    static let cautionWords = SoulColdTone(.cautionWords)
    /// The quiet Optional tag after a field's name: the accent's words on the accent's tonal fill.
    static let tagWords = SoulColdTone(.tagWords)
    static let tagFill = SoulColdTone(.tagFill)
    /// A standard button's resting fill.
    static let accentTonal = SoulColdTone(.accentTonal)
    /// A selected list row.
    static let accentSelected = SoulColdTone(.accentSelected)
    /// The filled button, and the words on it.
    static let accentFill = SoulColdTone(.accentFill)
    static let onAccentFill = SoulColdTone(.onAccentFill)
    static let focusRing = SoulColdTone(.focusRing)
    /// A menu row under the finger: the selected row's tint, half as strong.
    static let menuPress = SoulColdTone(.menuPress)
    /// The theme's highlight and placeholder colors.
    static let complement = SoulColdTone(.complement)
    /// What is liked or counted: the complement, or the words' white in SoulCold, as it always was.
    static let highlight = SoulColdTone(.highlight)
    static let third = SoulColdTone(.third)
    /// A switch's track while off.
    static let offTrack = SoulColdTone(.offTrack)
    /// The edge round a card.
    static let edge = SoulColdTone(.edge)
    /// A destructive action's words; its icon stays in the words' color.
    static let destructive = Color(SoulColdPalette.destructive)
    static let signalRed = Color(SoulColdPalette.signalRed)
    static let signalOrange = Color(SoulColdPalette.signalOrange)
    static let signalYellow = Color(SoulColdPalette.signalYellow)
    static let signalGreen = Color(SoulColdPalette.signalGreen)
    static let signalBlue = Color(SoulColdPalette.signalBlue)
    /// A sheet's fill.
    static let sheetFill = SoulColdTone(.sheetFill)
    /// The film in SoulCold's glass, carrying the accent while Color the glass is on.
    static let glazeFilm = SoulColdTone(.glazeFilm)
    /// The pill that marks the chosen item inside glass.
    static let glazeSelected = SoulColdTone(.glazeSelected)
    /// Hairlines between rows of a menu.
    static let hairline = SoulColdTone(.hairline)
    /// The app icon's lavender, used where SoulCold marks something as its own.
    static let lavender = Color(hex: 0x9C8AF0)
    /// A strip's action chips on its glass: the main action, and the quieter one beside it.
    static let chipStrong = Color.white.opacity(0.14)
    static let chip = Color.white.opacity(0.07)
}

/// The theme's ink at falling opacities, for what has no SoulCold color of its own.
enum SoulColdInkColor {
    static let primary = SoulColdTone(.inkPrimary)
    static let secondary = SoulColdTone(.inkSecondary)
    static let tertiary = SoulColdTone(.inkTertiary)
    static let quaternary = SoulColdTone(.inkQuaternary)
    static let quinary = SoulColdTone(.inkQuinary)
    /// How faint a control that cannot be used right now is.
    static let disabled = SoulColdInk.disabledAlpha
}

/// Black at `alpha` as a shadow or contour in the theme showing, resolved where it is drawn.
struct SoulColdShade: ShapeStyle, Sendable, Hashable {
    let alpha: Double

    init(_ alpha: Double) { self.alpha = alpha }

    func resolve(in environment: EnvironmentValues) -> Color { environment.soulcoldPalette.shadowColor(alpha) }
}

/// A dark film at `alpha` laid behind words, in the theme showing, resolved where it is drawn.
struct SoulColdFilm: ShapeStyle, Sendable, Hashable {
    let alpha: Double

    init(_ alpha: Double) { self.alpha = alpha }

    func resolve(in environment: EnvironmentValues) -> Color { environment.soulcoldPalette.filmColor(alpha) }
}

/// A shadow in the theme's strength.
private struct SoulColdShadow: ViewModifier {
    let alpha: Double
    let radius: CGFloat
    let x: CGFloat
    let y: CGFloat
    @Environment(\.soulcoldPalette) private var palette

    func body(content: Content) -> some View {
        content.shadow(color: palette.shadowColor(alpha), radius: radius, x: x, y: y)
    }
}

/// SoulCold's glass: Apple's own, tinted only while the glass takes the accent.
private struct SoulColdGlassFace<S: Shape>: ViewModifier {
    let shape: S
    let film: Color?
    let interactive: Bool
    let lifted: Bool
    @Environment(\.soulcoldPalette) private var palette

    func body(content: Content) -> some View {
        var glass = Glass.regular
        if lifted {
            glass = glass.tint(palette.light ? Color.white.opacity(lightLiftWhite) : palette.color(.textPrimary).opacity(0.14))
        } else if let tint = film ?? palette.glassTintColor {
            glass = glass.tint(tint)
        }
        if interactive { glass = glass.interactive() }
        return content
            .glassEffect(glass, in: shape)
            .shadow(color: lifted && palette.light ? palette.shadowColor(lightLiftShadow) : .clear, radius: 4, y: 2)
    }
}

/// How a lifted glass stands out on a light theme: white in its tint (the text color there
/// would only grey it) and a soft shadow under it, so the main button of a pair reads as raised.
private let lightLiftWhite = 0.6
private let lightLiftShadow = 0.14

extension View {
    /// SoulCold's glass in `shape`: Apple's untinted glass, or tinted with `film` (or with the accent
    /// while the glass takes it). `interactive` lets it answer the finger the way Liquid Glass
    /// controls do; `lifted` brightens it, for the main button of a pair, on light themes too.
    func soulcoldGlass<S: Shape>(_ shape: S, film: Color? = nil, interactive: Bool = false, lifted: Bool = false) -> some View {
        modifier(SoulColdGlassFace(shape: shape, film: film, interactive: interactive, lifted: lifted))
    }

    /// A black shadow at `alpha`, scaled by the theme's shadow strength.
    func soulcoldShadow(_ alpha: Double, radius: CGFloat, x: CGFloat = 0, y: CGFloat = 0) -> some View {
        modifier(SoulColdShadow(alpha: alpha, radius: radius, x: x, y: y))
    }

    /// Draws what is inside over a cover: SoulCold's own surfaces and words with the accent in its
    /// form for dark surfaces, and the system's own parts dark.
    func soulcoldOverArt() -> some View { modifier(OverArt()) }

    /// A selected row's fill in `shape`, with the secondary, muted and accent words inside it in
    /// the color tested on that fill. Nothing changes while `on` is false.
    func soulcoldSelectedFill<S: Shape>(_ shape: S = Rectangle(), on: Bool = true) -> some View {
        modifier(SelectedFill(shape: shape, on: on))
    }

    /// The words inside a selected row whose fill is drawn elsewhere: while `on`, the secondary,
    /// muted and accent words take the color tested on the selected fill.
    func soulcoldOnSelectedFill(_ on: Bool = true) -> some View { modifier(OnSelectedFill(on: on)) }
}

private struct OverArt: ViewModifier {
    @Environment(\.soulcoldPalette) private var palette

    func body(content: Content) -> some View {
        let dark = overArtPalette(palette)
        return content
            .environment(\.soulcoldPalette, dark)
            .environment(\.colorScheme, .dark)
            .tint(dark.color(.accent))
    }
}

private struct OnSelectedFill: ViewModifier {
    let on: Bool
    @Environment(\.soulcoldPalette) private var palette

    func body(content: Content) -> some View {
        content.environment(\.soulcoldPalette, on ? palette.onSelectedRow : palette)
    }
}

private struct SelectedFill<S: Shape>: ViewModifier {
    let shape: S
    let on: Bool
    @Environment(\.soulcoldPalette) private var palette

    func body(content: Content) -> some View {
        content
            .environment(\.soulcoldPalette, on ? palette.onSelectedRow : palette)
            .background { if on { shape.fill(palette.color(.accentSelected)) } }
    }
}

/// Corner sizes, the same steps every SoulCold app uses.
enum SoulColdRadius {
    static let chrome = CGFloat(SoulColdRadii.chrome)
    static let chromeSmall = CGFloat(SoulColdRadii.chromeSmall)
    static let row = CGFloat(SoulColdRadii.row)
    static let artXs = CGFloat(SoulColdRadii.artXs)
    static let artS = CGFloat(SoulColdRadii.artS)
    static let artM = CGFloat(SoulColdRadii.artM)
    static let artL = CGFloat(SoulColdRadii.artL)
    static let dialog = CGFloat(SoulColdRadii.dialog)
    static let panel = CGFloat(SoulColdRadii.panel)
    static let xs = CGFloat(SoulColdRadii.xs)
    static let s = CGFloat(SoulColdRadii.s)
    static let m = CGFloat(SoulColdRadii.m)
    static let l = CGFloat(SoulColdRadii.l)
}

extension Color {
    init(hex: UInt32, opacity: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: opacity
        )
    }

    init(_ rgba: RGBA) {
        self.init(.sRGB, red: rgba.red, green: rgba.green, blue: rgba.blue, opacity: rgba.alpha)
    }
}

extension Font {
    /// The type scale, on SF. Sizes follow the phone's text size, as the other apps' do.
    static var soulcoldDisplay: Font { soulcold(32, .black, .largeTitle) }
    static var soulcoldTitle: Font { soulcold(24, .black, .title1) }
    static var soulcoldHeadline: Font { soulcold(20, .bold, .title3) }
    static var soulcoldSection: Font { soulcold(18, .bold, .headline) }
    static var soulcoldBody: Font { soulcold(16, .medium, .body) }
    static var soulcoldBodySmall: Font { soulcold(14, .regular, .subheadline) }
    static var soulcoldCaption: Font { soulcold(12, .regular, .caption1) }
    static var soulcoldLabel: Font { soulcold(13.5, .semibold, .footnote) }
    /// The sign-in form's roles. A group's title, and Advanced's: 17 semibold, as the headline.
    static var soulcoldFormGroup: Font { soulcold(17, .semibold, .headline) }
    /// A setting's name: 15 medium.
    static var soulcoldFormName: Font { soulcold(15, .medium, .subheadline) }
    /// A value, and the words typed in a field: 15 regular.
    static var soulcoldFormValue: Font { soulcold(15, .regular, .subheadline) }
    /// The line under a setting's name: 13 regular, as the footnote.
    static var soulcoldFormDescription: Font { soulcold(13, .regular, .footnote) }
    /// A note or an error under a card: 14 regular.
    static var soulcoldFormNote: Font { soulcold(14, .regular, .subheadline) }
    /// The sign-in page's title: 34 semibold.
    static var soulcoldSignInTitle: Font { soulcold(CGFloat(HorizonForm.titleSize), .semibold, .largeTitle) }
    /// A joined field's small name, and the words typed in it.
    static var soulcoldJoinedLabel: Font { soulcold(12, .medium, .caption1) }
    static var soulcoldJoinedValue: Font { soulcold(16, .medium, .body) }
    /// The words on the sign-in page's main button: 16 semibold.
    static var soulcoldSignInButton: Font { soulcold(16, .semibold, .body) }
    /// The Optional tag: 11 semibold, as caption 2.
    static var soulcoldFormTag: Font { soulcold(11, .semibold, .caption2) }

    /// A size from the scale, grown or shrunk with the phone's text size.
    static func soulcold(_ size: CGFloat, _ weight: UIFont.Weight, _ style: UIFont.TextStyle = .body) -> Font {
        Font(UIFontMetrics(forTextStyle: style).scaledFont(for: .systemFont(ofSize: size, weight: weight)) as CTFont)
    }
}

/// The display title's letter spacing.
let soulcoldDisplayTracking: CGFloat = -0.5
