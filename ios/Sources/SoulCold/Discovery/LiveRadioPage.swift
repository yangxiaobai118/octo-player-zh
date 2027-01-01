import SoulColdKit
import SwiftUI
import UIKit

/// Live radio near you: one line with the place, the order and the radius, then every station
/// the Radio Browser catalog lists around the place that this app plays. Tapping a station plays
/// it; its menu keeps it on the phone, or, for a server's admin, adds it to the server.
struct LiveRadioPage: View {
    @Environment(Player.self) private var player
    @State private var radio = LiveRadioStore.shared
    @State private var choosing = false
    @State private var adding: String?

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 0) {
                PageHeader("Live radio near you")
                if let place = radio.place {
                    controlLine(place)
                    content(place)
                } else {
                    PlaceChooser { radio.choose($0) }
                        .padding(.top, 4)
                }
                Text("Station list from Radio Browser, a free catalog kept by its listeners.")
                    .font(.soulcoldCaption)
                    .foregroundStyle(SoulColdColor.textMuted)
                    .padding(.horizontal, 20)
                    .padding(.top, 24)
            }
            .padding(.top, pageTopGap)
            .animation(.easeInOut(duration: 0.2), value: radio.found)
            .animation(.easeInOut(duration: 0.2), value: radio.sort)
        }
        .scrollDismissesKeyboard(.interactively)
        .barClearance()
        .refreshable { await radio.refresh() }
        .onAppear { radio.shownAgain() }
        .sheet(isPresented: $choosing) {
            PlaceChooser(inSheet: true) { place in
                choosing = false
                radio.choose(place)
            }
            .presentationDetents([.medium, .large])
            .presentationDragIndicator(.visible)
        }
    }

    // MARK: The place and the choices

    /// Line two: the place, which opens the place chooser, then the order and the radius, which
    /// move into More, the order first, on a phone with no room for them.
    private func controlLine(_ place: LivePlace) -> some View {
        ControlLine(overflow: [orderOverflow, radiusOverflow]) {
            Button { choosing = true } label: { ChoiceChip(text: place.label, systemImage: "location.fill") }
                .buttonStyle(.plain)
                .accessibilityLabel("Near \(place.label)")
                .accessibilityHint("Change the place")
        } actions: {
            EmptyView()
        }
    }

    private var orderPicker: some View {
        Picker("Order", selection: Binding(get: { radio.sort }, set: { radio.setSort($0) })) {
            ForEach(LiveSort.allCases, id: \.self) { sort in
                Label(sort.label, systemImage: sort == .distance ? "location" : "flame").tag(sort)
            }
        }
    }

    private var radiusPicker: some View {
        Picker("Within", selection: Binding(get: { radio.radiusIndex }, set: { radio.setRadius($0) })) {
            ForEach(Array(radio.radiusChoices.enumerated()), id: \.offset) { index, choice in
                Text("Within \(choice.label)").tag(index)
            }
        }
    }

    private var orderOverflow: LineOverflow {
        LineOverflow("order", priority: 1) {
            Menu { orderPicker } label: { ChoiceChip(text: radio.sort.label, systemImage: "arrow.up.arrow.down") }
                .accessibilityLabel("Order: \(radio.sort.label)")
        } row: {
            Menu { orderPicker } label: { Label("Order: \(radio.sort.label)", systemImage: "arrow.up.arrow.down") }
        }
    }

    private var radiusOverflow: LineOverflow {
        LineOverflow("radius", priority: 2) {
            Menu { radiusPicker } label: { ChoiceChip(text: "Within \(radio.radius.label)", systemImage: "scope") }
                .accessibilityLabel("Within \(radio.radius.label)")
        } row: {
            Menu { radiusPicker } label: { Label("Within \(radio.radius.label)", systemImage: "scope") }
        }
    }

    // MARK: The stations

    @ViewBuilder
    private func content(_ place: LivePlace) -> some View {
        switch radio.found {
        case .noPlace, .loading:
            LoadingSpinner(size: 22).frame(maxWidth: .infinity).padding(.top, 24)
        case .failed(let words):
            Text(words).font(.soulcoldBodySmall).foregroundStyle(SoulColdColor.textMuted).padding(.horizontal, 20)
            GlazeButton("Try again", size: .medium) { radio.load() }
                .padding(.horizontal, 20)
                .padding(.top, 12)
        case .ready:
            let shown = radio.shown
            if shown.stations.isEmpty {
                Text("No stations SoulCold can play within \(radio.radius.label) of \(place.label). Try a wider radius.")
                    .font(.soulcoldBodySmall)
                    .foregroundStyle(SoulColdColor.textMuted)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 4)
            } else {
                ForEach(shown.stations) { station in row(station, among: shown.stations) }
            }
            if let note = hiddenStationsNote(shown.hidden) {
                Text(note + ".")
                    .font(.soulcoldCaption)
                    .foregroundStyle(SoulColdColor.textMuted)
                    .padding(.horizontal, 20)
                    .padding(.top, 12)
            }
        }
    }

    private func row(_ station: LiveStation, among stations: [LiveStation]) -> some View {
        LiveStationRow(station: station, miles: radio.miles, kept: radio.isKept(station.uuid), adding: adding == station.uuid,
                       play: { radio.play(station, among: stations, on: player) }) {
            LiveStationMenuItems(station: station, adding: $adding)
        }
    }
}

/// A station on the near-you page: its logo, name, where it is and how far, its tags, and its
/// codec and bitrate. Tapping it plays it; the menu at its end and a long press give `menu`.
struct LiveStationRow<Items: View>: View {
    let station: LiveStation
    let miles: Bool
    let kept: Bool
    var adding = false
    let play: () -> Void
    @ViewBuilder let menu: Items

    var body: some View {
        HStack(spacing: 12) {
            Button(action: play) {
                HStack(spacing: 14) {
                    StationLogo(address: station.favicon, name: station.name, size: 52)
                    VStack(alignment: .leading, spacing: 2) {
                        HStack(spacing: 6) {
                            Text(station.name).font(.soulcoldBodySmall).foregroundStyle(SoulColdColor.textPrimary).lineLimit(1)
                            if kept {
                                Image(systemName: "bookmark.fill")
                                    .font(.system(size: 11, weight: .semibold))
                                    .foregroundStyle(SoulColdColor.accent)
                                    .accessibilityLabel("Kept")
                            }
                        }
                        if !whereLine.isEmpty {
                            Text(whereLine).font(.soulcoldCaption).foregroundStyle(SoulColdColor.textSecondary).lineLimit(1)
                        }
                        if !detailLine.isEmpty {
                            Text(detailLine).font(.soulcoldCaption).foregroundStyle(SoulColdColor.textMuted).lineLimit(1)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: 64)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint("Plays the station")
            Menu { menu } label: {
                ZStack {
                    if adding {
                        LoadingSpinner(size: 16)
                    } else {
                        Image(systemName: "ellipsis").font(.system(size: 17, weight: .semibold))
                    }
                }
                .foregroundStyle(SoulColdColor.textMuted)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
            }
            .accessibilityLabel("More for \(station.name)")
        }
        .padding(.leading, 20)
        .padding(.trailing, 8)
        .padding(.vertical, 4)
        .contextMenu { menu }
    }

    /// Where the station is, and how far.
    private var whereLine: String {
        [station.placeLine.isEmpty ? nil : station.placeLine,
         station.distanceMeters.map { liveDistanceText($0, miles: miles) }].compactMap { $0 }.joined(separator: " • ")
    }

    /// Its first tags, and its codec and bitrate.
    private var detailLine: String {
        let tags = station.tags.prefix(3).joined(separator: ", ")
        return [tags.isEmpty ? nil : tags, station.formatLine.isEmpty ? nil : station.formatLine].compactMap { $0 }
            .joined(separator: " • ")
    }
}

/// A station's menu: Keep (or stop keeping) it on the phone, and, for the server's admin, Add to
/// your server.
struct LiveStationMenuItems: View {
    let station: LiveStation
    @Binding var adding: String?
    @Environment(Router.self) private var router
    @Environment(Session.self) private var session
    @Environment(ServerControls.self) private var controls
    @State private var radio = LiveRadioStore.shared

    var body: some View {
        if radio.isKept(station.uuid) {
            Button("Stop keeping", systemImage: "bookmark.slash") {
                radio.drop(station.uuid)
                router.undoable("No longer kept: \(station.name)") { radio.keep(station) }
            }
        } else {
            Button("Keep", systemImage: "bookmark") {
                radio.keep(station)
                router.done("Kept \(station.name). It shows on Home under Live radio.")
            }
        }
        if session.client != nil && controls.isAdmin {
            Button("Add to your server", systemImage: "plus.circle") { addToServer() }
        }
    }

    /// Adds the station to the server's own stations; only an admin may.
    private func addToServer() {
        guard adding == nil, controls.isAdmin else { return }
        adding = station.uuid
        let station = station
        Task {
            defer { adding = nil }
            await addStationToServer(station, controls: controls, router: router)
        }
    }
}

/// Adds a catalog station to the server's own stations, saying how it went; only an admin may.
@MainActor
func addStationToServer(_ station: LiveStation, controls: ServerControls, router: Router) async {
    do {
        try await controls.createStation(streamUrl: station.streamUrl, name: station.name, homepageUrl: nil)
        router.done("Added \(station.name) to the server")
    } catch {
        if stationChangeRefused(error) {
            router.show("The server refused: only an admin can add stations.")
        } else {
            router.show("Couldn't add \(station.name). \(userMessage(plainError(error)))")
        }
    }
}

/// A choice shown as a glass chip: its icon, what is chosen, and a chevron saying it opens a list.
struct ChoiceChip: View {
    let text: String
    var systemImage: String?

    var body: some View {
        HStack(spacing: 6) {
            if let systemImage { Image(systemName: systemImage).font(.system(size: 13, weight: .semibold)) }
            Text(text).font(.soulcoldBodySmall).lineLimit(1)
            Image(systemName: "chevron.down").font(.system(size: 11, weight: .bold)).foregroundStyle(SoulColdColor.textSecondary)
        }
        .foregroundStyle(SoulColdColor.textPrimary)
        .padding(.horizontal, 14)
        .frame(minHeight: 44)
        .soulcoldGlass(Capsule(), interactive: true)
        .contentShape(Capsule())
    }
}

/// Where to look for stations: the phone's location, asked for only when tapped, or a ZIP or
/// postal code, or a city, in a country.
struct PlaceChooser: View {
    var inSheet = false
    let chosen: (LivePlace) -> Void
    @Environment(Session.self) private var session
    @State private var finder = PlaceFinderHolder()
    @State private var text = ""
    @State private var country = phoneCountry()
    @State private var pickingCountry = false
    @State private var locating = false
    @State private var looking = false
    @State private var problem: String?
    @State private var denied = false

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if inSheet {
                Text("Find stations near").font(.soulcoldHeadline).foregroundStyle(SoulColdColor.textPrimary)
            } else {
                Text("Hear what's on the air around you. SoulCold finds the stations near a place.")
                    .font(.soulcoldBodySmall)
                    .foregroundStyle(SoulColdColor.textSecondary)
            }
            AccentButton("Use my location", size: .medium, loading: locating) { useLocation() }
            Text("SoulCold uses your location only to find radio stations near you, and sends just the area, never your exact spot. "
                 + lookupNote)
                .font(.soulcoldCaption)
                .foregroundStyle(SoulColdColor.textMuted)
            Text("Or type a ZIP or postal code, or a city")
                .font(.soulcoldBodySmall)
                .foregroundStyle(SoulColdColor.textSecondary)
                .padding(.top, 8)
            GlassInput("ZIP, postal code or city", text: $text, submitLabel: .search) { find() }
                .textInputAutocapitalization(.words)
                .autocorrectionDisabled()
            HStack(spacing: 12) {
                Button { pickingCountry = true } label: { ChoiceChip(text: countryName(country), systemImage: SoulColdIcon.globe.symbol) }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Country: \(countryName(country))")
                Spacer(minLength: 0)
                GlazeButton("Find", size: .medium, enabled: !text.trimmingCharacters(in: .whitespaces).isEmpty, loading: looking) { find() }
            }
            if let problem {
                Text(problem).font(.soulcoldCaption).foregroundStyle(SoulColdColor.error)
            }
            if denied {
                GlazeButton("Open Settings", size: .small) {
                    if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                }
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .modifier(ChooserBackground(inSheet: inSheet))
        .sheet(isPresented: $pickingCountry) {
            let rows = placeCountries().map { CountryRow(id: $0.code, code: $0.code, name: $0.name) }
            CountryPickerSheet(sections: [CountrySection(title: nil, rows: rows)], chosen: country) { row in
                country = row.id
                return true
            }
        }
    }

    /// How places are looked up for the server in use.
    private var resolver: PlaceResolver { PlaceFinder.resolver(extensions: session.extensions, client: session.client) }

    /// Where the page says places are looked up.
    private var lookupNote: String {
        switch resolver.lookup {
        case .server: "Places are looked up on your SoulCold server."
        case .serverUnreachable: "Places are looked up on your SoulCold server, which can't be reached right now."
        case .phone: "Places are looked up by your phone's place service."
        }
    }

    private func useLocation() {
        guard !locating else { return }
        problem = nil
        denied = false
        locating = true
        let resolver = resolver
        Task {
            defer { locating = false }
            do {
                chosen(try await finder.finder.here(resolver))
            } catch PlaceFinder.Problem.denied {
                denied = true
                problem = "Location is off for SoulCold. Turn it on in Settings, or type a place instead."
            } catch {
                problem = "Couldn't find where you are. Try again, or type a place instead."
            }
        }
    }

    private func find() {
        let words = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !words.isEmpty, !looking else { return }
        problem = nil
        looking = true
        let resolver = resolver
        Task {
            defer { looking = false }
            do {
                chosen(try await resolver.typed(words, country: country))
            } catch PlaceProblem.serverUnreachable {
                problem = "Your SoulCold server can't be reached right now, so the place can't be looked up. Try again once it's back."
            } catch {
                problem = "Couldn't find \"\(words)\" there. Check the spelling or the country."
            }
        }
    }
}

/// Keeps one place finder for the chooser while it shows.
@MainActor
private final class PlaceFinderHolder {
    let finder = PlaceFinder()
}

/// The chooser on the page sits on a glass card; in a sheet it sits on the sheet.
private struct ChooserBackground: ViewModifier {
    let inSheet: Bool

    func body(content: Content) -> some View {
        if inSheet {
            content
        } else {
            content
                .soulcoldGlass(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .padding(.horizontal, 20)
        }
    }
}

/// The first card on Home's Live radio shelf, as wide as a station card: the way to the stations
/// near the listener.
struct FindNearbyCard: View {
    private static let size: CGFloat = 150
    @State private var language = LanguageState.shared

    var body: some View {
        let _ = language.locale
        NavigationLink(value: Route.liveRadioNear) {
            VStack(alignment: .leading, spacing: 8) {
                ZStack {
                    RoundedRectangle(cornerRadius: SoulColdRadius.artS, style: .continuous).fill(SoulColdColor.accent.opacity(0.16))
                    VStack(spacing: 10) {
                        Image(systemName: "location.magnifyingglass").font(.system(size: 34, weight: .semibold))
                        Image(systemName: "dot.radiowaves.left.and.right").font(.system(size: 18, weight: .semibold))
                            .foregroundStyle(SoulColdColor.textSecondary)
                    }
                    .foregroundStyle(SoulColdColor.textPrimary)
                }
                .frame(width: Self.size, height: Self.size)
                .soulcoldGlass(RoundedRectangle(cornerRadius: SoulColdRadius.artS, style: .continuous))
                Text(SoulColdStrings.t("radio.find_near")).font(.system(size: 14, weight: .semibold)).foregroundStyle(SoulColdColor.textPrimary).lineLimit(2)
            }
            .frame(width: Self.size, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(PressScale(scale: 0.97))
        .accessibilityLabel(SoulColdStrings.t("radio.find_near"))
    }
}

/// A station kept on the phone, on Home's Live radio shelf: its logo and name. Tapping it plays
/// it; a long press offers to stop keeping it.
struct KeptStationCard: View {
    let station: LiveStation
    let play: () -> Void
    @Environment(Router.self) private var router
    private static let size: CGFloat = 150

    var body: some View {
        Button(action: play) {
            VStack(alignment: .leading, spacing: 8) {
                StationLogo(address: station.favicon, name: station.name, size: Self.size)
                Text(station.name).font(.system(size: 14, weight: .semibold)).foregroundStyle(SoulColdColor.textPrimary).lineLimit(1)
                if !station.placeLine.isEmpty {
                    Text(station.placeLine).font(.soulcoldBodySmall).foregroundStyle(SoulColdColor.textSecondary).lineLimit(1)
                }
            }
            .frame(width: Self.size, alignment: .leading)
        }
        .buttonStyle(PressScale(scale: 0.97))
        .accessibilityLabel("Play \(station.name)")
        .contextMenu {
            Button("Stop keeping", systemImage: "bookmark.slash") {
                let radio = LiveRadioStore.shared
                radio.drop(station.uuid)
                router.undoable("No longer kept: \(station.name)") { radio.keep(station) }
            }
        }
    }
}
