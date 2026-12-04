namespace Efficiency.Domain.Contracts;

public sealed record HashedPassword(byte[] Hash, byte[] Salt);

public interface IPasswordHasher
{
    HashedPassword Hash(string password);

    bool Verify(string password, byte[] hash, byte[] salt);
}
