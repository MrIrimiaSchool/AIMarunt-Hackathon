using System.Text.Json.Serialization;
using Efficiency.Api.Errors;
using Efficiency.Domain.Services;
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

builder.Services.AddSingleton(TimeProvider.System);
builder.Services.AddScoped<MemberService>();
builder.Services.AddScoped<TaskService>();
builder.Services.AddInfrastructure();

var app = builder.Build();

app.UseExceptionHandler();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();
}

SeedData.Apply(app.Services);

app.MapControllers();

app.Run();
