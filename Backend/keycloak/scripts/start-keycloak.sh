#!/usr/bin/env bash
# Equivalent Linux / macOS de start-keycloak.bat.
#   KEYCLOAK_HOME=/opt/keycloak-26.7.5 ./start-keycloak.sh
set -euo pipefail
: "${KEYCLOAK_HOME:?Definissez KEYCLOAK_HOME (dossier de Keycloak decompresse)}"
export KC_BOOTSTRAP_ADMIN_USERNAME="${KC_BOOTSTRAP_ADMIN_USERNAME:-admin}"
export KC_BOOTSTRAP_ADMIN_PASSWORD="${KC_BOOTSTRAP_ADMIN_PASSWORD:-admin}"
mkdir -p "$KEYCLOAK_HOME/data/import"
cp "$(dirname "$0")/../weatherwise-realm.json" "$KEYCLOAK_HOME/data/import/weatherwise-realm.json"
exec "$KEYCLOAK_HOME/bin/kc.sh" start-dev --http-port=8180 --hostname=http://localhost:8180 --import-realm
