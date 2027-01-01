package app.soulcold.desktop.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.soulcold.desktop.AppState
import app.soulcold.design.SoulColdIcons
import app.soulcold.desktop.pages.HiddenRow
import app.soulcold.desktop.pages.InfoRow
import app.soulcold.desktop.pages.SettingsCard
import app.soulcold.desktop.pages.SwitchRow
import app.soulcold.desktop.settings.DesktopOs

// Windows only: starting SoulCold when the listener signs in, and whether it
// then waits in the tray. A build shows the row but says it is for the
// installed app, since Windows could not start a build at sign-in.
@Composable
fun TaskbarAndStartupRows(app: AppState) {
    if (app.os != DesktopOs.Windows) return
    val system = LocalSystem.current ?: return
    val settings by app.settings.state.collectAsState()
    StartupRows(settings.system, system.shell.startAtLoginWorks, system.shell.startupTurnedOff, system.trayAvailable) { change ->
        app.settings.update { it.copy(system = change(it.system)) }
    }
}

@Composable
internal fun StartupRows(prefs: SystemPrefs, works: Boolean, turnedOff: Boolean, tray: Boolean, change: ((SystemPrefs) -> SystemPrefs) -> Unit) {
    SettingsCard("Startup", SoulColdIcons.Power) {
        if (!works) {
            InfoRow("Start with Windows", "Works in the installed SoulCold.", "Installed app only")
            return@SettingsCard
        }
        SwitchRow("Start with Windows", startCaption(turnedOff), prefs.startWithWindows) { on -> change { it.copy(startWithWindows = on) } }
        if (prefs.startWithWindows && tray) {
            SwitchRow("Start in the tray", "Waits there instead of opening its window.", prefs.startInTray) { on ->
                change { it.copy(startInTray = on) }
            }
        } else if (tray) {
            HiddenRow("start-in-the-tray", by = "start-with-windows")
        }
    }
}
