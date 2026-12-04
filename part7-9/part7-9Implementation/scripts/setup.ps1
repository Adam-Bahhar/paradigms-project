$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$target=Join-Path $root '.env'
if(Test-Path -LiteralPath $target){Write-Host '.env already exists. Existing secrets were preserved.';exit 0}
$lines=@('APP_PORT=4300','DEMO_DATA=true','RABBIT_USERNAME=recruitment')
foreach($key in @('MYSQL_ROOT_PASSWORD','RECRUITMENT_DB_PASSWORD','NOTIFICATION_DB_PASSWORD','RABBIT_PASSWORD','INTERNAL_SECRET')){
 $bytes=New-Object byte[] 24
 $rng=[Security.Cryptography.RandomNumberGenerator]::Create();$rng.GetBytes($bytes);$rng.Dispose()
 $lines+=$key+'='+([BitConverter]::ToString($bytes).Replace('-','').ToLowerInvariant())
}
[IO.File]::WriteAllText($target,($lines -join "`n")+"`n",[Text.UTF8Encoding]::new($false))
Write-Host 'Local secrets created. Run docker compose up --build -d --wait.'
