// Written by scripts/release/test_release_assets.py --write-ios-fixture: an iPhone release's
// manifest as the release scripts publish it, signed with a throwaway test key no app trusts.
enum IOSManifestFixture {
    static let tag = "ios-v1.11.0"
    static let manifest = "eyJhc3NldHMiOlt7ImFyY2giOiJhcm02NCIsImtpbmQiOiJpcGEiLCJuYW1lIjoiU291bENvbGQtMS4xMS4wLWlQaG9uZS5pcGEiLCJvcyI6ImlvcyIsInNoYTI1NiI6IjY5ZjE1MzI5NzBlYTM4ZDlmODM4OGM3NjU1Y2JkMzZkNzdkODEwMmVmYzcxYWRhYTFkNzc4NDJlZGQxZDNmYzQiLCJzaXplIjoxNX1dLCJmb3JtYXQiOjEsIm5vdGVzIjoiLSBGaXJzdCBpUGhvbmUgcmVsZWFzZS4iLCJwcm9kdWN0IjoiaW9zIiwidGFnIjoiaW9zLXYxLjExLjAiLCJ2ZXJzaW9uIjoiMS4xMS4wIn0="
    static let signature = "ZdGjFtplRZ42msbBy2AsYz3U4LDUcaOFlOvZZJtG5/qT/wwlNLypm39YuuNB+ODoqacOsszsRBKPGYl0kv0ADA=="
    static let publicKey = "B7uL13u1MWGnL639nRABmwTegi5EBx8FCBnsrI+xwEs="
    static let ipaSha256 = "69f1532970ea38d9f8388c7655cbd36d77d8102efc71adaa1d77842edd1d3fc4"
}
