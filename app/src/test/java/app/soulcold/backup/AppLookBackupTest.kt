package app.soulcold.backup

import app.soulcold.player.PlayerPrefs
import app.soulcold.theme.AppLook
import app.soulcold.theme.MaterialColorChoice
import app.soulcold.theme.MaterialColorSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLookBackupTest {
    @Test
    fun materialLookRoundTripsThroughBackup() {
        val encoded = encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(), theme = "SoulCold", look = AppLook.Material.name)))
        val read = decodeBackup(encoded) as BackupRead.Read
        val player = requireNotNull(read.backup.player)
        assertEquals("Material", player.look)
        assertEquals(AppLook.Material, player.appLook(offered = true))
        assertEquals(AppLook.SoulCold, player.appLook(offered = false))
    }

    @Test
    fun soulcoldLookRoundTripsThroughBackup() {
        val encoded = encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(), theme = "Moss", look = AppLook.SoulCold.name)))
        val read = decodeBackup(encoded) as BackupRead.Read
        val player = requireNotNull(read.backup.player)
        assertEquals("SoulCold", player.look)
        assertEquals(AppLook.SoulCold, player.appLook(offered = true))
    }

    @Test
    fun missingOrUnknownLookDefaultsSafelyToSoulCold() {
        val oldBackup = encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(), theme = "Dusk")))
        val readOld = decodeBackup(oldBackup) as BackupRead.Read
        assertNull(readOld.backup.player?.look)
        assertEquals(AppLook.SoulCold, readOld.backup.player?.appLook(offered = true))

        val unknownBackup = encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(), theme = "Dusk", look = "FutureLook")))
        val readUnknown = decodeBackup(unknownBackup) as BackupRead.Read
        assertEquals("FutureLook", readUnknown.backup.player?.look)
        assertEquals(AppLook.SoulCold, readUnknown.backup.player?.appLook(offered = true))
    }

    @Test
    fun materialColorChoicesAndCustomHexRoundTripThroughBackup() {
        for (choice in MaterialColorChoice.entries) {
            val encoded = encodeBackup(
                Backup(
                    player = PlayerBackup(
                        prefs = PlayerPrefs(),
                        theme = "SoulCold",
                        look = AppLook.Material.name,
                        materialColor = choice.name,
                        materialCustomColor = 0xFFD45B47.toInt(),
                    ),
                ),
            )
            val read = decodeBackup(encoded) as BackupRead.Read
            val player = requireNotNull(read.backup.player)
            assertEquals(choice.name, player.materialColor)
            assertEquals(0xFFD45B47.toInt(), player.materialCustomColor)
            val restoredOffered = player.materialColorSettings(wallpaperOffered = true)
            assertEquals(choice, restoredOffered.choice)
            assertEquals(0xFFD45B47.toInt(), restoredOffered.customArgb)

            val restoredNoWallpaper = player.materialColorSettings(wallpaperOffered = false)
            val expected = if (choice == MaterialColorChoice.Wallpaper) MaterialColorChoice.Default else choice
            assertEquals(expected, restoredNoWallpaper.choice)
        }
    }

    @Test
    fun missingUnknownOrNonOpaqueMaterialColorDefaultsSafely() {
        val legacy = encodeBackup(Backup(player = PlayerBackup(PlayerPrefs(), theme = "SoulCold", look = AppLook.Material.name)))
        val readLegacy = decodeBackup(legacy) as BackupRead.Read
        assertNull(readLegacy.backup.player?.materialColor)
        assertNull(readLegacy.backup.player?.materialCustomColor)
        assertEquals(MaterialColorSettings(hasCustom = false), readLegacy.backup.player?.materialColorSettings(wallpaperOffered = true))

        val unknown = encodeBackup(
            Backup(
                player = PlayerBackup(
                    prefs = PlayerPrefs(),
                    look = AppLook.Material.name,
                    materialColor = "FutureColor",
                    materialCustomColor = 0x00123456,
                ),
            ),
        )
        val readUnknown = decodeBackup(unknown) as BackupRead.Read
        val settings = requireNotNull(readUnknown.backup.player).materialColorSettings(wallpaperOffered = true)
        assertEquals(MaterialColorChoice.Default, settings.choice)
        assertEquals(0xFF123456.toInt(), settings.customArgb)
    }
}
