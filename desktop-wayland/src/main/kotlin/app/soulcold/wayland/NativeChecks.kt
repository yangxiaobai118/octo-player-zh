package app.soulcold.wayland

import app.soulcold.desktop.system.FilePicker
import app.soulcold.desktop.system.FileRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Opt-in acceptance check, analogous to the desktop's soulcold.checkPlay. Uses
// the exact same portal adapter as playlist/EQ import and export actions.
internal suspend fun checkFileDialogs(files: FilePicker) {
    println("wayland: check-files save")
    val saved = checkNotNull(files.choose(FileRequest("SoulCold check: Save", save = true, suggested = "SoulCold native files.txt")))
    withContext(Dispatchers.IO) { saved.writeText("SoulCold portal UTF-8 ✓\n") }
    println("wayland: check-files open")
    val opened = checkNotNull(files.choose(FileRequest("SoulCold check: Open", folder = saved.parentFile)))
    check(withContext(Dispatchers.IO) { opened.readText() } == "SoulCold portal UTF-8 ✓\n")
    println("wayland: check-files PASS")
}
