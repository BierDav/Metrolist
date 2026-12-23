package kotlinx.coroutines.test.internal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.setMain as installMain

internal actual fun Dispatchers.getTestMainDispatcher(): TestMainDispatcher =
    when (val main = Main) {
        is TestMainDispatcher -> main
        else -> TestMainDispatcher({ main }).also { Dispatchers.installMain(it) }
    }
