package app.soulcold.design

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

// Inter Display, which playlist covers are set in: the four weights the
// design uses, read from the app's resources (soulcold-fonts/, shared from the
// phone's font resources).
val CoverFontFamily: FontFamily by lazy {
    fun font(name: String, weight: FontWeight) = Font(
        "soulcold-fonts/$name",
        CoverFontFamilyHolder::class.java.classLoader.getResourceAsStream("soulcold-fonts/$name.ttf")!!.use { it.readBytes() },
        weight,
    )
    FontFamily(
        font("inter_display_semibold", FontWeight.SemiBold),
        font("inter_display_light", FontWeight.Light),
        font("inter_display_regular", FontWeight.Normal),
        font("inter_display_medium", FontWeight.Medium),
    )
}

private object CoverFontFamilyHolder
