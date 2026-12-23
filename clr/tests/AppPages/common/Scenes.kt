@file:OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
package apppages

import com.metrolist.shared.db.daos.DatabaseDao
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.getDatabaseBuilder
import com.metrolist.shared.state.coreModule
import com.metrolist.shared.youtube.di.sharedModule
import org.koin.core.context.startKoin
import org.koin.dsl.module
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.text.font.FontFamily
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.allPluralStringResources
import com.metrolist.shared.generated.resources.allStringResources
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

const val WIDTH = 420
const val HEIGHT = 760

/** One input event before a frame is drawn. */
class Input(val frame: Int, val type: PointerEventType, val x: Float, val y: Float, val pointer: PointerType)

/** A page with invented data, the gestures on it and the frames to record. [log] gets what the page reports back. */
class Scene(val name: String, val frames: List<Int>, val inputs: List<Input>, val content: @Composable (FontFamily, log: (String) -> Unit) -> Unit)

class Gestures {
    val inputs = mutableListOf<Input>()

    fun tap(frame: Int, x: Float, y: Float, pointer: PointerType = PointerType.Touch) {
        if (pointer == PointerType.Mouse) inputs += Input(frame, PointerEventType.Move, x, y, pointer)
        inputs += Input(frame, PointerEventType.Press, x, y, pointer)
        inputs += Input(frame + 3, PointerEventType.Release, x, y, pointer)
    }

    /** Hold for [hold] frames, move in [steps] frames, rest for [rest] frames, let go. */
    fun drag(frame: Int, x0: Float, y0: Float, x1: Float, y1: Float, hold: Int = 0, steps: Int = 12, rest: Int = 0, pointer: PointerType = PointerType.Touch) {
        if (pointer == PointerType.Mouse) inputs += Input(frame, PointerEventType.Move, x0, y0, pointer)
        inputs += Input(frame, PointerEventType.Press, x0, y0, pointer)
        for (i in 1..steps) {
            val part = i.toFloat() / steps
            inputs += Input(frame + hold + i, PointerEventType.Move, x0 + (x1 - x0) * part, y0 + (y1 - y0) * part, pointer)
        }
        inputs += Input(frame + hold + steps + rest + 1, PointerEventType.Release, x1, y1, pointer)
    }
}

/** Loads every text once, off the UI thread. On the JVM a page can otherwise block the UI thread for a text that a coroutine of the UI thread is loading. */
suspend fun loadTexts() {
    // A few texts exist in other languages only.
    val missing = Res.allStringResources.values.count { runCatching { getString(it) }.isFailure } +
        Res.allPluralStringResources.values.count { runCatching { getPluralString(it, 1, 1) }.isFailure }
    println("texts: ${Res.allStringResources.size + Res.allPluralStringResources.size}, not in the default language: $missing")
}

fun gestures(block: Gestures.() -> Unit): List<Input> = Gestures().apply(block).inputs

/** Runs a scene. [draw] draws a frame and returns its picture when the second argument is true. */
fun Scene.play(send: (Input, Long) -> Unit, draw: (Int, Boolean) -> ByteArray?, save: (String, ByteArray) -> Unit, print: (String) -> Unit) {
    val byFrame = inputs.groupBy { it.frame }
    var previous: ByteArray? = null
    for (frame in 0..frames.max()) {
        // The input of a frame follows the picture of the one before.
        byFrame[frame]?.forEachIndexed { i, input -> send(input, frame * 16_666_667L / 1_000_000L + i) }
        val png = draw(frame, frame in frames) ?: continue
        save("$name-$frame", png)
        // Two equal pictures in a row mean that a gesture did nothing or that the frame was chosen badly.
        print("$name frame $frame: ${if (previous?.contentEquals(png) == true) "SAME AS BEFORE" else "new picture"}")
        previous = png
    }
}

/** What the app registers when it starts, with a new database in this program's own empty home. */
fun startApp() {
    startKoin {
        modules(coreModule, sharedModule, module {
            single<MusicDatabase> { getDatabaseBuilder(null).build() }
            single<DatabaseDao> { get<MusicDatabase>().dao() }
        })
    }
}
