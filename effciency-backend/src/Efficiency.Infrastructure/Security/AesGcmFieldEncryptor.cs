using System.Security.Cryptography;
using System.Text;

namespace Efficiency.Infrastructure.Security;

/// <summary>
/// Encrypts individual database values with AES-256-GCM before they are stored, and decrypts them when read.
/// </summary>
/// <remarks>
/// <para>
/// AES-GCM gives confidentiality (the value cannot be read without the key) and integrity (any change to the
/// stored value makes decryption fail) in one operation.
/// </para>
/// <para>
/// Stored format, Base64-encoded: <c>[version: 1 byte][nonce: 12 bytes][ciphertext][tag: 16 bytes]</c>.
/// The nonce is random for every encryption, so the same text never produces the same stored value twice.
/// The column name is passed as associated data: a value copied from one column into another (for example a
/// title pasted into a description) fails the check.
/// </para>
/// </remarks>
public sealed class AesGcmFieldEncryptor
{
    public const string ConfigurationKey = "Encryption:Key";

    private const byte FormatVersion = 1;
    private const int KeySize = 32; // AES-256
    private const int NonceSize = 12;
    private const int TagSize = 16;

    private readonly byte[] _key;

    public AesGcmFieldEncryptor(byte[] key)
    {
        if (key.Length != KeySize)
        {
            throw new ArgumentException($"The encryption key must be {KeySize} bytes (AES-256).", nameof(key));
        }

        _key = key.ToArray();
    }

    /// <summary>Creates the encryptor from the Base64 key stored in configuration (user-secrets in development).</summary>
    public static AesGcmFieldEncryptor FromBase64Key(string? base64Key)
    {
        const string howToFix =
            "Generate one with: dotnet user-secrets set \"" + ConfigurationKey + "\" " +
            "\"$(openssl rand -base64 32)\" --project src/Efficiency.Api";

        if (string.IsNullOrWhiteSpace(base64Key))
        {
            throw new InvalidOperationException($"'{ConfigurationKey}' is not configured. {howToFix}");
        }

        try
        {
            return new AesGcmFieldEncryptor(Convert.FromBase64String(base64Key));
        }
        catch (Exception exception) when (exception is FormatException or ArgumentException)
        {
            throw new InvalidOperationException(
                $"'{ConfigurationKey}' must be {KeySize} random bytes in Base64. {howToFix}", exception);
        }
    }

    public string Encrypt(string plaintext, string column)
    {
        var plain = Encoding.UTF8.GetBytes(plaintext);
        var stored = new byte[1 + NonceSize + plain.Length + TagSize];

        stored[0] = FormatVersion;
        var nonce = stored.AsSpan(1, NonceSize);
        var ciphertext = stored.AsSpan(1 + NonceSize, plain.Length);
        var tag = stored.AsSpan(1 + NonceSize + plain.Length, TagSize);

        RandomNumberGenerator.Fill(nonce);

        using var aes = new AesGcm(_key, TagSize);
        aes.Encrypt(nonce, plain, ciphertext, tag, Encoding.UTF8.GetBytes(column));

        return Convert.ToBase64String(stored);
    }

    /// <exception cref="CryptographicException">
    /// The value is not encrypted, was changed, belongs to another column or was encrypted with another key.
    /// </exception>
    public string Decrypt(string storedValue, string column)
    {
        byte[] stored;
        try
        {
            stored = Convert.FromBase64String(storedValue);
        }
        catch (FormatException exception)
        {
            throw new CryptographicException($"The value in '{column}' is not encrypted.", exception);
        }

        if (stored.Length < 1 + NonceSize + TagSize || stored[0] != FormatVersion)
        {
            throw new CryptographicException($"The value in '{column}' is not in the expected encrypted format.");
        }

        var nonce = stored.AsSpan(1, NonceSize);
        var ciphertext = stored.AsSpan(1 + NonceSize, stored.Length - 1 - NonceSize - TagSize);
        var tag = stored.AsSpan(stored.Length - TagSize, TagSize);
        var plain = new byte[ciphertext.Length];

        // Throws AuthenticationTagMismatchException (a CryptographicException) if anything was altered.
        using var aes = new AesGcm(_key, TagSize);
        aes.Decrypt(nonce, ciphertext, tag, plain, Encoding.UTF8.GetBytes(column));

        return Encoding.UTF8.GetString(plain);
    }
}
