using System.Diagnostics;
using System.Globalization;
using System.IO.Compression;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Xml;
namespace Metro;

/// <summary>Kotlin's ByteArray is an sbyte[] on .NET; the runtime lets both be cast into each other.</summary>
public static class Bytes
{
    internal static byte[] U(sbyte[] b) => (byte[])(object)b;
    internal static sbyte[] S(byte[] b) { var r = new sbyte[b.Length]; Buffer.BlockCopy(b, 0, r, 0, b.Length); return r; }

    public static sbyte[] Read(string path) => S(File.ReadAllBytes(path));
    public static void Write(string path, sbyte[] bytes) => File.WriteAllBytes(path, U(bytes));

    public static sbyte[] Gzip(sbyte[] data)
    {
        using var output = new MemoryStream();
        using (var gzip = new GZipStream(output, CompressionLevel.Optimal, true)) gzip.Write(U(data));
        return S(output.ToArray());
    }

    /// <summary>At most <paramref name="limit"/> bytes. Fails for data that is no gzip or ends too early.</summary>
    public static sbyte[] Gunzip(sbyte[] data, int limit)
    {
        var bytes = U(data);
        if (bytes.Length < 18 || bytes[0] != 0x1f || bytes[1] != 0x8b) throw new InvalidDataException("not in gzip format");
        using var gzip = new GZipStream(new MemoryStream(bytes), CompressionMode.Decompress);
        var result = new byte[limit]; var n = gzip.ReadAtLeast(result, limit, false);
        if (n < limit && (uint)n != BitConverter.ToUInt32(bytes, bytes.Length - 4)) throw new InvalidDataException("gzip finished without exhausting source");
        return S(result[..n]);
    }
}

/// <summary>The same formats as Java's: X.509 for the public key, PKCS #8 for the private one, IV + text + tag for AES-GCM.</summary>
public static class Crypto
{
    static byte[] U(sbyte[] b) => Bytes.U(b);
    static sbyte[] S(byte[] b) => Bytes.S(b);
    public static sbyte[][] NewKeyPair()
    {
        using var ec = ECDiffieHellman.Create(ECCurve.NamedCurves.nistP256);
        return [S(ec.ExportSubjectPublicKeyInfo()), S(ec.ExportPkcs8PrivateKey())];
    }
    public static sbyte[] SharedSecret(sbyte[] privateKey, sbyte[] publicKey)
    {
        using var mine = ECDiffieHellman.Create(); mine.ImportPkcs8PrivateKey(U(privateKey), out _);
        using var peer = ECDiffieHellman.Create(); peer.ImportSubjectPublicKeyInfo(U(publicKey), out _);
        return S(mine.DeriveRawSecretAgreement(peer.PublicKey));
    }
    public static sbyte[] Encrypt(sbyte[] key, sbyte[] text, sbyte[] associated)
    {
        var result = new byte[12 + text.Length + 16]; RandomNumberGenerator.Fill(result.AsSpan(0, 12));
        using var aes = new AesGcm(U(key), 16);
        aes.Encrypt(result.AsSpan(0, 12), U(text), result.AsSpan(12, text.Length), result.AsSpan(12 + text.Length), U(associated));
        return S(result);
    }
    public static sbyte[] Decrypt(sbyte[] key, sbyte[] data, sbyte[] associated)
    {
        var d = U(data); if (d.Length < 28) throw new AuthenticationTagMismatchException();
        var result = new byte[d.Length - 28];
        using var aes = new AesGcm(U(key), 16);
        aes.Decrypt(d.AsSpan(0, 12), d.AsSpan(12, result.Length), d.AsSpan(12 + result.Length), result, U(associated));
        return S(result);
    }
    public static sbyte[] Hmac(sbyte[] key, sbyte[] data) => S(HMACSHA256.HashData(U(key), U(data)));
    public static sbyte[] Sha256(sbyte[] data) => S(SHA256.HashData(U(data)));
    public static sbyte[] Random(int count) => S(RandomNumberGenerator.GetBytes(count));
    public static string Md5Hex(string text) => Convert.ToHexStringLower(MD5.HashData(Encoding.UTF8.GetBytes(text)));
}

public static class Host
{
    static CultureInfo Culture(string tag) => string.IsNullOrEmpty(tag) ? CultureInfo.CurrentCulture : CultureInfo.GetCultureInfo(tag);
    public static string Language => CultureInfo.CurrentUICulture.TwoLetterISOLanguageName;
    public static string LanguageTag => CultureInfo.CurrentUICulture.Name;
    public static string Country { get { try { return new RegionInfo(CultureInfo.CurrentCulture.Name).TwoLetterISORegionName; } catch (ArgumentException) { return ""; } } }
    public static string Countries => string.Join(' ', CultureInfo.GetCultures(CultureTypes.SpecificCultures)
        .Select(c => { try { return new RegionInfo(c.Name).TwoLetterISORegionName; } catch (ArgumentException) { return ""; } }).Where(c => c.Length == 2).Distinct().Order(StringComparer.Ordinal));
    public static string LanguageTags => string.Join(' ', CultureInfo.GetCultures(CultureTypes.AllCultures)
        .SelectMany(c => new[] { c.Name, c.TwoLetterISOLanguageName }).Where(c => c.Length > 1 && c != "iv").Distinct().Order(StringComparer.Ordinal));
    public static string CanonicalTag(string tag) { try { return CultureInfo.GetCultureInfo(tag).Name; } catch (CultureNotFoundException) { return tag; } }

    public static string Number(string tag, long value) => value.ToString("N0", Culture(tag));
    public static string Date(string tag, int year, int month, int day, string format) => new DateTime(year, month, day).ToString(format, Culture(tag));
    public static string Hour(string tag, int hour) => new DateTime(2000, 1, 1, hour, 0, 0).ToString("t", Culture(tag));
    public static int FirstDayOfWeek => (int)CultureInfo.CurrentCulture.DateTimeFormat.FirstDayOfWeek;
    public static string DecimalSeparator => CultureInfo.CurrentCulture.NumberFormat.NumberDecimalSeparator;

    public static string UrlHost(string url) => Uri.TryCreate(url, UriKind.Absolute, out var uri) && uri.Host.Length > 0 ? uri.Host : null;
    public static bool Open(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri) || uri.Scheme is not ("http" or "https")) return false;
        try { using var p = Process.Start(new ProcessStartInfo(url) { UseShellExecute = true }); return true; } catch (Exception) { return false; }
    }
    public static string Addresses => string.Join(' ', NetworkInterface.GetAllNetworkInterfaces()
        .Where(n => n.OperationalStatus == OperationalStatus.Up && n.NetworkInterfaceType != NetworkInterfaceType.Loopback)
        .SelectMany(n => n.GetIPProperties().UnicastAddresses).Where(a => a.Address.AddressFamily == AddressFamily.InterNetwork).Select(a => a.Address.ToString()));

    public static object Field(object owner, string name) => owner.GetType()
        .GetFields(System.Reflection.BindingFlags.Instance | System.Reflection.BindingFlags.NonPublic | System.Reflection.BindingFlags.Public)
        .Single(f => f.Name == name || f.Name == $"<{name}>k__BackingField").GetValue(owner);

    /// <summary>The text of <c>&lt;string name="…"&gt;</c>, without a document type and without external files.</summary>
    public static string PreferenceString(string xml, string name)
    {
        var document = new XmlDocument { XmlResolver = null };
        using (var reader = XmlReader.Create(new StringReader(xml), new XmlReaderSettings { DtdProcessing = DtdProcessing.Ignore, XmlResolver = null })) document.Load(reader);
        foreach (XmlElement e in document.GetElementsByTagName("string")) if (e.GetAttribute("name") == name) return e.InnerText;
        return null;
    }

    /// <summary>Folder for what the app stores: METROLIST_DATA, or the one .NET names.</summary>
    public static string DataDirectory
    {
        get
        {
            var path = Environment.GetEnvironmentVariable("METROLIST_DATA");
            if (string.IsNullOrEmpty(path)) path = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "metrolist-clr");
            Directory.CreateDirectory(path); return path;
        }
    }
}
