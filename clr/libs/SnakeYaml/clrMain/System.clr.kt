package it.krzeminski.snakeyaml.engine.kmp.internal

internal actual fun getEnvironmentVariable(key: String): String? = System.Environment.GetEnvironmentVariable(key)
internal actual fun objectIdentityHashCode(any: Any): IdentityHashCode =
    IdentityHashCode(System.Runtime.CompilerServices.RuntimeHelpers.GetHashCode(any))
