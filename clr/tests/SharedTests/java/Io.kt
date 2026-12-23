// What Metrolist's desktop tests use of java.io, over System.IO.
package java.io

class File(
    val path: String,
) {
    constructor(parent: File, child: String) : this(System.IO.Path.Combine(parent.path, child))
    constructor(parent: String, child: String) : this(System.IO.Path.Combine(parent, child))

    val name: String get() = System.IO.Path.GetFileName(path)!!
    val absolutePath: String get() = System.IO.Path.GetFullPath(path)
    val parentFile: File get() = File(System.IO.Path.GetDirectoryName(absolutePath)!!)
    val isDirectory: Boolean get() = System.IO.Directory.Exists(path)
    val isFile: Boolean get() = System.IO.File.Exists(path)

    fun exists(): Boolean = isFile || isDirectory

    fun length(): Long = if (isFile) System.IO.FileInfo(path).Length else 0

    fun mkdirs(): Boolean = !isDirectory && System.IO.Directory.CreateDirectory(path).Exists

    fun delete(): Boolean {
        if (!exists()) return false
        if (isFile) System.IO.File.Delete(path) else System.IO.Directory.Delete(path)
        return true
    }

    fun listFiles(): Array<File>? =
        if (isDirectory) System.IO.Directory.GetFileSystemEntries(path).map { File(it) }.toTypedArray() else null

    fun toPath() = java.nio.file.Path(path)

    fun resolve(child: String): File = File(this, child)

    fun deleteRecursively(): Boolean {
        if (isDirectory) System.IO.Directory.Delete(path, true) else delete()
        return true
    }

    fun readText(): String = System.IO.File.ReadAllText(path)

    fun writeText(text: String) = System.IO.File.WriteAllText(path, text)

    fun readBytes(): ByteArray = Metro.Bytes.Read(path)

    fun writeBytes(bytes: ByteArray) = Metro.Bytes.Write(path, bytes)

    fun copyTo(target: File): File {
        System.IO.File.Copy(path, target.path)
        return target
    }

    override fun toString(): String = path

    override fun equals(other: Any?): Boolean = other is File && other.path == path

    override fun hashCode(): Int = path.length
}

open class IOException(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)
