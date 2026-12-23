package com.metrolist.shared.utils

internal actual fun decomposeCanonical(text: String): String = Metro.Normalization.Decompose(text)
internal actual fun composeCanonical(text: String): String = Metro.Normalization.Compose(text)
