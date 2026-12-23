@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)
package pages

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import java.io.File

fun main(args: Array<String>) {
    val font = FontFamily(Font("page-fixture", File(args[0]).readBytes()))
    val finish = mutableStateOf(false)
    val pictures = mutableMapOf<String, ByteArray>()
    val scene = ImageComposeScene(WIDTH, HEIGHT) {
        Pages(font, finish.value) { finish.value = true }
    }
    try {
        for (frame in 0..90) {
            if (frame in 31..35) sendInput(frame) { type, x, y, t -> scene.sendPointerEvent(type, Offset(x, y), timeMillis = t) }
            if (frame == 90) check(finish.value) { "The primary button did not advance to the next page" }
            scene.render(frame * 16_666_667L).use { image ->
                pageName(frame)?.let { page ->
                    val png = checkNotNull(image.encodeToData()).bytes
                    File(args[1], "$page-jvm.png").writeBytes(png)
                    pictures[page] = png
                }
            }
        }
        checkTransition(pictures)
    } finally {
        scene.close()
    }
}
