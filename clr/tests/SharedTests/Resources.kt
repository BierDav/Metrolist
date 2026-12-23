package com.metrolist.shared

/** The desktop tests' resources, read from the checkout; the tests run in clr/. */
internal fun resourceText(name: String): String = System.IO.File.ReadAllText("../shared/src/desktopTest/resources" + name)

/** A private property's field. */
internal fun field(
    owner: Any,
    name: String,
): Any? = Metro.Host.Field(owner, name)
