using FluentValidation;
using Microsoft.Extensions.Options;

namespace Efficiency.Api.Configuration;

/// <summary>
/// Runs the FluentValidation <see cref="IValidator{T}"/> of an options class when the options are built, so that
/// <c>ValidateOnStart</c> stops the app with every broken setting listed.
/// </summary>
public sealed class FluentValidateOptions<TOptions>(string? name, IValidator<TOptions> validator)
    : IValidateOptions<TOptions>
    where TOptions : class
{
    private readonly string? _name = name;
    private readonly IValidator<TOptions> _validator = validator;

    public ValidateOptionsResult Validate(string? name, TOptions options)
    {
        // A null name applies to every named instance of the options.
        if (_name is not null && _name != name)
        {
            return ValidateOptionsResult.Skip;
        }

        ArgumentNullException.ThrowIfNull(options);

        var result = _validator.Validate(options);
        return result.IsValid
            ? ValidateOptionsResult.Success
            : ValidateOptionsResult.Fail(result.Errors.Select(error => error.ErrorMessage));
    }
}
