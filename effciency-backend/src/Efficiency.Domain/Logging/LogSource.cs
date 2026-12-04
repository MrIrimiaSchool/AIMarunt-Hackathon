namespace Efficiency.Domain.Logging;

/// <summary>Where an activity happened: in the API itself or in a client app that reported it.</summary>
public enum LogSource
{
    Server = 0,
    UI = 1
}
