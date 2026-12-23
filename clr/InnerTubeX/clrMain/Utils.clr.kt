package com.metrolist.innertubex.utils

public actual fun sha1(input: String): String {
    val hex: String = System.Convert.ToHexString(System.Security.Cryptography.SHA1.HashData(input.encodeToByteArray().asUByteArray()))
    return hex.lowercase()
}
