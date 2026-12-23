package com.metrolist.shared.api

internal fun fixtureText(name: String): String =
    System.IO.File.ReadAllText("../shared/src/desktopTest/resources/youtube/$name")
