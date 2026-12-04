using FluentValidation;
using Microsoft.Extensions.Options;

namespace Efficiency.Api.Configuration;

public static class OptionsBuilderFluentValidationExtensions
{
    /// <summary>
    /// Validates the options with their FluentValidation <see cref="IValidator{T}"/>, which must be registered in
    /// the service collection as a singleton.
    /// </summary>
    public static OptionsBuilder<TOptions> ValidateFluently<TOptions>(this OptionsBuilder<TOptions> builder)
        where TOptions : class
    {
        builder.Services.AddSingleton<IValidateOptions<TOptions>>(provider =>
            new FluentValidateOptions<TOptions>(builder.Name, provider.GetRequiredService<IValidator<TOptions>>()));
        return builder;
    }
}
