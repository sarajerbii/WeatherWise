# Affiche un jeton Keycloak pour tester l'API (Swagger UI, Postman, curl). Pile Docker démarrée, développement local uniquement.
# Exemples (depuis Backend) :
#   .\tools\get-token.ps1              jeton de demo-user  (rôle USER)
#   .\tools\get-token.ps1 -Admin       jeton de demo-admin (rôle ADMIN)
#   .\tools\get-token.ps1 | Set-Clipboard
param([switch]$Admin)
$ErrorActionPreference = "Stop"

# Les mots de passe sont lus dans Backend\.env : rien n'est écrit dans ce script
$config = @{}
Get-Content (Join-Path $PSScriptRoot "../.env") | Where-Object { $_ -match '^\s*([A-Z_]+)=(.*)$' } |
  ForEach-Object { $config[$Matches[1]] = $Matches[2].Trim() }
$port = if ($config.KEYCLOAK_PORT) { $config.KEYCLOAK_PORT } else { "8180" }
$url = "http://localhost:$port"

# Secret du client « gateway », généré par Keycloak
$master = (Invoke-RestMethod -Method Post "$url/realms/master/protocol/openid-connect/token" -Body @{
  grant_type = "password"; client_id = "admin-cli"; username = "admin"; password = $config.KEYCLOAK_ADMIN_PASSWORD }).access_token
$headers = @{ Authorization = "Bearer $master" }
$clients = "$url/admin/realms/weatherwise/clients"
$client = Invoke-RestMethod -Headers $headers "${clients}?clientId=gateway"
$secret = (Invoke-RestMethod -Headers $headers "$clients/$($client[0].id)/client-secret").value

if ($Admin) { $user = "demo-admin"; $password = $config.DEMO_ADMIN_PASSWORD }
else        { $user = "demo-user";  $password = $config.DEMO_USER_PASSWORD }
(Invoke-RestMethod -Method Post "$url/realms/weatherwise/protocol/openid-connect/token" -Body @{
  grant_type = "password"; client_id = "gateway"; client_secret = $secret; username = $user; password = $password }).access_token
