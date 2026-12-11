<#
 Obtient un jeton d'acces pour un utilisateur de test, affiche ses roles et copie le jeton
 dans le presse-papiers.

   .\get-token.ps1 -Username ahmed
   $env:TOKEN = (.\get-token.ps1 -Username amine -Quiet)
#>
param(
  [Parameter(Mandatory = $true)][string]$Username,
  [string]$Password = "",
  [string]$ClientSecret = "",
  [string]$KeycloakUrl = "http://localhost:8180",
  [string]$Realm = "weatherwise",
  [string]$ClientId = "weatherwise-postman",
  [switch]$Quiet
)
$ErrorActionPreference = "Stop"

if (-not $Password) {
  $secure = Read-Host "Mot de passe de $Username" -AsSecureString
  $Password = [System.Net.NetworkCredential]::new("", $secure).Password
}
if (-not $ClientSecret) { $ClientSecret = Read-Host "Secret du client $ClientId" }

try {
  $resp = Invoke-RestMethod -Method Post -Uri "$KeycloakUrl/realms/$Realm/protocol/openid-connect/token" `
    -Body @{ grant_type = "password"; client_id = $ClientId; client_secret = $ClientSecret; username = $Username; password = $Password }
} catch {
  Write-Host "Echec de l'obtention du jeton : identifiants ou secret du client incorrects, ou Keycloak arrete."
  throw
}
$token = $resp.access_token

if ($Quiet) { return $token }

$payload = $token.Split(".")[1].Replace("-", "+").Replace("_", "/")
switch ($payload.Length % 4) { 2 { $payload += "==" } 3 { $payload += "=" } }
$claims = [System.Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($payload)) | ConvertFrom-Json
Write-Host "Utilisateur : $($claims.preferred_username)"
Write-Host "Roles       : $($claims.realm_access.roles -join ', ')"
Write-Host "Emetteur    : $($claims.iss)"
Write-Host "Expire dans : $($resp.expires_in) s"
Write-Host ""
Write-Host $token
Set-Clipboard -Value $token
Write-Host ""
Write-Host "(jeton copie dans le presse-papiers)"
