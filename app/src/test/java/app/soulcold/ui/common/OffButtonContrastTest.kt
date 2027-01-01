package app.soulcold.ui.common

import androidx.compose.ui.graphics.toArgb
import app.soulcold.design.offButtonLook
import app.soulcold.design.surfacesOf
import app.soulcold.theme.AccentChoice
import app.soulcold.theme.FixedAccents
import app.soulcold.theme.ThemeChoice
import app.soulcold.theme.contrastOn
import app.soulcold.theme.overArgb
import app.soulcold.theme.resolvePalette
import org.junit.Assert.assertTrue
import org.junit.Test

// A filled button that cannot be used yet reads as off in every theme and
// accent, with the glass tinted or not, on each surface it can sit on (the
// page, a card, a raised row and a sheet): its words read 3:1 or more on its
// pill, as a label, and under the 4.5:1 of words that can be used, and its
// pill stands 1.1 to 1.5 off the surface, so it shows as a button, faintly,
// where a ready button's fill stands well off it.
class OffButtonContrastTest {
    @Test
    fun anOffFilledButtonReadsOffOnEverySurface() {
        val problems = mutableListOf<String>()
        for (theme in ThemeChoice.entries) {
            for (choice in FixedAccents + AccentChoice.SoulCold) {
                for (tint in listOf(false, true)) {
                    val p = resolvePalette(theme, choice, null, tint)
                    val look = offButtonLook(surfacesOf(p))
                    val fill = look.fill.toArgb()
                    val words = look.words.toArgb()
                    val layers = listOf("page" to p.page, "card" to p.card, "raised" to p.raised, "sheet" to overArgb(p.sheet, p.page))
                    for ((name, layer) in layers) {
                        val where = "${theme.label} ${choice.label}${if (tint) " tinted" else ""} on the $name"
                        val read = contrastOn(words, overArgb(fill, layer))
                        val step = contrastOn(fill, layer)
                        if (read < 3.0 || read >= 4.5) problems += "$where: words $read:1"
                        if (step < 1.1 || step > 1.5) problems += "$where: pill $step:1 off it"
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
