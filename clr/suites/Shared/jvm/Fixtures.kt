package com.metrolist.shared.api

internal fun fixtureText(name: String): String =
    java.io.File("../shared/src/desktopTest/resources/youtube", name).readText()
