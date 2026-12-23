package org.junit

object Assume {
    fun assumeNotNull(vararg values: Any?) = check(values.all { it != null }) { "An assumption of the test does not hold" }
}
