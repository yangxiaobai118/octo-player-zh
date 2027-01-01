package app.soulcold.desktop.pages

import app.soulcold.connection.GatewayWords
import app.soulcold.connection.SignInWords
import app.soulcold.connection.plainAsk
import app.soulcold.desktop.a11y.A11yScene
import app.soulcold.desktop.a11y.name
import app.soulcold.desktop.server.CertificateQuestion
import app.soulcold.desktop.settings.SavedServer
import app.soulcold.subsonic.AuthMode
import app.soulcold.subsonic.Scheme
import app.soulcold.subsonic.SchemeSource
import app.soulcold.subsonic.addressSearch
import okhttp3.HttpUrl.Companion.toHttpUrl
import app.soulcold.subsonic.FamilyHandOverLink
import app.soulcold.subsonic.FamilyInviteLink
import app.soulcold.subsonic.gateway.Gateway
import app.soulcold.theme.ThemeChoice
import androidx.compose.ui.semantics.SemanticsActions
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// The sign-in window itself, drawn whole for someone to look at: each state
// in the themes and the window sizes that show it best. Runs only with
// SOULCOLD_SHOTS=1, into desktop/build/shots/signin.
class SignInShotsTest {
    @get:Rule val folder = TemporaryFolder()

    @Before
    fun asked() = assumeTrue(System.getenv("SOULCOLD_SHOTS") == "1")

    private fun open(width: Int = 1_440, height: Int = 900, theme: ThemeChoice = ThemeChoice.SoulCold, text: Float = 1f, act: (A11yScene) -> Unit) =
        A11yScene(folder.newFolder(), width = width, height = height, signedOut = true, textScale = text).use { s ->
            s.onUi { s.app.settings.pickTheme(theme) }
            act(s)
        }

    private fun keep(image: Image, name: String) = image.use {
        File("build/shots/signin/$name.png").apply { parentFile.mkdirs() }.writeBytes(it.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun A11yScene.keep(name: String, ms: Long = 1_600) = keep(settle(ms), name)

    private fun A11yScene.fill() = onUi {
        val form = app.signInForm
        form.typeAddress("https://music.example.com")
        form.username = "mina"
        form.password = "bright-river-stone"
    }

    private fun A11yScene.focus(name: String) = onUi {
        nodes().first { it.name() == name }.config[SemanticsActions.RequestFocus].action?.invoke()
    }

    @Test(timeout = 300_000)
    fun plainInTheThemes() {
        for (theme in ThemeChoice.entries) open(theme = theme) { it.keep("plain-${theme.name.lowercase()}") }
    }

    @Test(timeout = 300_000)
    fun filledInTheSizes() {
        for ((width, height) in listOf(1_600 to 1_000, 1_440 to 900, 1_280 to 720, 960 to 600, 2_560 to 1_300)) {
            open(width, height) { s ->
                s.fill()
                s.focus(SignInWords.PASSWORD)
                s.keep("filled-soulcold-${width}x$height")
            }
        }
        open(theme = ThemeChoice.Daylight) { s ->
            s.fill()
            s.focus(SignInWords.PASSWORD)
            s.keep("filled-daylight")
        }
    }

    @Test(timeout = 300_000)
    fun checkingAndFailed() {
        for (theme in listOf(ThemeChoice.SoulCold, ThemeChoice.Paper)) {
            open(theme = theme) { s ->
                s.fill()
                s.settle(1_500).close()
                s.onUi { s.app.signInForm.busy = true }
                s.keep("checking-${theme.name.lowercase()}", ms = 900)
                s.onUi {
                    s.app.signInForm.busy = false
                    s.app.signInForm.result = false to SignInWords.WRONG_PASSWORD
                }
                s.keep("failed-${theme.name.lowercase()}")
            }
        }
    }

    @Test(timeout = 300_000)
    fun calledOutWithAdvancedOpen() = open { s ->
        s.onUi {
            val form = s.app.signInForm
            form.typeAddress("https://music.example.com")
            form.result = false to GatewayWords.failure(Gateway.Authentik, false)
            form.failed(form.attemptAddress, Gateway.Authentik)
        }
        s.keep("callout-soulcold", ms = 2_500)
    }

    @Test(timeout = 300_000)
    fun aFamilysLinks() {
        for (theme in listOf(ThemeChoice.SoulCold, ThemeChoice.Daylight)) {
            open(theme = theme) { s ->
                s.onUi {
                    val form = s.app.signInForm
                    form.take(FamilyInviteLink("https://music.example.com", "t1"))
                    form.inviteName = "Mina"
                    form.invitePassword = "bright-river"
                }
                s.keep("invite-${theme.name.lowercase()}")
            }
        }
        open { s ->
            s.onUi {
                val form = s.app.signInForm
                form.take(FamilyHandOverLink(base = "https://music.example.com", token = "t2", key = "k", server = "https://music.example.com"))
                form.result = false to SignInWords.WRONG_PASSWORD
            }
            s.keep("handover-soulcold")
        }
    }

    // A kept server asking for its password again, two others kept beside it.
    @Test(timeout = 300_000)
    fun signingInAgain() {
        for ((width, height) in listOf(1_440 to 900, 960 to 600)) {
            open(width, height) { s ->
                val kept = listOf("music.example.com", "attic.example.net", "cabin.example.org").mapIndexed { i, host -> SavedServer("https://$host/", "mina", id = "s$i", signedOut = true) }
                s.onUi {
                    s.app.settings.update { it.copy(servers = kept) }
                    s.app.fillSignIn(kept.first())
                }
                s.keep("again-soulcold-${width}x$height")
            }
        }
    }

    @Test(timeout = 300_000)
    fun largerTextAndAnApiKey() {
        open(text = 1.3f) { s ->
            s.fill()
            s.keep("text130-soulcold")
        }
        open(height = 1_000, theme = ThemeChoice.Moss) { s ->
            s.fill()
            s.onUi { s.app.signInForm.pickMethod(AuthMode.ApiKey) }
            s.keep("apikey-moss", ms = 2_500)
        }
    }

    // The certificate question over the page, which steps back behind it.
    @Test(timeout = 300_000)
    fun aQuestionOverThePage() = open { s ->
        s.fill()
        s.onUi { s.app.signInForm.question = CertificateQuestion("music.example.com", "AB".repeat(32)) }
        s.keep("trust-soulcold")
    }

    // A server at home typed as its bare address, and the same with the
    // pointer over the scheme.
    @Test(timeout = 300_000)
    fun aHomeAddress() {
        for (theme in ThemeChoice.entries) {
            open(1_280, 720, theme) { s ->
                s.onUi { s.app.signInForm.typeAddress("192.168.1.50:5274") }
                s.keep("http-${theme.name.lowercase()}")
            }
        }
        open(1_280, 720, text = 1.3f) { s ->
            s.onUi { s.app.signInForm.typeAddress("192.168.1.50:5274") }
            s.keep("http-text130")
        }
    }

    // Plain http asked about first, and what a search that found nothing
    // says, over the page and in the smallest window.
    @Test(timeout = 300_000)
    fun aServerWithoutHttps() {
        val far = "http://music.example.com:5274/".toHttpUrl()
        for ((name, theme, text) in listOf(Triple("octo", ThemeChoice.SoulCold, 1f), Triple("daylight", ThemeChoice.Daylight, 1f), Triple("text130", ThemeChoice.SoulCold, 1.3f))) {
            open(1_280, 720, theme, text) { s ->
                s.onUi { s.app.signInForm.typeAddress("music.example.com") }
                val search = addressSearch("music.example.com", Scheme.Https, SchemeSource.Automatic)!!
                s.onUi { s.app.signInForm.result = false to SignInWords.missed(search)!! }
                s.keep("nowhere-$name")
                s.onUi { s.app.signInForm.plainAsk = plainAsk(far, search, AuthMode.Token) }
                s.keep("plain-question-$name")
            }
        }
    }
}
