using System.Text.Json.Serialization;
using Efficiency.Api.Auth;
using Efficiency.Api.Errors;
using Efficiency.Core;
using Efficiency.Infrastructure;
using Efficiency.Infrastructure.Persistence;

var builder = WebApplication.CreateBuilder(args);

builder.Services
    .AddControllers()
    .AddJsonOptions(options =>
        options.JsonSerializerOptions.Converters.Add(new JsonStringEnumConverter(allowIntegerValues: false)));
builder.Services.AddOpenApi();
builder.Services.AddProblemDetails();
builder.Services.AddExceptionHandler<DomainExceptionHandler>();

builder.Services.AddJwtAuth(builder.Configuration);
builder.Services.AddCore();
builder.Services.AddInfrastructure(builder.Configuration);

var app = builder.Build();

app.UseExceptionHandler();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi().AllowAnonymous();
}

// Code first: applies EF Core migrations, syncs system roles, bootstraps the Admin and seeds demo data.
await SeedData.ApplyAsync(app.Services, app.Configuration);

app.UseAuthentication();
app.UseAuthorization();

app.MapControllers();

await app.RunAsync();
