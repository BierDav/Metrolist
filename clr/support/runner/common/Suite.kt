package suite

/** One test function of a suite, from the generated list (eng/gen-runner.py). */
class Case(val name: String, val body: () -> Unit)

/** Runs [cases] from index `--from N`, only those matching `--only REGEX`; eng/compare-tests.py reads the output. */
fun runSuite(cases: List<Case>, args: Array<String>) {
    var from = 0
    var only: Regex? = null
    var seconds = 60
    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--from" -> { i++; from = args[i].toInt() }
            "--only" -> { i++; only = Regex(args[i]) }
            "--timeout" -> { i++; seconds = args[i].toInt() }
            "--list" -> { cases.forEachIndexed { n, c -> println("$n ${c.name}") }; return }
        }
        i++
    }
    var n = from
    while (n < cases.size) {
        val case = cases[n]
        val pattern = only
        if (pattern == null || pattern.containsMatchIn(case.name)) {
            say("##START $n ${case.name}")
            val started = millis()
            val outcome = runWithTimeout(seconds, case.body)
            val took = millis() - started
            say("##${outcome.kind} $n ${case.name} $took ms")
            if (outcome.text != null) say(outcome.text.lines().joinToString("\n") { "##| $it" })
            if (outcome.kind == "HANG") exitNow(3)
        }
        n++
    }
    say("##DONE")
    exitNow(0)
}

class Outcome(val kind: String, val text: String?)
