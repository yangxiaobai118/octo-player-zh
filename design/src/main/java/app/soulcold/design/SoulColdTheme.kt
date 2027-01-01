package app.soulcold.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun SoulColdTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = soulcoldScheme(), content = content)
}

@Composable
internal fun soulcoldScheme(): ColorScheme {
    val s = LocalSoulColdSurfaces.current
    val a = LocalSoulColdAccent.current
    return if (s.page == SoulColdDarkSurfaces.page && s.card == SoulColdDarkSurfaces.card) {
        darkColorScheme(
            primary = a.accent,
            background = s.page,
            surface = s.card,
            onBackground = s.text,
            onSurface = s.text,
            error = SoulColdColors.Error,
        )
    } else {
        themedScheme(s, a)
    }
}

// Every Material role set from the theme's surfaces and the accent's colors.
private fun themedScheme(s: SoulColdSurfaces, a: SoulColdAccentFamily): ColorScheme =
    if (s.light) {
        lightColorScheme(
            primary = a.accent,
            onPrimary = a.onAccent,
            primaryContainer = a.selected,
            onPrimaryContainer = s.text,
            inversePrimary = a.accent,
            secondary = s.complement,
            onSecondary = a.onAccent,
            secondaryContainer = a.tonal,
            onSecondaryContainer = s.text,
            tertiary = s.third,
            onTertiary = a.onAccent,
            tertiaryContainer = s.raised,
            onTertiaryContainer = s.text,
            background = s.page,
            onBackground = s.text,
            surface = s.card,
            onSurface = s.text,
            surfaceVariant = s.raised,
            onSurfaceVariant = s.secondary,
            surfaceTint = Color.Transparent,
            inverseSurface = s.text,
            inverseOnSurface = s.page,
            error = SoulColdColors.Error,
            onError = Color.White,
            outline = s.edge,
            outlineVariant = s.inkQuaternary,
            scrim = Color.Black.copy(alpha = 0.45f),
            surfaceBright = s.sheet,
            surfaceDim = s.page,
            surfaceContainerLowest = s.page,
            surfaceContainerLow = s.card,
            surfaceContainer = s.card,
            surfaceContainerHigh = s.raised,
            surfaceContainerHighest = s.sheet,
        )
    } else {
        darkColorScheme(
            primary = a.accent,
            onPrimary = a.onAccent,
            primaryContainer = a.selected,
            onPrimaryContainer = s.text,
            inversePrimary = a.accent,
            secondary = s.complement,
            onSecondary = a.onAccent,
            secondaryContainer = a.tonal,
            onSecondaryContainer = s.text,
            tertiary = s.third,
            onTertiary = a.onAccent,
            tertiaryContainer = s.raised,
            onTertiaryContainer = s.text,
            background = s.page,
            onBackground = s.text,
            surface = s.card,
            onSurface = s.text,
            surfaceVariant = s.raised,
            onSurfaceVariant = s.secondary,
            surfaceTint = Color.Transparent,
            inverseSurface = s.text,
            inverseOnSurface = s.page,
            error = SoulColdColors.Error,
            onError = Color.White,
            outline = s.edge,
            outlineVariant = s.inkQuaternary,
            scrim = Color.Black.copy(alpha = 0.45f),
            surfaceBright = s.sheet,
            surfaceDim = s.page,
            surfaceContainerLowest = s.page,
            surfaceContainerLow = s.card,
            surfaceContainer = s.card,
            surfaceContainerHigh = s.raised,
            surfaceContainerHighest = s.sheet,
        )
    }
