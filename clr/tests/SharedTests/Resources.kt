package com.metrolist.shared

/** The desktop tests' resources, read from the checkout; the tests run in shared/. */
internal fun resourceText(name: String): String = System.IO.File.ReadAllText("src/desktopTest/resources" + name)

/** A private property's field. */
internal fun field(
    owner: Any,
    name: String,
): Any? = Metro.Host.Field(owner, name)
