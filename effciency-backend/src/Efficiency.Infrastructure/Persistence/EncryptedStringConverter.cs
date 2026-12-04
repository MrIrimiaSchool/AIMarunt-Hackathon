using Efficiency.Infrastructure.Security;
using Microsoft.EntityFrameworkCore.Storage.ValueConversion;

namespace Efficiency.Infrastructure.Persistence;

/// <summary>
/// Tells EF Core to encrypt a string property when saving it and decrypt it when loading it,
/// so the rest of the application only ever sees plain text.
/// </summary>
/// <remarks>
/// Encryption is randomized, so the database cannot filter, sort or search on these columns.
/// </remarks>
internal sealed class EncryptedStringConverter(AesGcmFieldEncryptor encryptor, string column)
    : ValueConverter<string, string>(
        plaintext => encryptor.Encrypt(plaintext, column),
        stored => encryptor.Decrypt(stored, column));
