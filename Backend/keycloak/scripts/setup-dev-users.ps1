<#
 Cree les utilisateurs de test ahmed (ADMIN) et amine (USER) dans le realm weatherwise,
 puis affiche le secret du client de test weatherwise-postman.
 Relancable sans danger. Aucun mot de passe n'est ecrit dans le depot : il est demande.

   .\setup-dev-users.ps1
   .\setup-dev-users.ps1 -UserPassword "MonMotDePasse1!"
#>
param(
  [string]$KeycloakUrl = "http://localhost:8180",
  [string]$Realm = "weatherwise",
  [string]$AdminUser = "admin",
  [string]$AdminPassword = "admin",
  [string]$UserPassword = ""
)
$ErrorActionPreference = "Stop"

if (-not $UserPassword) {
  $secure = Read-Host "Mot de passe des utilisateurs de test (ahmed, amine)" -AsSecureString
  $UserPassword = [System.Net.NetworkCredential]::new("", $secure).Password
}

# 1. Jeton administrateur (realm master)
try {
  $adminToken = (Invoke-RestMethod -Method Post -Uri "$KeycloakUrl/realms/master/protocol/openid-connect/token" `
    -Body @{ grant_type = "password"; client_id = "admin-cli"; username = $AdminUser; password = $AdminPassword }).access_token
} catch {
  Write-Host "Impossible d'obtenir le jeton administrateur : Keycloak est-il demarre ? Identifiants admin corrects ?"
  throw
}
$h = @{ Authorization = "Bearer $adminToken" }
$base = "$KeycloakUrl/admin/realms/$Realm"

function New-DevUser($username, $first, $last, $role) {
  $existing = @(Invoke-RestMethod -Headers $h -Uri "$base/users?username=$username&exact=true" | Where-Object { $_ -and $_.id })
  if ($existing.Count -gt 0) {
    $id = $existing[0].id
    Write-Host "Utilisateur $username deja present."
  } else {
    $body = @{ username = $username; email = "$username@weatherwise.local"; firstName = $first; lastName = $last; enabled = $true; emailVerified = $true } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Headers $h -ContentType "application/json" -Uri "$base/users" -Body $body | Out-Null
    $id = @(Invoke-RestMethod -Headers $h -Uri "$base/users?username=$username&exact=true" | Where-Object { $_ -and $_.id })[0].id
    Write-Host "Utilisateur $username cree."
  }
  $cred = @{ type = "password"; value = $UserPassword; temporary = $false } | ConvertTo-Json
  Invoke-RestMethod -Method Put -Headers $h -ContentType "application/json" -Uri "$base/users/$id/reset-password" -Body $cred | Out-Null
  $roleRep = Invoke-RestMethod -Headers $h -Uri "$base/roles/$role"
  $roleJson = ConvertTo-Json -InputObject @($roleRep) -Depth 5
  Invoke-RestMethod -Method Post -Headers $h -ContentType "application/json" -Uri "$base/users/$id/role-mappings/realm" -Body $roleJson | Out-Null
  Write-Host "  mot de passe defini, role $role attribue."
}

New-DevUser "ahmed" "Ahmed" "Admin" "ADMIN"
New-DevUser "amine" "Amine" "Utilisateur" "USER"

# 2. Secret du client de test
$client = @(Invoke-RestMethod -Headers $h -Uri "$base/clients?clientId=weatherwise-postman")
$secret = (Invoke-RestMethod -Headers $h -Uri "$base/clients/$($client[0].id)/client-secret").value
Write-Host ""
Write-Host "Client de test : weatherwise-postman"
Write-Host "Secret         : $secret   (ne le committez pas)"
