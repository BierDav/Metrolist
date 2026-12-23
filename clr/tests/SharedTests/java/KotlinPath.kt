package kotlin.io.path

fun createTempDirectory(prefix: String): java.nio.file.Path = java.nio.file.Files.createTempDirectory(prefix)
