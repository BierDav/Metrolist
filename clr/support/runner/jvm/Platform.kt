package suite

fun millis(): Long = System.nanoTime() / 1_000_000
fun say(line: String) { println(line); System.out.flush() }
fun exitNow(code: Int) { Runtime.getRuntime().halt(code) }

fun runWithTimeout(seconds: Int, body: () -> Unit): Outcome {
    var outcome: Outcome? = null
    val thread = Thread(null, {
        outcome = try { body(); Outcome("PASS", null) } catch (e: Throwable) { Outcome("FAIL", e.stackTraceToString()) }
    }, "case", 64L * 1024 * 1024)
    thread.isDaemon = true
    thread.start()
    thread.join(seconds * 1000L)
    if (thread.isAlive) return Outcome("HANG", null)
    return outcome ?: Outcome("FAIL", "no outcome")
}
