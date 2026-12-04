using System.Text.Json.Serialization;
using Efficiency.Api;
using Efficiency.Api.Auth;
using Efficiency.Api.Errors;
using Efficiency.Api.Logging;
using Efficiency.Api.Notifications;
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
builder.Services.AddActivityLog();
builder.Services.AddServices();
builder.Services.AddRealTimeNotifications();
builder.Services.AddJwtAuth(builder.Configuration);
builder.Services.AddInfrastructure(builder.Configuration);
builder.Services.AddLogging(loggingBuilder =>
{
    loggingBuilder.AddConsole();
    loggingBuilder.AddDebug();
});
var app = builder.Build();

// First, so the activity log sees each request's final status, after the exception handler answered.
app.UseMiddleware<ActivityLogMiddleware>();
app.UseExceptionHandler();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi().AllowAnonymous();
}

// Code first: applies EF Core migrations, bootstraps the Owner and seeds demo data.
await SeedData.ApplyAsync(app.Services, app.Configuration);

app.UseAuthentication();
app.UseAuthorization();

app.MapControllers();
app.MapHub<NotificationsHub>(NotificationsHub.Path);

await app.RunAsync();
