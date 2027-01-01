package app.soulcold.lists

import app.soulcold.subsonic.Playlist
import kotlin.test.Test
import kotlin.test.assertNull

// An imported playlist's copy is the listener's own playlist, never one of
// From SoulCold's groups, whatever the server says its group is.
class SoulColdImportGroupTest {
    @Test
    fun anImportedCopyIsNeverInFromSoulCold() {
        val copy = Playlist("oi1234567890123456789A", "Imported", owner = "winters", readonly = true, octoGroup = "more", octoImport = true)
        assertNull(soulcoldListGroup(copy, "winters"))
        assertNull(soulcoldListGroup(copy, "winters", guess = true))
        assertNull(soulcoldListGroups(listOf(copy), "winters").firstOrNull())
    }
}
