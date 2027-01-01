package app.soulcold.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.test.core.app.ApplicationProvider
import app.soulcold.backup.Backup
import app.soulcold.backup.BackupRead
import app.soulcold.backup.PlayerBackup
import app.soulcold.backup.decodeBackup
import app.soulcold.backup.encodeBackup
import app.soulcold.player.PlayerPrefs
import app.soulcold.system.LauncherShortcut
import app.soulcold.system.shortcutLabel
import app.soulcold.ui.settings.SettingsIndex
import app.soulcold.ui.settings.SettingsPage
import app.soulcold.ui.settings.searchSettings
import app.soulcold.widget.QuickPick
import app.soulcold.widget.WidgetPlayback
import app.soulcold.widget.WidgetSize
import app.soulcold.widget.nowPlayingFace
import app.soulcold.widget.quickPlayTileLabel
import java.io.File
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LanguageStoreTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun clearPrefs() {
        context.getSharedPreferences(LanguageStore.FILE, Context.MODE_PRIVATE).edit().clear().commit()
        SoulColdStrings.setLocale(SoulColdLocale.En)
    }

    @After
    fun restoreEnglish() {
        SoulColdStrings.setLocale(SoulColdLocale.En)
    }

    @Test
    fun persistsChoiceAndDegradesUnknownCodesToSystem() {
        val first = LanguageStore(context)
        assertEquals(AppLanguage.System, first.language.value)

        first.pick(AppLanguage.Ru)
        assertEquals(AppLanguage.Ru, first.language.value)
        assertEquals("Russian is not offered yet, so the app shows English", SoulColdLocale.En, SoulColdStrings.currentLocale)

        val second = LanguageStore(context)
        assertEquals(AppLanguage.Ru, second.language.value)

        context.getSharedPreferences(LanguageStore.FILE, Context.MODE_PRIVATE)
            .edit().putString(LanguageStore.LANGUAGE, "corrupted_xx").commit()
        val third = LanguageStore(context)
        assertEquals(AppLanguage.System, third.language.value)
    }

    @Test
    fun russianSettingsSearchFindsBothRussianAndEnglishQueries() {
        SoulColdStrings.setLocale(SoulColdLocale.Ru)
        assertEquals("Оформление", SettingsPage.Appearance.title)
        assertEquals("Язык интерфейса", SettingsIndex.Language.title)
        assertEquals(SettingsIndex.Language, searchSettings("язык").first())
        assertTrue(SettingsIndex.Language in searchSettings("русский"))
        assertTrue(SettingsIndex.Language in searchSettings("language"))
        assertTrue(SettingsIndex.Language in searchSettings("russian"))
        assertTrue(SettingsIndex.Equalizer in searchSettings("eq"))
        assertTrue(SettingsIndex.Equalizer in searchSettings("звук"))
        assertTrue(SettingsIndex.Theme in searchSettings("оформление"))
        assertTrue(SettingsIndex.StreamWifi in searchSettings("flac"))
        assertTrue(SettingsIndex.DownloadFormat in searchSettings("opus"))
        assertTrue(SettingsIndex.BetweenSongs in searchSettings("crossfade"))
        assertTrue(SettingsIndex.LyricsOnline in searchSettings("lrclib"))
        assertTrue(SettingsIndex.Theme in searchSettings("material"))
        assertFalse(SettingsIndex.Language in SettingsIndex.searchable(soulcoldServer = false, material = true))
        assertFalse(SettingsIndex.Language in SettingsIndex.searchable(soulcoldServer = true))
    }

    @Test
    fun pickingRussianWhileItIsNotOfferedKeepsWidgetsAndShortcutsEnglish() {
        val english = nowPlayingFace(null, WidgetSize.Medium).title
        val labels = LauncherShortcut.entries.map { shortcutLabel(it) }
        LanguageStore(context).pick(AppLanguage.Ru)
        assertEquals(english, nowPlayingFace(null, WidgetSize.Medium).title)
        assertEquals(labels, LauncherShortcut.entries.map { shortcutLabel(it) })
    }

    @Test
    fun widgetsAndShortcutsReadTheRussianCatalog() {
        SoulColdStrings.setLocale(SoulColdLocale.Ru)

        val emptyFace = nowPlayingFace(null, WidgetSize.Medium)
        assertEquals("Ничего не играет", emptyFace.title)
        val unknownFace = nowPlayingFace(WidgetPlayback(null, null, isPlaying = false), WidgetSize.Small)
        assertEquals("Неизвестный трек", unknownFace.title)

        val shortcutLabels = LauncherShortcut.entries.map { shortcutLabel(it) }
        assertEquals(listOf("Перемешать все", "Любимые", "Недавние", "Продолжить"), shortcutLabels)

        val tileLabels = QuickPick.entries.map { quickPlayTileLabel(it) }
        assertEquals(listOf("Любимые", "Недавние", "Микс альбомов", "Продолжить"), tileLabels)
    }

    @Test
    @Config(sdk = [33])
    fun reconcilesAndroid13PlatformLocaleAndConfigurationChanges() {
        val store = LanguageStore(context)
        val manager = context.getSystemService(LocaleManager::class.java)!!

        // OS Settings changes app language to Russian -> LanguageStore reconciles on resume/sync.
        manager.applicationLocales = LocaleList.forLanguageTags("ru-RU")
        store.syncFromPlatformLocale()
        assertEquals(AppLanguage.Ru, store.language.value)
        assertEquals(SoulColdLocale.En, SoulColdStrings.currentLocale)

        // OS Settings resets app language back to System default -> reconciles back to System.
        manager.applicationLocales = LocaleList.getEmptyLocaleList()
        store.syncFromPlatformLocale()
        assertEquals(AppLanguage.System, store.language.value)

        // Configuration change while System is active re-resolves locale live.
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList(Locale.forLanguageTag("ru-RU")))
        store.onConfigurationChanged(config)
        assertEquals(AppLanguage.System, store.language.value)
        assertEquals(SoulColdLocale.En, SoulColdStrings.currentLocale)
    }

    @Test
    @Config(sdk = [33])
    fun aRussianAppLanguageFromAnEarlierBuildGoesBackToThePhonesOwn() {
        val manager = context.getSystemService(LocaleManager::class.java)!!
        manager.applicationLocales = LocaleList.forLanguageTags("ru")
        context.getSharedPreferences(LanguageStore.FILE, Context.MODE_PRIVATE).edit().putString(LanguageStore.LANGUAGE, "ru").commit()

        LanguageStore(context)

        assertTrue(manager.applicationLocales.isEmpty)
        assertEquals(SoulColdLocale.En, SoulColdStrings.currentLocale)
    }

    @Test
    fun englishAndChineseAreBuiltAndOfferedToAndroid() {
        assertEquals(setOf(SoulColdLocale.En, SoulColdLocale.Zh), OFFERED_LOCALES)
        val config = File("src/main/res/xml/locales_config.xml").readText()
        assertEquals(listOf("en", "zh"), Regex("""android:name="([^"]+)"""").findAll(config).map { it.groupValues[1] }.toList())
        val build = File("build.gradle.kts").readText()
        assertTrue("the build keeps English and Chinese resources", build.contains("""localeFilters += setOf("en", "zh")"""))
    }

    @Test
    fun chineseSettingsSearchAndWidgetsUseTheChineseCatalog() {
        SoulColdStrings.setLocale(SoulColdLocale.Zh)
        assertEquals("外观", SettingsPage.Appearance.title)
        assertEquals("语言", SettingsIndex.Language.title)
        assertTrue(SettingsIndex.Language in searchSettings("语言"))
        assertTrue(SettingsIndex.Language in searchSettings("language"))
        assertTrue(SettingsIndex.Equalizer in searchSettings("声音"))

        val shortcutLabels = LauncherShortcut.entries.map { shortcutLabel(it) }
        assertEquals(listOf("全部随机播放", "红心", "最近添加", "继续播放"), shortcutLabels)
        val tileLabels = QuickPick.entries.map { quickPlayTileLabel(it) }
        assertEquals(listOf("红心", "最近添加", "专辑混播", "继续播放"), tileLabels)
    }

    @Test
    @Config(sdk = [33])
    fun chinesePerAppLanguageFromAndroidSettingsIsPickedUp() {
        val store = LanguageStore(context)
        val manager = context.getSystemService(LocaleManager::class.java)!!

        // A per-app language chosen in Android's own settings lands on Simplified Chinese.
        manager.applicationLocales = LocaleList.forLanguageTags("zh-CN")
        store.syncFromPlatformLocale()
        assertEquals(AppLanguage.Zh, store.language.value)
        assertEquals(SoulColdLocale.Zh, SoulColdStrings.currentLocale)
    }

    @Test
    fun backupRoundTripsLanguageAndFallsBackOnUnknownCode() {
        val original = Backup(player = PlayerBackup(PlayerPrefs(), language = AppLanguage.Ru.code))
        val encoded = encodeBackup(original)
        assertTrue(encoded.contains("\"language\": \"ru\""))
        val decoded = decodeBackup(encoded) as BackupRead.Read
        assertEquals("ru", decoded.backup.player?.language)
        assertEquals(AppLanguage.Ru, decoded.backup.player?.appLanguage())

        val unknown = """{"kind":"soulcold-settings","version":1,"player":{"language":"zz"}}"""
        val fallback = decodeBackup(unknown) as BackupRead.Read
        assertEquals("system", fallback.backup.player?.language)
        assertEquals(AppLanguage.System, fallback.backup.player?.appLanguage())
    }
}
