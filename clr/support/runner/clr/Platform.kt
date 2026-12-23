package suite

fun millis(): Long = System.Environment.TickCount64
fun say(line: String) { System.Console.Out.WriteLine(line); System.Console.Out.Flush() }
fun exitNow(code: Int) { System.Environment.Exit(code) }

fun runWithTimeout(seconds: Int, body: () -> Unit): Outcome {
    var outcome: Outcome? = null
    val thread = System.Threading.Thread(System.Threading.ThreadStart {
        outcome = try { body(); Outcome("PASS", null) } catch (e: Throwable) { Outcome("FAIL", describe(e)) }
    }, 64 * 1024 * 1024)
    thread.IsBackground = true
    thread.Start()
    if (!thread.Join(seconds * 1000)) return Outcome("HANG", null)
    return outcome ?: Outcome("FAIL", "no outcome")
}

/** The exception with its .NET stack and everything inside it. */
private fun describe(e: Throwable): String {
    val text = StringBuilder()
    var current: Throwable? = e
    var depth = 0
    while (current != null && depth < 6) {
        val x = current as System.Exception
        text.append(if (depth == 0) "" else "Caused by: ").append(x.toString()).append("\n").append(x.StackTrace ?: "").append("\n")
        current = x.InnerException
        depth++
    }
    return text.toString()
}
