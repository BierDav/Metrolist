package isolation

import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.flushDesktopSettings
import com.metrolist.shared.utils.PortableMode
import com.metrolist.shared.utils.XdgUtils
import java.io.File

/** Writes a setting, the liked songs, and sign-in data that is invented. <the real home>: does nothing when a folder is inside it. */
fun main(args: Array<String>) {
    val real = File(args[0]).canonicalFile
    val folders = listOf(XdgUtils.getXdgConfigHome(), XdgUtils.getXdgDataHome(), XdgUtils.getXdgStateHome(), XdgUtils.getSystemXdgStateHome(),
        XdgUtils.getXdgCacheHome(), File(System.getProperty("user.home")), File(System.getProperty("java.io.tmpdir")))
    folders.forEach { check(!it.canonicalFile.startsWith(real)) { "$it is inside the real home" } }
    check(PortableMode.directory != null) { "not in portable mode" }
    val settings = Settings.shared
    println("before: liked songs ${settings.likedSongsJson.length} characters, cookie ${settings.innerTubeCookie?.length ?: 0} characters")
    settings.hideRecentSearches = !settings.hideRecentSearches
    settings.likedSongsJson = "[ ]"
    settings.innerTubeCookie = "invented=1"
    flushDesktopSettings()
    println("after: liked songs ${settings.likedSongsJson.length} characters, cookie ${settings.innerTubeCookie?.length ?: 0} characters")
}
