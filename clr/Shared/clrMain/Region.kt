package com.metrolist.shared.state

import Metro.Host

internal actual val platformCountryCodes: Set<String> by lazy { Host.Countries.split(' ').toSet() }

internal actual val platformContentLanguageCodes: Set<String> by lazy { Host.LanguageTags.split(' ').toSet() }

internal actual fun canonicalLanguageTag(tag: String): String = Host.CanonicalTag(tag)
