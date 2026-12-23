package com.metrolist.shared.api.lyrics.romanizer

internal actual fun glyphmindStorageDirectory(): String = System.IO.Path.Combine(Metro.Host.DataDirectory, "glyphmind")

internal actual fun removeLegacyJapaneseDictionary() = Unit
