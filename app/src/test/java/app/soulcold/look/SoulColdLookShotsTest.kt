package app.soulcold.look

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import app.soulcold.theme.ThemeChoice
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.experimental.LazyApplication

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LazyApplication(LazyApplication.LazyLoad.ON)
@Config(sdk = [35], qualifiers = LOOK_PHONE, shadows = [SongUnderWay::class], instrumentedPackages = ["app.soulcold.playback"])
class SoulColdLookShotsTest {
    init {
        preparePhone()
    }

    @get:Rule
    val rule = createEmptyComposeRule()

    private val stage = LookStage(rule)

    @Before
    fun asked() = assumeTrue(shotsAsked())

    @After
    fun close() = stage.close()

    @Test
    fun everyTheme() {
        stage.open { it.themes.pick(ThemeChoice.SoulCold) }
        for (theme in ThemeChoice.entries) {
            stage.change { it.themes.pick(theme) }
            val folder = "look/soulcold-${theme.name.lowercase()}"
            stage.walk(folder)
            if (theme == ThemeChoice.SoulCold || theme == ThemeChoice.Daylight) {
                stage.shootExtras(folder)
            }
        }
        stage.steadyHome(false)
        for (theme in listOf(ThemeChoice.SoulCold, ThemeChoice.Daylight)) {
            stage.change { it.themes.pick(theme) }
            stage.shoot("look/full", "home-${theme.name.lowercase()}")
        }
    }
}
