package java.nio.file

import java.io.File

class Path(
    private val path: String,
) {
    fun resolve(child: String): Path = Path(System.IO.Path.Combine(path, child))

    fun toFile(): File = File(path)

    override fun toString(): String = path

    companion object {
        fun of(path: String): Path = Path(path)
    }
}

object Files {
    fun createTempDirectory(prefix: String): Path = Path(System.IO.Directory.CreateTempSubdirectory(prefix).FullName)

    fun createTempFile(
        prefix: String,
        suffix: String,
    ): Path {
        val file = createTempDirectory(prefix).toFile().resolve("file" + suffix)
        file.writeText("")
        return file.toPath()
    }

    fun exists(path: Path): Boolean = path.toFile().exists()

    fun delete(path: Path) {
        check(path.toFile().delete()) { "$path is not there" }
    }

    fun deleteIfExists(path: Path): Boolean = path.toFile().delete()

    fun readString(path: Path): String = path.toFile().readText()
}
