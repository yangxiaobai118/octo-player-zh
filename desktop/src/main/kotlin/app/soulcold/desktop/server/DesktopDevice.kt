package app.soulcold.desktop.server

import app.soulcold.desktop.settings.DesktopOs
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.settings.currentOs
import app.soulcold.i18n.SoulColdCatalog
import app.soulcold.i18n.SoulColdStrings
import app.soulcold.subsonic.DeviceIdentity
import app.soulcold.subsonic.FamilyPlatform
import okhttp3.Interceptor
import java.io.File
import java.net.InetAddress
import java.util.UUID
import java.util.concurrent.TimeUnit

// This install's id, made the first time it is asked for and kept in the
// settings from then on.
fun deviceId(settings: SettingsStore): String {
    settings.current.deviceId.takeIf(String::isNotEmpty)?.let { return it }
    val made = UUID.randomUUID().toString()
    settings.update { if (it.deviceId.isEmpty()) it.copy(deviceId = made) else it }
    return settings.current.deviceId.ifEmpty { made }
}

// This computer as its own server knows it: its id and its name.
fun desktopDevice(settings: SettingsStore, name: () -> String = ::computerName): DeviceIdentity =
    DeviceIdentity(deviceId(settings), name())

// The computer's name as a person knows it: on Windows the name they gave it,
// with the random one Windows setup invents read as "Windows PC" or "Windows
// laptop"; on a Mac the name AirDrop shows; on Linux the pretty host name, else
// "Linux PC". Asking the system can take a moment, so this is read off the
// window's thread, once.
fun computerName(
    os: DesktopOs = currentOs(),
    env: (String) -> String? = System::getenv,
    ask: (List<String>) -> String? = ::firstLineOf,
    read: (String) -> String? = ::textOf,
    strings: SoulColdCatalog = SoulColdStrings.currentNonReactive(),
): String = when (os) {
    DesktopOs.Windows -> windowsName(env("COMPUTERNAME"), strings)
    DesktopOs.Mac -> ask(listOf("scutil", "--get", "ComputerName")).plain()
        ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull().plain()?.removeSuffix(".local")
        ?: "Mac"
    DesktopOs.Linux -> read(MACHINE_INFO)?.let(::prettyHostName).plain()
        ?: ask(listOf("hostnamectl", "--pretty")).plain()
        ?: strings["connect.name_linux_pc"]
}

private val WINDOWS_DESKTOP = Regex("^DESKTOP-(?=[A-Z]*[0-9])[A-Z0-9]{7}$")
private val WINDOWS_LAPTOP = Regex("^LAPTOP-(?=[A-Z]*[0-9])[A-Z0-9]{8}$")
private const val MACHINE_INFO = "/etc/machine-info"

// A name Windows setup made up says what the computer is; one a person chose stays.
fun windowsName(raw: String?, strings: SoulColdCatalog = SoulColdStrings.currentNonReactive()): String {
    val name = raw.plain() ?: return strings["connect.name_windows_pc"]
    return when {
        WINDOWS_DESKTOP.matches(name) -> strings["connect.name_windows_pc"]
        WINDOWS_LAPTOP.matches(name) -> strings["connect.name_windows_laptop"]
        else -> name
    }
}

// PRETTY_HOSTNAME from /etc/machine-info, quoted or not.
fun prettyHostName(machineInfo: String): String? =
    machineInfo.lineSequence()
        .map(String::trim)
        .firstOrNull { it.startsWith("PRETTY_HOSTNAME=") }
        ?.removePrefix("PRETTY_HOSTNAME=")
        ?.trim()
        ?.removeSurrounding("\"")
        ?.removeSurrounding("'")

private fun String?.plain(): String? = this?.trim()?.takeIf(String::isNotEmpty)

private fun firstLineOf(command: List<String>): String? = runCatching {
    val process = ProcessBuilder(command).redirectErrorStream(true).start()
    if (!process.waitFor(ASK_WAIT_S, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        return@runCatching null
    }
    if (process.exitValue() != 0) return@runCatching null
    process.inputStream.bufferedReader().use { it.readLine() }
}.getOrNull()

private fun textOf(path: String): String? = runCatching { File(path).takeIf(File::isFile)?.readText() }.getOrNull()

private const val ASK_WAIT_S = 2L

// The system as SoulCold's server names it.
fun osName(os: DesktopOs): String = when (os) {
    DesktopOs.Windows -> "Windows"
    DesktopOs.Mac -> "macOS"
    DesktopOs.Linux -> "Linux"
}

fun familyPlatform(os: DesktopOs): FamilyPlatform = when (os) {
    DesktopOs.Windows -> FamilyPlatform.Windows
    DesktopOs.Mac -> FamilyPlatform.MacOs
    DesktopOs.Linux -> FamilyPlatform.Linux
}

// "SoulCold/1.6.0 (Windows)": what the app calls itself to every host, like the
// phone's "SoulCold/<version> (Android)". A build with no version says "dev".
fun desktopUserAgent(version: String? = System.getProperty("soulcold.version"), os: DesktopOs = currentOs()): String =
    "SoulCold/${version?.trim()?.takeIf(String::isNotEmpty) ?: "dev"} (${osName(os)})"

// Sets the app's name on every request.
fun userAgentOf(agent: String) = Interceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", agent).build()) }
