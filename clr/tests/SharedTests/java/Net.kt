// What Metrolist's desktop tests use of java.net, over System.Net.
package java.net

class ServerSocket(
    port: Int,
) : AutoCloseable {
    private val listener = System.Net.Sockets.TcpListener.Create(port).also { it.Start() }

    val localPort: Int = (listener.LocalEndpoint as System.Net.IPEndPoint).Port
    val isBound: Boolean = true

    override fun close() = listener.Stop()
}
