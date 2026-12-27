# Cree (si besoin) un utilisateur de test et affiche son jeton. Developpement local uniquement.
# Exemple :  $token = .\keycloak\get-token.ps1 -Username wissem -Password MonMotDePasse
param(
  [Parameter(Mandatory)][string]$Username,
  [Parameter(Mandatory)][string]$Password,
  [string]$Url = "http://localhost:8180"
)
$ErrorActionPreference = "Stop"

$admin = (Invoke-RestMethod -Method Post "$Url/realms/master/protocol/openid-connect/token" -Body @{
  grant_type = "password"; client_id = "admin-cli"; username = "admin"; password = "admin" }).access_token
$h = @{ Authorization = "Bearer $admin" }
$base = "$Url/admin/realms/weatherwise"

$found = Invoke-RestMethod -Headers $h "$base/users?username=$Username&exact=true"
if (-not $found) {
  # Prenom, nom et email sont requis par Keycloak pour se connecter
  $user = @{ username = $Username; enabled = $true; emailVerified = $true
             firstName = $Username; lastName = "Test"; email = "$Username@weatherwise.local"
             credentials = @(@{ type = "password"; value = $Password; temporary = $false }) }
  Invoke-RestMethod -Method Post -Headers $h "$base/users" -ContentType "application/json" `
    -Body ($user | ConvertTo-Json -Depth 4) | Out-Null
}

$client = Invoke-RestMethod -Headers $h "$base/clients?clientId=gateway"
$secret = (Invoke-RestMethod -Headers $h "$base/clients/$($client[0].id)/client-secret").value

(Invoke-RestMethod -Method Post "$Url/realms/weatherwise/protocol/openid-connect/token" -Body @{
  grant_type = "password"; client_id = "gateway"; client_secret = $secret
  username = $Username; password = $Password }).access_token
