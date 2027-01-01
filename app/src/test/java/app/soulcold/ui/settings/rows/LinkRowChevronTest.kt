package app.soulcold.ui.settings.rows

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.test.onAllNodesWithTag
import app.soulcold.design.ProvideSoulColdTheme
import app.soulcold.design.material.MaterialAwareTheme
import app.soulcold.design.material.MaterialKit
import app.soulcold.testing.PageLocals
import app.soulcold.testing.RobolectricComposeRule
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.resolvePalette
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// A row that opens a page or a sheet ends in a chevron in both looks, and a
// row that acts where it is, reads a value or flips a switch has none: a
// first-timer can tell "Home sections" opens a page in the Material look too.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xxhdpi")
class LinkRowChevronTest {
    @get:Rule
    val ui = RobolectricComposeRule()

    private fun chevrons() = ui.compose.onAllNodesWithTag(ROW_CHEVRON_TAG, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun rows(kit: MaterialKit?) {
        val palette = kit?.palette ?: resolvePalette(ThemeChoice.SoulCold, AccentChoice.SoulCold, null, false)
        ui.compose.setContent {
            ProvideSoulColdTheme(palette, kit) {
                MaterialAwareTheme {
                    PageLocals {
                        Column {
                            ActionRow(null, onClick = {}, title = "Opens a page")
                            ChoiceRow(null, value = "One", onClick = {}, title = "Opens a sheet", answers = listOf("One", "Two"))
                            ActionRow(null, onClick = {}, title = "Acts here", chevron = false)
                            ActionRow(null, onClick = {}, title = "Reads", trailing = "Read", chevron = false)
                            SwitchRow(null, checked = true, onChange = {}, title = "Flips")
                            InfoRow(null, value = "1.18.0", title = "Version")
                        }
                    }
                }
            }
        }
        ui.compose.waitForIdle()
    }

    @Test
    fun materialLookMarksOnlyTheRowsThatOpenSomething() {
        rows(MaterialKit(darkColorScheme(), light = false))
        assertEquals(2, chevrons())
    }

    @Test
    fun soulcoldLookKeepsItsChevronsOnTheSameRows() {
        rows(null)
        assertEquals(2, chevrons())
    }
}
