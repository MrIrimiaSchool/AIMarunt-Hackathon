using System.ComponentModel.DataAnnotations;
using System.Text;

namespace Efficiency.Api.Auth;

public sealed class JwtOptions
{
    public const string SectionName = "Jwt";

    [Required]
    public string Issuer { get; init; } = string.Empty;

    [Required]
    public string Audience { get; init; } = string.Empty;

    /// <summary>HMAC-SHA256 key, at least 32 bytes. Keep it out of source control outside Development.</summary>
    [Required]
    public string SigningKey { get; init; } = string.Empty;

    [Range(1, 24 * 60)]
    public int ExpiryMinutes { get; init; } = 60;

    public byte[] GetSigningKeyBytes() => Encoding.UTF8.GetBytes(SigningKey);
}
