// The strip over the player in the whole window against a pretend server whose phone plays: on
// Home, an album page and Settings alike, gone while that phone is controlled and after Not now,
// its actions inside it in Russian with large text, and a play started from the app's own play
// path starting a new listening session.
package app.soulcold.desktop.ui

import app.soulcold.connect.ConnectOffer
import app.soulcold.desktop.a11y.A11yScene
import app.soulcold.desktop.a11y.name
import app.soulcold.desktop.nav.Page
import app.soulcold.desktop.nav.SettingsKey
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.ConnectAckReply
import app.soulcold.subsonic.ConnectAction
import app.soulcold.subsonic.ConnectCapabilities
import app.soulcold.subsonic.ConnectCommandReply
import app.soulcold.subsonic.ConnectDevice
import app.soulcold.subsonic.ConnectDevices
import app.soulcold.subsonic.ConnectEvent
import app.soulcold.subsonic.ConnectNowPlaying
import app.soulcold.subsonic.ConnectPlace
import app.soulcold.subsonic.ConnectReport
import app.soulcold.subsonic.ConnectResumeReply
import app.soulcold.subsonic.ConnectStateReply
import app.soulcold.subsonic.ConnectTransferResult
import app.soulcold.subsonic.ConnectTransport
import app.soulcold.subsonic.Song
import kotlinx.coroutines.awaitCancellation
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.concurrent.CopyOnWriteArrayList

class ConnectStripTest {
    @get:Rule val folder = TemporaryFolder()

    @After
    fun english() = SoulColdStrings.setLocale(SoulColdLocale.En)

    private class Pretend : ConnectTransport {
        val reports = CopyOnWriteArrayList<ConnectReport>()

        private val phone = ConnectDevice(
            deviceId = "phone",
            name = "Pixel",
            platform = "android",
            playing = true,
            isActive = true,
            revision = 2,
            updatedAtServerMs = 1_000,
            positionMs = 74_000,
            current = ConnectNowPlaying(trackId = "s2", title = "Paranoid Android", artist = "Radiohead", durationMs = 387_000),
            baseDeviceId = "phone-base",
        )

        private val place = ConnectPlace(
            baseDeviceId = "phone-base",
            deviceId = "phone",
            name = "Pixel",
            platform = "android",
            live = true,
            playing = true,
            session = 3,
            playedAtServerMs = 1_000,
            positionMs = 74_000,
            positionAtServerMs = 1_000,
            current = phone.current,
            queueCount = 3,
        )

        override suspend fun events(onEvent: suspend (ConnectEvent) -> Unit) {
            val devices = listOf(ConnectDevice("desk", "Studio desktop", platform = "desktop", baseDeviceId = "desk-base"), phone)
            onEvent(ConnectEvent.Snapshot(ConnectDevices(1_000, "desk", "phone", 1, devices, selfBaseDeviceId = "desk-base", places = listOf(place))))
            awaitCancellation()
        }

        override suspend fun devices() = ConnectDevices()

        override suspend fun report(report: ConnectReport): ConnectStateReply {
            reports += report
            return ConnectStateReply(ok = true)
        }

        override suspend fun command(targetDeviceId: String, commandId: String, action: ConnectAction) = ConnectCommandReply(accepted = true, commandId = commandId)
        override suspend fun ack(commandId: String, fromDeviceId: String?, ok: Boolean, errorCode: String?, message: String?) = ConnectAckReply(ok = true)
        override suspend fun progress(commandId: String, fromDeviceId: String?) = ConnectAckReply(ok = true)
        override suspend fun transfer(toDeviceId: String, fromDeviceId: String?, play: Boolean) = ConnectTransferResult(ok = true)
        override suspend fun resume(fromBaseDeviceId: String, expectTrackId: String?, capabilities: ConnectCapabilities) = ConnectResumeReply(errorCode = "no_place")
        override suspend fun leave() = Unit
    }

    private fun scene(transport: ConnectTransport, width: Int = 1440, textScale: Float = 1f) = A11yScene(
        folder.newFolder(),
        width = width,
        textScale = textScale,
        extensions = listOf("octoConnect:1", "octoConnect:2"),
        connectTransport = { transport },
    )

    private fun A11yScene.offerStripDrawn(): Boolean {
        val words = SoulColdStrings.current["connect.playing_on", "device" to "Pixel"]
        return nodes(merged = true).any { it.name().startsWith("$words.") && it.name().contains("Paranoid Android") }
    }

    private fun A11yScene.stripShows(): Boolean = settlesTo(true)

    private fun A11yScene.stripGone(): Boolean = settlesTo(false)

    private fun A11yScene.settlesTo(drawn: Boolean): Boolean {
        repeat(15) {
            render(3)
            if (offerStripDrawn() == drawn) return true
            Thread.sleep(100)
        }
        return false
    }

    @Test
    fun theStripShowsOnEveryPageAndNeverWhileControllingOrAfterNotNow() {
        scene(Pretend()).use { s ->
            s.waitFor { s.app.connect.offer.value is ConnectOffer.Playing }
            assertTrue("on Home", s.stripShows())
            s.onUi { s.app.navigator.go(Page.Album("a1")) }
            assertTrue("on an album page", s.stripShows())
            s.onUi { s.app.openSettings(SettingsKey.Playback) }
            assertTrue("in Settings", s.stripShows())
            s.onUi { s.app.connect.control("phone") }
            assertTrue("the controlling strip takes its place", s.stripGone())
            s.onUi { s.app.connect.stopControlling() }
            assertTrue(s.stripShows())
            s.onUi { s.app.connect.offers.notNow() }
            assertTrue("Not now hides it", s.stripGone())
            assertFalse(s.app.connect.offer.value is ConnectOffer.Playing)
        }
    }

    @Test
    fun russianLargeTextKeepsTheStripsActionsInside() {
        SoulColdStrings.setLocale(SoulColdLocale.Ru)
        scene(Pretend(), width = 1000, textScale = 1.3f).use { s ->
            s.waitFor { s.app.connect.offer.value is ConnectOffer.Playing }
            assertTrue(s.stripShows())
            val strip = s.app.remoteBannerBounds!!
            val labels = listOf(SoulColdStrings.current["connect.move_here"], SoulColdStrings.current["connect.control"])
            labels.forEach { label ->
                val chip = s.nodes(merged = true).first { it.name() == label }.boundsInRoot
                assertTrue("$label sits inside the strip ($chip in $strip)", chip.left >= strip.left && chip.right <= strip.right && chip.top >= strip.top && chip.bottom <= strip.bottom)
            }
        }
    }

    @Test
    fun personPlayHookRunsFromARealUiPlay() {
        val pretend = Pretend()
        scene(pretend).use { s ->
            s.waitFor { s.app.connect.controller.isOnline }
            assertTrue(pretend.reports.none { it.listSerial != null })
            val songs = listOf(Song("s1", "Airbag", artist = "Radiohead", duration = 284), Song("s3", "Karma Police", artist = "Radiohead", duration = 261))
            s.onUi { s.app.play(songs) }
            s.waitFor { pretend.reports.any { it.playing && it.listSerial != null } }
            assertFalse("playing here takes the strip's offer away", s.app.connect.offer.value is ConnectOffer.Playing)
        }
    }
}
