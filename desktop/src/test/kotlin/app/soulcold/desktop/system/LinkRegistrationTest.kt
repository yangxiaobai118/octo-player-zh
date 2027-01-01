package app.soulcold.desktop.system

import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkRegistrationTest {
    @Test
    fun theLinkCommandQuotesTheProgramAndTheLink() {
        // A program under a folder with spaces still gets the whole link.
        assertEquals("\"C:/Users/A B/SoulCold/SoulCold.exe\" \"%1\"", linkCommand("C:/Users/A B/SoulCold/SoulCold.exe"))
    }

    @Test
    fun windowsKeepsTheRegistrationExactly() {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"))
        // A scheme of the test's own, never soulcold itself, removed after.
        val key = "Software\\Classes\\soulcold-test-" + System.nanoTime()
        val program = "C:\\Program Files\\SoulCold\\SoulCold.exe"
        try {
            assertNull(linkProgramOnWindows(key))
            assertTrue(registerLinksOnWindows(program, key))
            assertEquals("\"$program\" \"%1\"", linkProgramOnWindows(key))
            // Asked again from the same place, nothing needs writing.
            assertTrue(registerLinksOnWindows(program, key))
        } finally {
            forgetLinksOnWindows(key)
        }
        assertNull(linkProgramOnWindows(key))
    }

    @Test
    fun onlyTheInstalledLauncherCountsAsInstalled() {
        assertEquals("C:/Users/b/AppData/Local/SoulCold/SoulCold.exe", installedProgram(null, "C:/Users/b/AppData/Local/SoulCold/SoulCold.exe"))
        assertEquals("/opt/soulcold/bin/SoulCold", installedProgram(null, "/opt/soulcold/bin/SoulCold"))
        assertEquals("/opt/soulcold/bin/SoulCold", installedProgram("/opt/soulcold/bin/SoulCold", "/usr/lib/jvm/bin/java"))
        // A build runs on Java: nothing is registered for it.
        assertNull(installedProgram(null, "C:/jdks/17/bin/java.exe"))
        assertNull(installedProgram(null, null))
        // A run with a folder of its own touches nothing of the system's.
        assertNull(installedProgram("C:/Users/b/AppData/Local/SoulCold/SoulCold.exe", "C:/Users/b/AppData/Local/SoulCold/SoulCold.exe", separate = true))
    }

    @Test
    fun linuxGetsTheAppsEntryWithFilesAndLinksOnlyOnce() {
        val folder = kotlin.io.path.createTempDirectory("soulcold-apps").toFile()
        try {
            assertTrue(registerWithLinuxDesktop("/opt/soulcold/bin/SoulCold", folder, makeDefault = false))
            // Named as the package names its own, so it is read in its place.
            val file = java.io.File(folder, "soulcold-SoulCold.desktop")
            val entry = file.readText()
            assertTrue("Exec=\"/opt/soulcold/bin/SoulCold\" %U" in entry)
            assertTrue("Icon=/opt/soulcold/lib/SoulCold.png" in entry)
            assertTrue("audio/flac;" in entry)
            assertTrue("x-scheme-handler/soulcold;" in entry)
            // The same program again changes nothing.
            val written = file.lastModified()
            assertTrue(registerWithLinuxDesktop("/opt/soulcold/bin/SoulCold", folder, makeDefault = false))
            assertEquals(written, file.lastModified())
        } finally {
            folder.deleteRecursively()
        }
        assertEquals(java.io.File("/x/data", "applications"), linuxApplicationsFolder(mapOf("XDG_DATA_HOME" to "/x/data")::get, "/home/b"))
        assertEquals(java.io.File("/home/b/.local/share", "applications"), linuxApplicationsFolder({ null }, "/home/b"))
    }

    // Inside a Flatpak nothing is written: the Flatpak's own entry starts
    // SoulCold in its sandbox. The media controls and notices name that entry.
    @Test
    fun aFlatpakWritesNoEntryAndNamesItsOwn() {
        val folder = kotlin.io.path.createTempDirectory("soulcold-apps").toFile()
        val flatpak = mapOf("FLATPAK_ID" to "app.soulcold")::get
        try {
            assertTrue(registerWithLinuxDesktop("/app/soulcold/bin/SoulCold", folder, makeDefault = false, env = flatpak))
            assertTrue(folder.listFiles().isNullOrEmpty())
        } finally {
            folder.deleteRecursively()
        }
        assertTrue(inFlatpak(flatpak))
        assertEquals("app.soulcold", linuxDesktopId(flatpak))
        assertEquals("soulcold-SoulCold", linuxDesktopId { null })
    }

    // An AppImage's files go when it quits: the entry starts the AppImage
    // file (quoted, spaces and all) and shows an icon copied out of it.
    @Test
    fun anAppImagesEntryOutlivesItsMountedFiles() {
        val root = kotlin.io.path.createTempDirectory("soulcold-image").toFile()
        try {
            val mount = java.io.File(root, ".mount_SoulColdAb12").apply { java.io.File(this, "usr/lib").mkdirs() }
            java.io.File(mount, "usr/lib/SoulCold.png").writeBytes(byteArrayOf(1, 2, 3))
            val image = java.io.File(root, "My Apps/SoulCold.AppImage").apply { parentFile.mkdirs(); writeText("image") }
            val applications = java.io.File(root, "data/applications")
            val env = mapOf("APPDIR" to mount.path, "APPIMAGE" to image.path)::get
            val program = "${mount.path}/usr/bin/SoulCold"
            assertTrue(registerWithLinuxDesktop(program, applications, makeDefault = false, env = env))
            mount.deleteRecursively()
            val entry = java.io.File(applications, "soulcold-SoulCold.desktop").readText()
            assertTrue("Exec=\"${image.absoluteFile.path}\" %U" in entry, entry)
            assertFalse(mount.name in entry, "nothing points into the mounted files")
            val icon = java.io.File(entry.lineSequence().first { it.startsWith("Icon=") }.substringAfter('='))
            assertTrue(icon.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
            assertEquals(java.io.File(root, "data/icons/hicolor/512x512/apps/app.soulcold.png"), icon)
        } finally {
            root.deleteRecursively()
        }
    }

    // Files unpacked from an AppImage by hand have no AppImage to start
    // again, so nothing is written for them.
    @Test
    fun anUnpackedAppImageWritesNoEntry() {
        val root = kotlin.io.path.createTempDirectory("soulcold-unpacked").toFile()
        try {
            val folder = java.io.File(root, "squashfs-root")
            val applications = java.io.File(root, "applications")
            val env = mapOf("APPDIR" to folder.path)::get
            assertTrue(inUnpackedAppImageFolder("${folder.path}/usr/bin/SoulCold", env))
            assertTrue(registerWithLinuxDesktop("${folder.path}/usr/bin/SoulCold", applications, makeDefault = false, env = env))
            assertFalse(applications.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    // APPDIR and APPIMAGE count only when SoulCold's program is inside APPDIR:
    // an AppImage that started SoulCold (a terminal, say) passes its own on.
    @Test
    fun anotherAppImagesVariablesAreNeverSoulColds() {
        val terminal = mapOf("APPDIR" to "/tmp/.mount_TermX1", "APPIMAGE" to "/home/b/Apps/Terminal.AppImage")::get
        assertNull(runningAppImage("/opt/soulcold/bin/SoulCold", terminal))
        assertFalse(inUnpackedAppImageFolder("/opt/soulcold/bin/SoulCold", mapOf("APPDIR" to "/home/b/squashfs-root")::get))
        assertNull(runningAppImage(null, terminal))
        val soulcold = mapOf("APPDIR" to "/tmp/.mount_SoulColdQ7", "APPIMAGE" to "/home/b/Apps/SoulCold.AppImage")::get
        val running = runningAppImage("/tmp/.mount_SoulColdQ7/usr/bin/SoulCold", soulcold)!!
        assertEquals(java.io.File("/home/b/Apps/SoulCold.AppImage").absoluteFile, running.file)
        assertFalse(running.unpacked)
        val unpacked = mapOf("APPDIR" to "/tmp/appimage_extracted_5f3a", "APPIMAGE" to "/home/b/Apps/SoulCold.AppImage")::get
        assertTrue(runningAppImage("/tmp/appimage_extracted_5f3a/usr/bin/SoulCold", unpacked)!!.unpacked)
        // A folder that only starts with the same letters is not APPDIR.
        assertNull(runningAppImage("/tmp/.mount_SoulColdQ7-other/usr/bin/SoulCold", soulcold))
    }
}
