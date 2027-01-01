package app.soulcold.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.soulcold.design.AccentAction
import app.soulcold.design.ControlHeight
import app.soulcold.design.DesktopType
import app.soulcold.design.FrameSize
import app.soulcold.design.Glyph
import app.soulcold.design.IconAction
import app.soulcold.design.IconSize
import app.soulcold.design.LocalSoulColdSurfaces
import app.soulcold.design.SoulColdColors
import app.soulcold.design.SoulColdIcons
import app.soulcold.design.Space
import app.soulcold.design.Txt
import app.soulcold.desktop.settings.SettingsHold
import app.soulcold.desktop.settings.SettingsStore

// What SoulCold says when its settings file cannot be written or read.
internal const val SETTINGS_HELD_KEPT = "SoulCold can't save its settings right now. Your changes are kept and saved as soon as it can."
internal const val SETTINGS_HELD_UNKEPT = "SoulCold can't save its settings right now. Changes you make now may not be kept."
internal const val SETTINGS_READ_ONLY = "Settings are locked: changes you make now will not be saved."
internal const val SETTINGS_NOT_SAVED = "Settings not saved"
internal const val SETTINGS_TRY_AGAIN = "Try again"

internal fun settingsSetAsideWords(name: String) = "SoulCold couldn't read its settings file, so it started fresh. The old file is kept as $name"

// The words for a hold on the settings file, or null while it is free.
internal fun settingsHoldWords(hold: SettingsHold): String? = when (hold) {
    SettingsHold.Free -> null
    SettingsHold.Kept -> SETTINGS_HELD_KEPT
    SettingsHold.Unkept -> SETTINGS_HELD_UNKEPT
}

// One banner over the pages.
internal sealed interface SettingsBanner {
    val words: String

    // A session on the defaults that saves nothing.
    data object ReadOnly : SettingsBanner {
        override val words = SETTINGS_READ_ONLY
    }

    // The file is held; Try again writes it now.
    data class Held(val hold: SettingsHold) : SettingsBanner {
        override val words = settingsHoldWords(hold).orEmpty()
    }

    // An unreadable file was set aside and SoulCold started fresh; dismissed
    // once read.
    data class SetAside(val name: String) : SettingsBanner {
        override val words = settingsSetAsideWords(name)
    }
}

// The banners a store's state calls for, in the order they show.
internal fun settingsBanners(readOnly: Boolean, hold: SettingsHold, setAside: String?): List<SettingsBanner> = buildList {
    if (readOnly) add(SettingsBanner.ReadOnly)
    if (hold != SettingsHold.Free) add(SettingsBanner.Held(hold))
    setAside?.let { add(SettingsBanner.SetAside(it)) }
}

// The settings file's banners, across the top of every page of the main
// window while they apply: nothing at all while the file is fine. `side` is
// how far in the words start, the page's own margin.
@Composable
internal fun SettingsBanners(settings: SettingsStore, modifier: Modifier = Modifier, side: Dp = Space.Xl) {
    val hold by settings.hold.collectAsState()
    val aside by settings.setAside.collectAsState()
    val banners = settingsBanners(settings.readOnly, hold, aside)
    if (banners.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        banners.forEach { banner ->
            when (banner) {
                SettingsBanner.ReadOnly -> BannerBar(banner.words, SoulColdIcons.Lock, side)
                is SettingsBanner.Held -> BannerBar(banner.words, SoulColdIcons.Info, side, action = SETTINGS_TRY_AGAIN, onAction = settings::tryAgain)
                is SettingsBanner.SetAside -> BannerBar(banner.words, SoulColdIcons.Info, side, onClose = settings::dismissSetAside)
            }
        }
    }
}

// A banner: a bar across the page on the raised surface, a hairline under
// it, so it reads as the window speaking rather than one of the page's
// cards; a caution glyph, the words, then its action (the app's accent
// action, as a notice's Undo) or a cross to close it.
@Composable
private fun BannerBar(words: String, icon: ImageVector, side: Dp, action: String? = null, onAction: () -> Unit = {}, onClose: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().background(SoulColdColors.SurfaceRaised)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = ControlHeight.L + Space.M * 2)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(start = side, end = side, top = Space.S, bottom = Space.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            Glyph(icon, size = IconSize.Toolbar, tint = cautionInk())
            Txt(words, DesktopType.table, SoulColdColors.TextPrimary, Modifier.weight(1f), maxLines = 3)
            if (action != null) AccentAction(action, onAction)
            if (onClose != null) IconAction(SoulColdIcons.Close, "Dismiss", onClose, size = ControlHeight.S, iconSize = IconSize.Inline, tint = SoulColdColors.TextSecondary)
        }
        Box(Modifier.fillMaxWidth().height(FrameSize.Hairline).background(SoulColdColors.Edge))
    }
}

// The caution amber, taken toward the words' ink on a light theme so the
// glyph keeps 3:1 against the bar.
@Composable
private fun cautionInk(): Color = if (LocalSoulColdSurfaces.current.light) lerp(SoulColdColors.SignalOrange, SoulColdColors.TextPrimary, CAUTION_ON_LIGHT) else SoulColdColors.SignalOrange

private const val CAUTION_ON_LIGHT = 0.4f
