using System.Net;
using System.Net.Sockets;
using System.Net.WebSockets;
using System.Security.Cryptography;
using System.Text;
namespace Metro;

/// <summary>What another device connects to: WebSockets at /connect, over IPv4 and IPv6. HttpListener can neither choose a free port nor take both, so the
/// handshake is here. After Dispose the port is free again and every link has ended.</summary>
public sealed class DeviceServer : IDisposable
{
    readonly Socket listener = new(AddressFamily.InterNetworkV6, SocketType.Stream, ProtocolType.Tcp) { DualMode = true };
    readonly CancellationTokenSource stop = new();

    public DeviceServer(int port)
    {
        try { listener.Bind(new IPEndPoint(IPAddress.IPv6Any, port)); listener.Listen(); }
        catch { listener.Dispose(); throw; }
    }
    public int Port => ((IPEndPoint)listener.LocalEndPoint).Port;

    /// <summary>The next connection, before its handshake. Null when the server has stopped.</summary>
    public async Task<DeviceLink> Accept()
    {
        try { return new DeviceLink(await listener.AcceptAsync(stop.Token), stop.Token); }
        catch (Exception) when (stop.IsCancellationRequested) { return null; }
    }
    public void Dispose() { stop.Cancel(); listener.Dispose(); }
}

public sealed class DeviceLink(Socket socket, CancellationToken stop)
{
    readonly NetworkStream stream = new(socket, ownsSocket: true);
    readonly SemaphoreSlim sending = new(1);
    WebSocket link;

    public string RemoteHost { get; } = socket.RemoteEndPoint is IPEndPoint from ? (from.Address.IsIPv4MappedToIPv6 ? from.Address.MapToIPv4() : from.Address).ToString() : null;

    /// <summary>The server's half of the handshake. False, with the connection closed, when it isn't a WebSocket for /connect from a near address.</summary>
    public async Task<bool> Open()
    {
        try
        {
            using var limit = CancellationTokenSource.CreateLinkedTokenSource(stop); limit.CancelAfter(TimeSpan.FromSeconds(10));
            var head = new List<byte>(); var one = new byte[1];   // byte by byte, so that nothing of the first frame is taken
            while (!(head.Count >= 4 && head[^4] == '\r' && head[^3] == '\n' && head[^2] == '\r' && head[^1] == '\n'))
            {
                if (head.Count > 16 * 1024 || await stream.ReadAsync(one, limit.Token) == 0) return Refuse();
                head.Add(one[0]);
            }
            var lines = Encoding.Latin1.GetString([.. head]).Split("\r\n");
            var fields = lines.Skip(1).Where(l => l.Contains(':')).ToLookup(l => l[..l.IndexOf(':')].Trim(), l => l[(l.IndexOf(':') + 1)..].Trim(), StringComparer.OrdinalIgnoreCase);
            var key = fields["Sec-WebSocket-Key"].FirstOrDefault();
            var target = lines[0].Split(' ');
            if (key == null || target.Length != 3 || target[0] != "GET" || target[1].Split('?')[0] != "/connect" || !Near(RemoteHost))
            {
                await stream.WriteAsync("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"u8.ToArray(), limit.Token);
                return Refuse();
            }
            var accept = Convert.ToBase64String(SHA1.HashData(Encoding.ASCII.GetBytes(key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11")));
            await stream.WriteAsync(Encoding.ASCII.GetBytes($"HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: {accept}\r\n\r\n"), limit.Token);
            link = WebSocket.CreateFromStream(stream, new WebSocketCreationOptions { IsServer = true });
            return true;
        }
        catch (Exception e) when (e is IOException or OperationCanceledException or SocketException) { return Refuse(); }
    }
    bool Refuse() { stream.Dispose(); return false; }

    /// <summary>The next text. Null when the link has ended. A longer one than the limit ends the link: InvalidDataException.</summary>
    public async Task<string> Receive(int limit)
    {
        var buffer = new byte[4096]; var text = new MemoryStream();
        while (true)
        {
            ValueWebSocketReceiveResult part;
            try { part = await link.ReceiveAsync(buffer.AsMemory(), stop); }
            catch (Exception e) when (e is WebSocketException or IOException or OperationCanceledException or ObjectDisposedException) { return null; }
            if (part.MessageType == WebSocketMessageType.Close) return null;
            text.Write(buffer, 0, part.Count);
            if (text.Length > limit) { await Close(WebSocketCloseStatus.MessageTooBig); throw new InvalidDataException($"A frame of more than {limit} bytes"); }
            if (!part.EndOfMessage) continue;
            if (part.MessageType == WebSocketMessageType.Text) return Encoding.UTF8.GetString(text.GetBuffer(), 0, (int)text.Length);
            text.SetLength(0);
        }
    }

    public async Task Send(string text)
    {
        await sending.WaitAsync(stop);
        try { await link.SendAsync(Encoding.UTF8.GetBytes(text), WebSocketMessageType.Text, true, stop); }
        finally { sending.Release(); }
    }

    public Task Close() => Close(WebSocketCloseStatus.NormalClosure);
    async Task Close(WebSocketCloseStatus status)
    {
        using var limit = new CancellationTokenSource(TimeSpan.FromSeconds(1));
        try
        {
            await sending.WaitAsync(limit.Token);
            try { if (link?.State is WebSocketState.Open or WebSocketState.CloseReceived) await link.CloseOutputAsync(status, null, limit.Token); }
            finally { sending.Release(); }
        }
        catch (Exception e) when (e is WebSocketException or IOException or OperationCanceledException or ObjectDisposedException) { }
        if (status == WebSocketCloseStatus.NormalClosure) { link?.Dispose(); stream.Dispose(); }
    }

    static bool Near(string host)
    {
        if (!IPAddress.TryParse(host, out var address)) return false;
        if (IPAddress.IsLoopback(address)) return true;
        if (address.AddressFamily == AddressFamily.InterNetworkV6) return address.IsIPv6LinkLocal || address.IsIPv6UniqueLocal || address.IsIPv6SiteLocal;
        var b = address.GetAddressBytes();
        return b[0] == 10 || b[0] == 172 && b[1] >> 4 == 1 || b[0] == 192 && b[1] == 168 || b[0] == 169 && b[1] == 254;
    }
}
