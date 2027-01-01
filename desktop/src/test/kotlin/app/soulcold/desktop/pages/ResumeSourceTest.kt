// The strip names the device a saved queue came from the way the Devices list does, so the same
// browser is not "SoulColdWeb" on the strip and "Chrome on Windows" in Devices, and an SoulCold app's own
// name, which names no device, is never shown.
package app.soulcold.desktop.pages

import app.soulcold.server.resumeSourceName
import app.soulcold.subsonic.ConnectDevice
import app.soulcold.subsonic.ConnectNowPlaying
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumeSourceTest {
    private val browser = ConnectDevice("web", "Chrome on Windows", platform = "web", current = ConnectNowPlaying(trackId = "s7", title = "Song"))

    @Test
    fun aDeviceWithTheSongOnIsNamedAsConnectNamesIt() {
        assertEquals("Chrome on Windows", resumeSourceName("s7", "SoulColdWeb", listOf(browser)))
    }

    @Test
    fun otherwiseTheServersRecordStandsUnlessItIsOnlyAnSoulColdAppsName() {
        assertEquals("Pixel", resumeSourceName("s8", "Pixel", listOf(browser)))
        assertNull(resumeSourceName("s8", "SoulColdWeb", listOf(browser)))
        assertNull(resumeSourceName(null, "SoulCold", listOf(browser)))
        assertNull(resumeSourceName("s8", null, emptyList()))
    }
}
