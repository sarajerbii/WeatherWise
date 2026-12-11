@echo off
setlocal

rem ------------------------------------------------------------------
rem Demarre Keycloak en mode developpement sur le port 8180 et importe
rem le realm weatherwise (uniquement s'il n'existe pas encore).
rem
rem Prerequis : Keycloak decompresse + variable KEYCLOAK_HOME.
rem   setx KEYCLOAK_HOME "C:\keycloak-26.7.5"     (puis rouvrir le terminal)
rem ------------------------------------------------------------------

if "%KEYCLOAK_HOME%"=="" (
  echo [ERREUR] La variable KEYCLOAK_HOME n'est pas definie.
  echo Exemple : setx KEYCLOAK_HOME "C:\keycloak-26.7.5"   puis rouvrez le terminal.
  exit /b 1
)
if not exist "%KEYCLOAK_HOME%\bin\kc.bat" (
  echo [ERREUR] Fichier introuvable : %KEYCLOAK_HOME%\bin\kc.bat
  exit /b 1
)

rem Compte administrateur de Keycloak : developpement local uniquement.
if "%KC_BOOTSTRAP_ADMIN_USERNAME%"=="" set KC_BOOTSTRAP_ADMIN_USERNAME=admin
if "%KC_BOOTSTRAP_ADMIN_PASSWORD%"=="" set KC_BOOTSTRAP_ADMIN_PASSWORD=admin

if not exist "%KEYCLOAK_HOME%\data\import" mkdir "%KEYCLOAK_HOME%\data\import"
copy /Y "%~dp0..\weatherwise-realm.json" "%KEYCLOAK_HOME%\data\import\weatherwise-realm.json" >nul

echo.
echo Keycloak       : http://localhost:8180
echo Administration : %KC_BOOTSTRAP_ADMIN_USERNAME% / (mot de passe defini par KC_BOOTSTRAP_ADMIN_PASSWORD)
echo Realm          : http://localhost:8180/realms/weatherwise
echo.

rem --hostname fixe l'emetteur (iss) des jetons a http://localhost:8180 quel que soit le nom utilise pour l'appeler.
call "%KEYCLOAK_HOME%\bin\kc.bat" start-dev --http-port=8180 --hostname=http://localhost:8180 --import-realm
