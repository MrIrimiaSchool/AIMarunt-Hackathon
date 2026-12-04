# One-time setup of the local PostgreSQL 17 for development, when the "postgres" password is unknown.
# Run from an ADMINISTRATOR PowerShell:
#   powershell -ExecutionPolicy Bypass -File "db\setup-local-postgres.ps1"
#
# What it does:
#   1. Backs up pg_hba.conf.
#   2. Temporarily trusts connections from localhost only (127.0.0.1 and ::1) and restarts the service.
#   3. Creates/updates the login efficiency / efficiency with CREATEDB (db\create-local-user.sql).
#   4. Restores the original pg_hba.conf and restarts the service again - always, even if step 3 fails.
# The API then creates the "efficiency" database and its tables itself on first start.

$ErrorActionPreference = 'Stop'

$pgRoot  = 'C:\Program Files\PostgreSQL\17'
$hbaPath = Join-Path $pgRoot 'data\pg_hba.conf'
$backup  = "$hbaPath.bak-$(Get-Date -Format 'yyyyMMddHHmmss')"
$psql    = Join-Path $pgRoot 'bin\psql.exe'
$sql     = Join-Path $PSScriptRoot 'create-local-user.sql'
$service = 'postgresql-x64-17'

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).
    IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $isAdmin) { throw 'Run this script from an Administrator PowerShell.' }

Copy-Item $hbaPath $backup
Write-Host "Backed up pg_hba.conf to $backup"

try {
    # Keep the file's original encoding and line endings; only the two localhost "host all all" lines change.
    $original = [IO.File]::ReadAllText($hbaPath)
    $trusted = [regex]::Replace(
        $original,
        '(?m)^(host\s+all\s+all\s+(?:127\.0\.0\.1/32|::1/128)\s+)\S+',
        '${1}trust')
    [IO.File]::WriteAllText($hbaPath, $trusted)

    Restart-Service $service
    Start-Sleep -Seconds 3

    & $psql -h localhost -U postgres -d postgres -v ON_ERROR_STOP=1 -f $sql
    if ($LASTEXITCODE -ne 0) { throw "psql failed with exit code $LASTEXITCODE" }
    Write-Host "Login 'efficiency' is ready." -ForegroundColor Green
}
finally {
    Copy-Item $backup $hbaPath -Force
    Restart-Service $service
    Write-Host 'Restored the original pg_hba.conf and restarted PostgreSQL.'
}
