using Efficiency.Domain.Authorization;
using Efficiency.Domain.Enums;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Authorization;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace Efficiency.Api.Auth;

public static class AuthServiceCollectionExtensions
{
    /// <summary>
    /// JWT bearer authentication. Every endpoint requires an authenticated member unless it is marked
    /// <c>[AllowAnonymous]</c>; what a member may do (role hierarchy, groups, delegation) is decided by the
    /// domain services, which answer 403 through <see cref="Domain.Exceptions.ForbiddenException"/>.
    /// </summary>
    public static IServiceCollection AddJwtAuth(this IServiceCollection services, IConfiguration configuration)
    {
        services.AddOptions<JwtOptions>()
            .Bind(configuration.GetSection(JwtOptions.SectionName))
            .ValidateDataAnnotations()
            .Validate(options => options.GetSigningKeyBytes().Length >= 32, "Jwt:SigningKey must be at least 32 bytes.")
            .ValidateOnStart();

        services.AddSingleton<JwtTokenService>();

        services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme).AddJwtBearer();
        services.AddOptions<JwtBearerOptions>(JwtBearerDefaults.AuthenticationScheme)
            .Configure<IOptions<JwtOptions>>((bearer, jwtOptions) =>
            {
                var jwt = jwtOptions.Value;
                bearer.MapInboundClaims = false;
                bearer.TokenValidationParameters = new TokenValidationParameters
                {
                    ValidIssuer = jwt.Issuer,
                    ValidAudience = jwt.Audience,
                    IssuerSigningKey = new SymmetricSecurityKey(jwt.GetSigningKeyBytes()),
                    ValidAlgorithms = [SecurityAlgorithms.HmacSha256],
                    NameClaimType = JwtRegisteredClaimNames.UniqueName,
                    RoleClaimType = AuthClaims.AccessRole,
                    ClockSkew = TimeSpan.FromSeconds(30)
                };
            });

        services.AddAuthorizationBuilder()
            .SetFallbackPolicy(new AuthorizationPolicyBuilder().RequireAuthenticatedUser().Build())
            .AddPolicy(AuthPolicies.Owner, policy => RequireAtLeast(policy, AccessRole.Owner))
            .AddPolicy(AuthPolicies.GroupAdministrator,
                policy => RequireAtLeast(policy, RoleRules.MinGroupAdministratorRole))
            .AddPolicy(AuthPolicies.TaskCreator, policy => RequireAtLeast(policy, RoleRules.MinTaskCreatorRole))
            .AddPolicy(AuthPolicies.TaskDelegator, policy => RequireAtLeast(policy, RoleRules.MinTaskDelegatorRole));

        return services;
    }

    /// <summary>The access role <paramref name="minimum"/> or any role above it.</summary>
    private static void RequireAtLeast(AuthorizationPolicyBuilder policy, AccessRole minimum) =>
        policy.RequireAuthenticatedUser().RequireRole(
            Enum.GetValues<AccessRole>().Where(role => role >= minimum).Select(role => role.ToString()));
}
