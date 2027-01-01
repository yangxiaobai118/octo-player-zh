package app.soulcold.family

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.soulcold.i18n.SoulColdLocale
import app.soulcold.i18n.SoulColdStrings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FamilyChannelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @After
    fun english() = SoulColdStrings.setLocale(SoulColdLocale.En)

    @Test
    fun theChannelTakesTheNewLanguagesWordsWhenTheLanguageChanges() {
        SoulColdStrings.setLocale(SoulColdLocale.En)
        manager.createNotificationChannel(FamilyNotifier.channel())
        assertEquals("Family", manager.getNotificationChannel("family").name.toString())
        SoulColdStrings.setLocale(SoulColdLocale.Ru)
        FamilyNotifier.refreshChannel(context)
        val channel = manager.getNotificationChannel("family")
        assertEquals(SoulColdStrings.t("family.title"), channel.name.toString())
        assertEquals(SoulColdStrings.t("family.notice.channel_line"), channel.description)
        assertEquals("Семья", channel.name.toString())
    }

    @Test
    fun noChannelIsMadeBeforeTheFirstNotice() {
        manager.deleteNotificationChannel("family")
        FamilyNotifier.refreshChannel(context)
        assertNull(manager.getNotificationChannel("family"))
    }
}
