import Foundation
import Testing
@testable import SoulColdKit

@Suite struct SoulColdServerTest {
    @Test func soulcoldAwayFromHomeIsKnownByItsExtensions() {
        #expect(isSoulColdServer(probed: false, serverType: "navidrome", extensions: ["octoAcquisitions:1"]))
        #expect(isSoulColdServer(probed: false, serverType: "navidrome", extensions: ["octoLyrics:1"]))
    }

    @Test func soulcoldAtHomeIsKnownByItsStatusPage() {
        #expect(isSoulColdServer(probed: true, serverType: "navidrome", extensions: [String]()))
    }

    @Test func aServerCallingItselfSoulColdIsSoulCold() {
        #expect(isSoulColdServer(probed: false, serverType: "SoulCold", extensions: [String]()))
    }

    @Test func plainNavidromeIsNotSoulCold() {
        let navidrome = ["songLyrics:1", "transcodeOffset:1", "formPost:1", "apiKeyAuthentication:1"]
        #expect(!isSoulColdServer(probed: false, serverType: "navidrome", extensions: navidrome))
        #expect(!isSoulColdServer(probed: false, serverType: nil, extensions: [String]()))
    }

    @Test func aKeptServerRunsSoulColdByTheSameRule() throws {
        let address = try #require(URL(string: "https://music.example.com"))
        #expect(StoredServer(address: address, username: "me", serverType: "navidrome", extensions: ["octoLists:1"]).runsSoulCold)
        #expect(StoredServer(address: address, username: "me", isSoulCold: true).runsSoulCold)
        #expect(!StoredServer(address: address, username: "me", serverType: "navidrome", extensions: ["songLyrics:1"]).runsSoulCold)
    }
}
