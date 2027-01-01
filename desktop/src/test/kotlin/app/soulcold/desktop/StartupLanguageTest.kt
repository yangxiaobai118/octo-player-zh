// The language the app asks the server to answer in is set from the listener's choice as Startup
// begins, before the HTTP clients and the saved sign-in are made, so the first calls a run makes
// (the sign-in check, the family and import reads) already carry it.
package app.soulcold.desktop

import app.soulcold.desktop.audio.FakeEngine
import app.soulcold.desktop.secrets.SessionOnlySecrets
import app.soulcold.desktop.settings.AppPlaces
import app.soulcold.desktop.settings.SettingsStore
import app.soulcold.desktop.settings.currentOs
import app.soulcold.subsonic.RequestLanguage
import app.soulcold.subsonic.ServerWords
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StartupLanguageTest {
    @get:Rule val folder = TemporaryFolder()

    @After
    fun back() {
        RequestLanguage.code = ServerWords.ENGLISH
    }

    @Test
    fun theRequestLanguageIsSetBeforeAnyClientIsMade() {
        val places = AppPlaces(File(folder.root, "config"), File(folder.root, "cache"))
        val settings = SettingsStore(File(places.config, SettingsStore.FILE_NAME))
        settings.update { it.copy(appearance = it.appearance.copy(language = "en")) }
        RequestLanguage.code = "ru"
        Startup(settings, places, currentOs(), openSecrets = { SessionOnlySecrets() }) { FakeEngine() }
        assertEquals(ServerWords.ENGLISH, RequestLanguage.code)
    }
}
