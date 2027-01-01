package app.soulcold.ui.signin

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.soulcold.connection.SignInWords
import app.soulcold.connection.plainAsk
import app.soulcold.data.SignInError
import app.soulcold.design.SoulColdColors
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.subsonic.AuthMode
import app.soulcold.subsonic.FamilyInviteLink
import app.soulcold.subsonic.Scheme
import app.soulcold.subsonic.SchemeSource
import app.soulcold.subsonic.SubsonicException
import app.soulcold.subsonic.addressSearch
import app.soulcold.subsonic.gateway.Gateway
import app.soulcold.testing.DrawnIcons
import app.soulcold.testing.PageLocals
import app.soulcold.testing.RobolectricComposeRule
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.resolvePalette
import app.soulcold.ui.common.LocalIconVectors
import app.soulcold.ui.common.PopupQuestion
import app.soulcold.ui.family.HandOverSignIn
import app.soulcold.ui.nav.ServerForm
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

// The sign-in page itself, drawn whole with its own icons on a phone's
// screen, for someone to look at: each state in the themes and the sizes
// that show it best. Runs only when asked for.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE)
class SignInShotsTest {
    @get:Rule
    val ui = RobolectricComposeRule()

    private val harness = JoinHarness()
    private lateinit var vm: SignInViewModel

    @Before
    fun start() {
        assumeTrue(System.getenv("SOULCOLD_SHOTS") == "1")
        System.setProperty("robolectric.pixelCopyRenderMode", "hardware")
        harness.start()
    }

    @After
    fun stop() {
        if (System.getenv("SOULCOLD_SHOTS") == "1") harness.stop()
    }

    private fun open(theme: ThemeChoice = ThemeChoice.SoulCold, text: Float = 1f, form: ServerForm? = null) {
        vm = harness.form()
        ui.compose.setContent {
            val density = LocalDensity.current.density
            PageLocals {
                CompositionLocalProvider(LocalIconVectors provides { DrawnIcons.of(it) }, LocalDensity provides Density(density, text)) {
                    ProvideSoulColdTheme(resolvePalette(theme, AccentChoice.SoulCold, null, false)) {
                        SignInScreen(onBack = {}, onDone = {}, form = form, vm = vm)
                    }
                }
            }
        }
        ui.compose.waitForIdle()
    }

    private fun save(name: String) {
        ui.compose.waitForIdle()
        Thread.sleep(400)
        ui.compose.waitForIdle()
        val file = File("build/shots/signin/$name.png").apply { parentFile.mkdirs() }
        file.outputStream().use { ui.compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun fill() = ui.compose.runOnIdle {
        vm.typeAddress("music.example.com")
        vm.username = "mina"
        vm.password = "bright-river-stone"
    }

    private fun plain(theme: ThemeChoice) {
        open(theme)
        save("plain-${theme.name.lowercase()}")
    }

    private fun filled(theme: ThemeChoice) {
        open(theme)
        fill()
        ui.compose.onNodeWithContentDescription(SignInWords.PASSWORD).requestFocus()
        save("filled-${theme.name.lowercase()}")
    }

    @Test fun plainSoulCold() = plain(ThemeChoice.SoulCold)

    @Test fun plainDaylight() = plain(ThemeChoice.Daylight)

    @Test fun filledSoulCold() = filled(ThemeChoice.SoulCold)

    @Test fun filledMoss() = filled(ThemeChoice.Moss)

    @Test fun filledDusk() = filled(ThemeChoice.Dusk)

    @Test fun filledDaylight() = filled(ThemeChoice.Daylight)

    @Test fun filledPaper() = filled(ThemeChoice.Paper)

    private fun checking(theme: ThemeChoice) {
        open(theme)
        fill()
        ui.compose.runOnIdle { vm.typeAddress(harness.link) }
        harness.signIns.hold("mina")
        ui.compose.mainClock.autoAdvance = false
        vm.submit()
        harness.signIns.awaitCall("mina")
        ui.compose.mainClock.advanceTimeBy(820)
        val file = File("build/shots/signin/checking-${theme.name.lowercase()}.png").apply { parentFile.mkdirs() }
        file.outputStream().use { ui.compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        ui.compose.mainClock.autoAdvance = true
        harness.signIns.release("mina", SignInError.Failed(SubsonicException.WrongCredentials("no")) to null)
        harness.settle(vm)
        save("failed-${theme.name.lowercase()}")
    }

    @Test fun checkingThenFailedSoulCold() = checking(ThemeChoice.SoulCold)

    @Test fun checkingThenFailedPaper() = checking(ThemeChoice.Paper)

    @Test
    fun calloutSoulCold() {
        open()
        fill()
        harness.signIns.hold("mina")
        vm.submit()
        harness.signIns.awaitCall("mina")
        harness.signIns.release("mina", SignInError.Failed(SubsonicException.NotSubsonic("HTTP 401 from ping", 401, Gateway.Authentik, false)) to null)
        harness.settle(vm)
        save("callout-soulcold")
    }

    private fun invite(theme: ThemeChoice) {
        open(theme)
        ui.compose.runOnIdle {
            vm.startJoin(FamilyInviteLink("https://music.example.com", "t1"))
            vm.inviteName = "Mina"
            vm.invitePassword = "bright-river"
        }
        save("invite-${theme.name.lowercase()}")
    }

    @Test fun inviteSoulCold() = invite(ThemeChoice.SoulCold)

    @Test fun inviteDaylight() = invite(ThemeChoice.Daylight)

    @Test
    fun handOverSoulCold() {
        open()
        val (link, _) = harness.handOver(HandOverSignIn(username = "mina", secret = "pw", server = harness.link))
        val answers = PathAnswers(mapOf(REDEEM to { subsonic(REDEEMED) }, POLL to { subsonic(DENIED) }), holding = POLL)
        harness.server.dispatcher = answers
        vm.startJoin(link)
        ui.compose.waitUntil(5_000) { vm.waiting }
        save("handover-soulcold")
        answers.release()
        harness.settle(vm)
    }

    @Test
    fun addSoulCold() {
        open(form = ServerForm.Add)
        save("add-soulcold")
    }

    @Test
    fun advancedSoulCold() {
        open()
        fill()
        ui.compose.runOnIdle { vm.advancedOpen = true }
        ui.compose.onNode(hasText(SignInWords.ADD_HEADER) and hasClickAction()).performScrollTo()
        save("advanced-soulcold")
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallSoulCold() {
        open()
        fill()
        save("small-soulcold")
    }

    private fun atHome(theme: ThemeChoice) {
        open(theme)
        ui.compose.runOnIdle { vm.typeAddress("192.168.1.50:5274") }
        save("http-${theme.name.lowercase()}")
    }

    @Test fun atHomeSoulCold() = atHome(ThemeChoice.SoulCold)

    @Test fun atHomeDaylight() = atHome(ThemeChoice.Daylight)

    // The question before plain http, in the card the phone's pop-up gives it;
    // the pop-up's own window cannot be built in a unit test.
    private fun withoutHttps(name: String, theme: ThemeChoice = ThemeChoice.SoulCold, text: Float = 1f) {
        val typed = "music.example.com"
        val ask = plainAsk("http://$typed:5274/".toHttpUrl(), addressSearch(typed, Scheme.Https, SchemeSource.Automatic)!!, AuthMode.Token)
        ui.compose.setContent {
            val density = LocalDensity.current.density
            PageLocals {
                CompositionLocalProvider(LocalDensity provides Density(density, text)) {
                    ProvideSoulColdTheme(resolvePalette(theme, AccentChoice.SoulCold, null, false)) {
                        Box(Modifier.background(SoulColdColors.Background).padding(12.dp)) {
                            PopupQuestion(SignInWords.PLAIN_TITLE, ask.detail, SignInWords.PLAIN_CONFIRM, onConfirm = {}, onCancel = {}, width = 380.dp)
                        }
                    }
                }
            }
        }
        save("plain-question-$name")
    }

    @Test fun withoutHttpsSoulCold() = withoutHttps("octo")

    @Test fun withoutHttpsDaylight() = withoutHttps("daylight", ThemeChoice.Daylight)

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun withoutHttpsSmallLargeText() = withoutHttps("small-text130", text = 1.3f)

    @Test
    fun nowhereSoulCold() {
        harness.server.close()
        open()
        ui.compose.runOnIdle {
            vm.typeAddress("192.168.1.50")
            vm.username = "mina"
            vm.password = "bright-river-stone"
        }
        harness.signIns.hold("mina")
        vm.submit()
        harness.signIns.awaitCall("mina")
        harness.signIns.release("mina", SignInError.Failed(SubsonicException.Unreachable(java.io.IOException("refused"))) to null)
        harness.settle(vm)
        save("nowhere-soulcold")
    }

    @Test
    fun largeTextSoulCold() {
        open(text = 1.3f)
        fill()
        save("text130-soulcold")
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscapeSoulCold() {
        open()
        fill()
        save("landscape-soulcold")
    }

    @Test
    @Config(qualifiers = "w820dp-h1180dp-xhdpi")
    fun tabletDaylight() {
        open(ThemeChoice.Daylight)
        fill()
        save("tablet-daylight")
    }
}

private const val PHONE = "w411dp-h914dp-420dpi"
