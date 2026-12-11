#!/usr/bin/env bash
# Cree les utilisateurs de test ahmed (ADMIN) et amine (USER) dans le realm weatherwise,
# puis affiche le secret du client de test weatherwise-postman.
# Relancable sans danger. Aucun mot de passe n'est ecrit dans le depot : il est demande ou fourni par USER_PASSWORD.
#
#   ./setup-dev-users.sh
#   USER_PASSWORD='MonMotDePasse1!' ./setup-dev-users.sh
set -euo pipefail

KC_URL="${KC_URL:-http://localhost:8180}"
REALM="${REALM:-weatherwise}"
ADMIN_USER="${KC_ADMIN_USER:-admin}"
ADMIN_PASSWORD="${KC_ADMIN_PASSWORD:-admin}"
USER_PASSWORD="${USER_PASSWORD:-}"

if [ -z "$USER_PASSWORD" ]; then
  read -r -s -p "Mot de passe des utilisateurs de test (ahmed, amine) : " USER_PASSWORD
  echo
fi

json() { python3 -c "import sys,json; d=json.load(sys.stdin); print($1)"; }

TOKEN=$(curl -sf -X POST "$KC_URL/realms/master/protocol/openid-connect/token" \
  -d grant_type=password -d client_id=admin-cli \
  --data-urlencode "username=$ADMIN_USER" --data-urlencode "password=$ADMIN_PASSWORD" | json 'd["access_token"]') \
  || { echo "Impossible d'obtenir le jeton administrateur : Keycloak demarre ? identifiants admin corrects ?"; exit 1; }

BASE="$KC_URL/admin/realms/$REALM"
api() { curl -sf -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" "$@"; }

create_user() {
  local username="$1" first="$2" last="$3" role="$4" id
  id=$(api "$BASE/users?username=$username&exact=true" | json 'd[0]["id"] if d else ""')
  if [ -z "$id" ]; then
    api -X POST "$BASE/users" -d "{\"username\":\"$username\",\"email\":\"$username@weatherwise.local\",\"firstName\":\"$first\",\"lastName\":\"$last\",\"enabled\":true,\"emailVerified\":true}" >/dev/null
    id=$(api "$BASE/users?username=$username&exact=true" | json 'd[0]["id"]')
    echo "Utilisateur $username cree."
  else
    echo "Utilisateur $username deja present."
  fi
  PASSWORD_JSON=$(USER_PASSWORD="$USER_PASSWORD" python3 -c 'import json,os; print(json.dumps({"type":"password","value":os.environ["USER_PASSWORD"],"temporary":False}))')
  api -X PUT "$BASE/users/$id/reset-password" -d "$PASSWORD_JSON" >/dev/null
  role_rep=$(api "$BASE/roles/$role")
  api -X POST "$BASE/users/$id/role-mappings/realm" -d "[$role_rep]" >/dev/null
  echo "  mot de passe defini, role $role attribue."
}

create_user ahmed Ahmed Admin ADMIN
create_user amine Amine Utilisateur USER

client_id=$(api "$BASE/clients?clientId=weatherwise-postman" | json 'd[0]["id"]')
secret=$(api "$BASE/clients/$client_id/client-secret" | json 'd["value"]')
echo
echo "Client de test : weatherwise-postman"
echo "Secret         : $secret   (ne le committez pas)"
