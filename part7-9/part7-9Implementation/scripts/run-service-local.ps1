param([ValidateSet("recruitment","notification")][string]$Service)
$ErrorActionPreference="Stop"
$root=Split-Path $PSScriptRoot -Parent
$settings=Get-Content (Join-Path $root '.env') | Where-Object {$_ -match '^[A-Z_]+='} | ConvertFrom-StringData
$env:DB_URL="jdbc:mysql://127.0.0.1:13316/$($Service)_q79?connectionTimeZone=UTC"
$env:DB_USERNAME=$Service
$env:DB_PASSWORD=$settings[($Service.ToUpper()+'_DB_PASSWORD')]
$env:RABBIT_USERNAME=$settings.RABBIT_USERNAME
$env:RABBIT_PASSWORD=$settings.RABBIT_PASSWORD
$env:RABBIT_PORT='15682'
$env:INTERNAL_SECRET=$settings.INTERNAL_SECRET
$env:SERVER_PORT=if($Service -eq 'recruitment'){'18080'}else{'18081'}
$env:NOTIFICATION_URL='http://127.0.0.1:18081'
$env:DEMO_DATA='true'
$env:CV_DIRECTORY=Join-Path $env:TEMP 'recruitment-q79-qa-cvs'
Set-Location (Join-Path $root "services/$Service-service")
java -jar "target/$Service-service-1.0.0.jar" *> (Join-Path $root "evidence/$Service-runtime.local.log")
