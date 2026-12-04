using Efficiency.Domain.Logging;

namespace Efficiency.Api.Logging;

/// <summary>Writes the server's start and stop to the activity log.</summary>
public sealed class ServerLifetimeActivityLogger(
    ICustomLogger activityLog,
    IHostApplicationLifetime lifetime,
    IHostEnvironment environment) : IHostedService
{
    private readonly ICustomLogger _activityLog = activityLog;
    private readonly IHostApplicationLifetime _lifetime = lifetime;
    private readonly IHostEnvironment _environment = environment;

    public Task StartAsync(CancellationToken cancellationToken)
    {
        _lifetime.ApplicationStarted.Register(() => _activityLog.Log(ActivityLogEntry.Server(
            "ServerStarted", $"{_environment.ApplicationName} started in the {_environment.EnvironmentName} environment.")));
        _lifetime.ApplicationStopping.Register(() => _activityLog.Log(ActivityLogEntry.Server(
            "ServerStopping", $"{_environment.ApplicationName} is shutting down.")));
        return Task.CompletedTask;
    }

    public Task StopAsync(CancellationToken cancellationToken) => Task.CompletedTask;
}
