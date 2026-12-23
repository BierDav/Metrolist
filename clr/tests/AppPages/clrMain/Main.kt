package apppages

import androidx.compose.ui.host.ClrComposeHost
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Surface

/** What Compose posts for its UI thread: this program runs it before the next frame. */
private class FrameQueue {
    private val pending = ArrayDeque<() -> Unit>()

    fun post(job: () -> Unit) {
        System.Threading.Monitor.Enter(pending)
        try { pending.addLast(job) } finally { System.Threading.Monitor.Exit(pending) }
    }

    private fun take(): (() -> Unit)? {
        System.Threading.Monitor.Enter(pending)
        try { return pending.removeFirstOrNull() } finally { System.Threading.Monitor.Exit(pending) }
    }

    fun drain() {
        while (true) (take() ?: return)()
    }
}

/** <font> <folder> [scene]... */
@OptIn(ExperimentalUnsignedTypes::class)
fun main(args: Array<String>) {
    // Dates and times follow the computer's region otherwise; the JVM side has the same one.
    System.Globalization.CultureInfo.DefaultThreadCurrentCulture = System.Globalization.CultureInfo.GetCultureInfo("en-US")
    System.Globalization.CultureInfo.CurrentCulture = System.Globalization.CultureInfo.GetCultureInfo("en-US")
    runBlocking { loadTexts() }
    val bytes = System.IO.File.ReadAllBytes(args[0])
    val font = FontFamily(Font("page-fixture", ByteArray(bytes.size) { bytes[it].toByte() }))
    val chosen = args.drop(2)
    startApp()
    runBlocking { fillDatabase() }
    for (warmup in listOf(true, false)) for (page in (scenes + moreScenes + dataScenes).filter { chosen.isEmpty() || it.name in chosen }) {
        val queue = FrameQueue()
        val host = ClrComposeHost(post = { queue.post(it) }, widthPx = WIDTH, heightPx = HEIGHT)
        val surface = Surface.makeRasterN32Premul(WIDTH, HEIGHT)
        val clock = System.Diagnostics.Stopwatch.StartNew()
        try {
            host.setContent { page.content(font) { if (!warmup) println("${page.name} event: $it") } }
            page.play(
                send = { e, t ->
                    queue.drain()
                    host.sendPointer(e.type, e.x, e.y, t, e.pointer)
                },
                draw = { frame, wanted ->
                    // A long press is a delay in real time, so frames keep to it.
                    val ahead = frame * 16_666_667L / 1_000_000L - clock.ElapsedMilliseconds
                    if (ahead > 0) System.Threading.Thread.Sleep(ahead.toInt())
                    queue.drain()
                    surface.canvas.clear(0)
                    host.render(surface.canvas, frame * 16_666_667L)
                    queue.drain()
                    if (wanted) surface.makeImageSnapshot().encodeToData()!!.bytes else null
                },
                save = { name, png -> if (!warmup) System.IO.File.WriteAllBytes(System.IO.Path.Combine(args[1], "$name-clr.png"), UByteArray(png.size) { png[it].toUByte() }) },
                print = { if (!warmup) println(it) },
            )
        } finally {
            host.close()
            surface.close()
        }
    }
}
