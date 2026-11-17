param([switch]$Demo,[switch]$Verify,[switch]$UnitTests)
$ErrorActionPreference = 'Stop'
$appRoot = $PSScriptRoot
$configFile = Join-Path $appRoot '.local.env'
if (Test-Path -LiteralPath $configFile) {
    foreach ($line in Get-Content -LiteralPath $configFile) {
        if ($line -match '^([A-Z_]+)=(.*)$') { [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process') }
    }
}
$env:CV_STORAGE_DIR = Join-Path $appRoot 'storage/cvs'
Push-Location (Join-Path $appRoot 'backend')
try {
    if ($Verify) {
        $env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/recruitment_platform_test?connectionTimeZone=UTC'
        & .\mvnw.cmd verify '-Pmysql-it'
    } elseif ($UnitTests) {
        & .\mvnw.cmd test
    } else {
        if ($Demo) { & .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo' }
        else { & .\mvnw.cmd spring-boot:run }
    }
    if ($LASTEXITCODE -ne 0) { throw "Backend command failed with exit code $LASTEXITCODE" }
} finally { Pop-Location }
