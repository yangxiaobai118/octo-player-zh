import AppIntents
import _AppIntents_SwiftUI
import SoulColdIntents
import SoulColdKit
import SwiftUI

/// Siri's "Play my Liked songs in SoulCold", offered at the top of Liked songs once they were started
/// there by hand three times. It shows from the next visit, so nothing moves under a finger, and
/// once closed it never comes back.
struct LikedSongsSiriTipRow: View {
    @State private var offered = LikedSongsSiriTip(defaults: .standard).shows

    var body: some View {
        if offered {
            SiriTipView(intent: PlayLikedIntent(), isVisible: Binding(get: { offered }, set: { shown in
                guard !shown else { return }
                LikedSongsSiriTip(defaults: .standard).dismiss()
                offered = false
            }))
            .siriTipViewStyle(.automatic)
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
        }
    }

    /// Counts one start of Liked songs by hand.
    static func notePlayed() {
        LikedSongsSiriTip(defaults: .standard).noteManualPlay()
    }
}
