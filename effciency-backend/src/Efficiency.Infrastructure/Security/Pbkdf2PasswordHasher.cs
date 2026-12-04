using System.Security.Cryptography;
using Efficiency.Domain.Contracts;

namespace Efficiency.Infrastructure.Security;

/// <summary>
/// PBKDF2-HMAC-SHA512 password hashing with a unique, cryptographically random 128-byte salt per password.
/// </summary>
public sealed class Pbkdf2PasswordHasher : IPasswordHasher
{
    public const int SaltSize = 128;

    // SHA-512 produces 64 bytes per block; asking PBKDF2 for more only doubles the server's work, not an attacker's.
    public const int HashSize = 64;

    // OWASP recommendation for PBKDF2-HMAC-SHA512.
    public const int Iterations = 210_000;

    private static readonly HashAlgorithmName Algorithm = HashAlgorithmName.SHA512;

    public HashedPassword Hash(string password)
    {
        ArgumentNullException.ThrowIfNull(password);

        var salt = RandomNumberGenerator.GetBytes(SaltSize);
        var hash = Rfc2898DeriveBytes.Pbkdf2(password, salt, Iterations, Algorithm, HashSize);
        return new HashedPassword(hash, salt);
    }

    public bool Verify(string password, byte[] hash, byte[] salt)
    {
        ArgumentNullException.ThrowIfNull(password);
        ArgumentNullException.ThrowIfNull(hash);
        ArgumentNullException.ThrowIfNull(salt);

        var candidate = Rfc2898DeriveBytes.Pbkdf2(password, salt, Iterations, Algorithm, hash.Length);
        return CryptographicOperations.FixedTimeEquals(candidate, hash);
    }
}
