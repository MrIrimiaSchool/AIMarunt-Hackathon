namespace Efficiency.Api.Contracts.Auth;

public sealed record RegisterRequest(string Name, string Username, string Email, string Password);
