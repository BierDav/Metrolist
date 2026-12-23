package pages

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.host.ClrComposeHost
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import org.jetbrains.skia.Surface

private class FrameQueue {
    private val pending = ArrayDeque<() -> Unit>()

    fun post(job: () -> Unit) {
        System.Threading.Monitor.Enter(pending)
        try {
            pending.addLast(job)
        } finally {
            System.Threading.Monitor.Exit(pending)
        }
    }

    private fun take(): (() -> Unit)? {
        System.Threading.Monitor.Enter(pending)
        try {
            return pending.removeFirstOrNull()
        } finally {
            System.Threading.Monitor.Exit(pending)
        }
    }

    fun drain() {
        while (true) {
            val job = take() ?: return
            job()
        }
    }
}

@OptIn(ExperimentalUnsignedTypes::class)
fun main(args: Array<String>) {
    val bytes = System.IO.File.ReadAllBytes(args[0])
    val font = FontFamily(Font("page-fixture", ByteArray(bytes.size) { bytes[it].toByte() }))
    val finish = mutableStateOf(false)
    val pictures = mutableMapOf<String, ByteArray>()
    val queue = FrameQueue()
    val host = ClrComposeHost(post = { queue.post(it) }, widthPx = WIDTH, heightPx = HEIGHT)
    val surface = Surface.makeRasterN32Premul(WIDTH, HEIGHT)
    try {
        host.setContent { Pages(font, finish.value) { finish.value = true } }
        for (frame in 0..90) {
            if (frame in 31..35) sendInput(frame) { type, x, y, t -> host.sendPointer(type, x, y, t) }
            if (frame == 90) check(finish.value) { "The primary button did not advance to the next page" }
            queue.drain()
            surface.canvas.clear(0)
            host.render(surface.canvas, frame * 16_666_667L)
            pageName(frame)?.let { page ->
                val name = "$page-clr.png"
                val png = surface.makeImageSnapshot().encodeToData()!!.bytes
                System.IO.File.WriteAllBytes(System.IO.Path.Combine(args[1], name), UByteArray(png.size) { png[it].toUByte() })
                pictures[page] = png
            }
        }
        checkTransition(pictures)
    } finally {
        host.close()
        surface.close()
    }
}
