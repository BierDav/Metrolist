@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)
package apppages

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import java.io.File
import java.util.concurrent.FutureTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import javax.swing.SwingUtilities

/** Compose's delayed callbacks come on this thread, so the scene has to live there too. */
private fun <T> onUi(block: () -> T): T = FutureTask(block).also(SwingUtilities::invokeLater).get()

/** <font> <folder> [scene]... */
fun main(args: Array<String>) {
    runBlocking(Dispatchers.Default) { loadTexts() }
    val font = FontFamily(Font("page-fixture", File(args[0]).readBytes()))
    startApp()
    runBlocking { fillDatabase() }
    for (warmup in listOf(true, false)) for (page in (scenes + moreScenes + dataScenes).filter { args.size < 3 || it.name in args.drop(2) }) {
        // With the default, Unconfined, a coroutine goes on inside the frame. In a window and on .NET it waits for the UI thread.
        val scene = onUi { ImageComposeScene(WIDTH, HEIGHT, coroutineContext = Dispatchers.Main) { page.content(font) { if (!warmup) println("${page.name} event: $it") } } }
        val start = System.nanoTime()
        try {
            page.play(
                send = { e, t -> onUi { scene.sendPointerEvent(e.type, Offset(e.x, e.y), timeMillis = t, type = e.pointer) } },
                draw = { frame, wanted ->
                    // A long press is a delay in real time, so frames keep to it.
                    Thread.sleep(((start + frame * 16_666_667L - System.nanoTime()) / 1_000_000).coerceAtLeast(0))
                    onUi { scene.render(frame * 16_666_667L).use { image -> if (wanted) image.encodeToData()!!.bytes else null } }
                },
                save = { name, png -> if (!warmup) File(args[1], "$name-jvm.png").writeBytes(png) },
                print = { if (!warmup) println(it) },
            )
        } finally {
            onUi { scene.close() }
        }
    }
    System.exit(0)
}
