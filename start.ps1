param([switch]$NoWait)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Install Docker Desktop and start it before running this script.' }
if (-not (Test-Path -LiteralPath '.env')) {
    $rootPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $appPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $content = "MYSQL_ROOT_PASSWORD=$rootPassword`nDB_PASSWORD=$appPassword`nWEB_PORT=4200`n"
    [System.IO.File]::WriteAllText((Join-Path $PSScriptRoot '.env'), $content, [System.Text.UTF8Encoding]::new($false))
}
if ($NoWait) { & docker compose up --build --detach }
else { & docker compose up --build --detach --wait --wait-timeout 300 }
if ($LASTEXITCODE -ne 0) { throw 'Startup failed. Check Docker Desktop and run docker compose logs.' }
Write-Host 'Open http://127.0.0.1:4200 (or WEB_PORT from .env).'
