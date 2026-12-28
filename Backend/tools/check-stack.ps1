# Vérifie la pile démarrée comme pendant la soutenance : Eureka, Swagger via la Gateway, 401, 200 et 403.
# Usage (depuis Backend) : .\tools\check-stack.ps1
$ErrorActionPreference = "Stop"
$ports = @{}
Get-Content (Join-Path $PSScriptRoot "../.env") | Where-Object { $_ -match '^\s*(\w+_PORT)=(\d+)' } |
  ForEach-Object { $ports[$Matches[1]] = $Matches[2] }
$gateway = "http://localhost:" + $(if ($ports.GATEWAY_PORT) { $ports.GATEWAY_PORT } else { "8088" })
$eureka = "http://localhost:" + $(if ($ports.EUREKA_PORT) { $ports.EUREKA_PORT } else { "8761" })
$script:failures = 0

function Get-Status($Url, $Token, $Method = "GET", $Body) {
  $request = @{ Uri = $Url; Method = $Method; UseBasicParsing = $true; TimeoutSec = 20; Headers = @{} }
  if ($Token) { $request.Headers.Authorization = "Bearer $Token" }
  if ($Body) { $request.Body = $Body; $request.ContentType = "application/json" }
  try { [int](Invoke-WebRequest @request).StatusCode }
  catch { if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 } }
}
function Test-Code($Name, $Expected, $Actual) {
  if ($Actual -eq $Expected) { Write-Host "OK     $Expected  $Name" -ForegroundColor Green }
  else { Write-Host "ECHEC  attendu $Expected, reçu $Actual  $Name" -ForegroundColor Red; $script:failures++ }
}

$services = [ordered]@{
  "weather-data-service" = "/api/weather/observations?cityId=1"; "air-quality-service" = "/api/air-quality"
  "weather-alert-service" = "/api/alerts"; "city-favorites-service" = "/api/cities"
  "user-preferences-service" = "/api/preferences/me"; "trip-planner-service" = "/api/trips"
  "weather-insights-service" = "/api/insights/recommendations" }

$user = & "$PSScriptRoot/get-token.ps1"
$admin = & "$PSScriptRoot/get-token.ps1" -Admin

Write-Host "`nEnregistrement dans Eureka"
foreach ($name in $services.Keys) { Test-Code $name 200 (Get-Status "$eureka/eureka/apps/$name") }
Write-Host "`nDocumentation OpenAPI via la Gateway"
foreach ($name in $services.Keys) { Test-Code $name 200 (Get-Status "$gateway/docs/$name/v3/api-docs") }
Test-Code "Swagger UI commun" 200 (Get-Status "$gateway/swagger-ui.html")
Write-Host "`nSans jeton"
foreach ($path in $services.Values) { Test-Code $path 401 (Get-Status "$gateway$path") }
Write-Host "`nAvec le rôle USER"
foreach ($path in $services.Values) { Test-Code $path 200 (Get-Status "$gateway$path" $user) }
Write-Host "`nActions réservées au rôle ADMIN"
$measure = '{"cityName":"Tunis","parameter":"TEMPERATURE","value":-80}'
Test-Code "USER  POST /api/alerts/evaluate" 403 (Get-Status "$gateway/api/alerts/evaluate" $user "POST" $measure)
Test-Code "ADMIN POST /api/alerts/evaluate" 200 (Get-Status "$gateway/api/alerts/evaluate" $admin "POST" $measure)
Test-Code "USER  GET  /api/insights/rules" 403 (Get-Status "$gateway/api/insights/rules" $user)
Test-Code "ADMIN GET  /api/insights/rules" 200 (Get-Status "$gateway/api/insights/rules" $admin)

if ($script:failures) { Write-Host "`n$($script:failures) vérification(s) en échec" -ForegroundColor Red; exit 1 }
Write-Host "`nTout est bon" -ForegroundColor Green
