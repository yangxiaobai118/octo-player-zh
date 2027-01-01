package app.soulcold.ui.common

import app.soulcold.theme.AccentChoice
import app.soulcold.theme.FixedAccents
import app.soulcold.theme.ResolvedPalette
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.contrastOn
import app.soulcold.theme.resolvePalette
import org.junit.Assert.assertTrue
import org.junit.Test

// The chosen state of every choice control reads against what is behind
// it, in every theme and every accent the app offers.
class ChoiceContrastTest {
    private fun eachThemeAndAccent(check: (name: String, p: ResolvedPalette) -> Unit) {
        assertTrue(FixedAccents.isNotEmpty())
        for (theme in ThemeChoice.entries) {
            for (choice in FixedAccents + AccentChoice.SoulCold) {
                check("${theme.label} ${choice.label}", resolvePalette(theme, choice, null, false))
            }
        }
    }

    @Test
    fun theChosenSegmentStandsOutFromTheTray() = eachThemeAndAccent { name, p ->
        val ratio = contrastOn(p.accents.accent, p.card)
        assertTrue("$name pill on the tray is $ratio", ratio >= 3.0)
    }

    @Test
    fun theChosenSegmentsWordsReadOnTheAccent() = eachThemeAndAccent { name, p ->
        val ratio = contrastOn(p.accents.onAccent, p.accents.accent)
        assertTrue("$name words on the pill are $ratio", ratio >= 4.5)
    }

    @Test
    fun theChosenMenuRowsWordsReadOnItsTint() = eachThemeAndAccent { name, p ->
        val ratio = contrastOn(p.text, p.accents.selected)
        assertTrue("$name words on the row are $ratio", ratio >= 4.5)
        val small = contrastOn(p.accents.selectedWords, p.accents.selected)
        assertTrue("$name small words on the row are $small", small >= 7.0)
    }

    @Test
    fun theWordsOnAFilledButtonReadOnItsFill() = eachThemeAndAccent { name, p ->
        val ratio = contrastOn(p.accents.onFill, p.accents.fill)
        assertTrue("$name words on the button are $ratio", ratio >= 4.5)
    }
}
