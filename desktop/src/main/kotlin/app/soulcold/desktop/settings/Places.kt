package app.soulcold.desktop.settings

import java.io.File

// The operating systems the app knows its way around.
enum class DesktopOs { Windows, Mac, Linux }

fun currentOs(name: String = System.getProperty("os.name").orEmpty()): DesktopOs = when {
    name.startsWith("Windows", ignoreCase = true) -> DesktopOs.Windows
    name.startsWith("Mac", ignoreCase = true) || name.contains("Darwin", ignoreCase = true) -> DesktopOs.Mac
    else -> DesktopOs.Linux
}

// A folder of its own for a run of SoulCold beside the one in use, for measuring
// or trying a build: SOULCOLD_PROFILE_DIR=<folder> keeps the settings in
// <folder>/config and the cache in <folder>/cache. The one-SoulCold lock lives
// with the settings, so such a run never hands over to a running SoulCold, and
// it leaves the system's soulcold:// links, Start with Windows and the jump
// list alone (see installedProgram).
const val PROFILE_VARIABLE = "SOULCOLD_PROFILE_DIR"

// Whether this run keeps to a folder of its own.
fun separateProfile(env: (String) -> String? = System::getenv): Boolean = !env(PROFILE_VARIABLE).isNullOrBlank()

// Where the app keeps its settings and its cache on each system:
// %APPDATA%\SoulCold and %LOCALAPPDATA%\SoulCold\Cache on Windows,
// ~/Library/Application Support/SoulCold and ~/Library/Caches/SoulCold on macOS,
// and the XDG folders (~/.config/soulcold, ~/.cache/soulcold) on Linux.
class AppPlaces(val config: File, val cache: File) {
    companion object {
        fun forSystem(
            os: DesktopOs = currentOs(),
            env: (String) -> String? = System::getenv,
            home: String = System.getProperty("user.home").orEmpty(),
        ): AppPlaces = env(PROFILE_VARIABLE)?.takeIf(String::isNotBlank)?.let { File(it) }?.let { AppPlaces(File(it, "config"), File(it, "cache")) } ?: when (os) {
            DesktopOs.Windows -> {
                val roaming = env("APPDATA")?.takeIf(String::isNotBlank) ?: "$home\\AppData\\Roaming"
                val local = env("LOCALAPPDATA")?.takeIf(String::isNotBlank) ?: "$home\\AppData\\Local"
                AppPlaces(File(roaming, "SoulCold"), File(File(local, "SoulCold"), "Cache"))
            }
            DesktopOs.Mac -> AppPlaces(
                File(home, "Library/Application Support/SoulCold"),
                File(home, "Library/Caches/SoulCold"),
            )
            DesktopOs.Linux -> {
                val config = env("XDG_CONFIG_HOME")?.takeIf(String::isNotBlank) ?: "$home/.config"
                val cache = env("XDG_CACHE_HOME")?.takeIf(String::isNotBlank) ?: "$home/.cache"
                AppPlaces(File(config, "soulcold"), File(cache, "soulcold"))
            }
        }
    }
}
