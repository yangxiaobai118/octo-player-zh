import SwiftUI

/// SoulCold's mark, the snowflake from the picture every SoulCold icon comes from
/// (`tools/appicon/snowflake.png`). It is bundled as the `SoulColdMark` image set, which the
/// icon script writes beside the launch art.
enum SnowflakeArt {
    /// The image set's name in the app's catalog.
    static let assetName = "SoulColdMark"
}

/// The mark as a view. In colour by default; `tint` draws the whole silhouette in one colour,
/// the way SoulCold marks a song or album that came through SoulCold rather than from the library.
struct SnowflakeMark: View {
    var tint: Color?

    var body: some View {
        Image(SnowflakeArt.assetName)
            .renderingMode(tint == nil ? .original : .template)
            .resizable()
            .scaledToFit()
            .foregroundStyle(tint ?? Color.primary)
            .accessibilityHidden(true)
    }
}
