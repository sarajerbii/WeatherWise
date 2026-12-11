#!/usr/bin/env bash
# Obtient un jeton d'acces pour un utilisateur de test et affiche ses roles.
#
#   ./get-token.sh ahmed
#   CLIENT_SECRET=... PASSWORD=... ./get-token.sh amine
set -euo pipefail

USERNAME="${1:?Usage : ./get-token.sh <utilisateur>}"
KC_URL="${KC_URL:-http://localhost:8180}"
REALM="${REALM:-weatherwise}"
CLIENT_ID="${CLIENT_ID:-weatherwise-postman}"
PASSWORD="${PASSWORD:-}"
CLIENT_SECRET="${CLIENT_SECRET:-}"

[ -n "$PASSWORD" ] || { read -r -s -p "Mot de passe de $USERNAME : " PASSWORD; echo; }
[ -n "$CLIENT_SECRET" ] || read -r -p "Secret du client $CLIENT_ID : " CLIENT_SECRET

RESPONSE=$(curl -s -X POST "$KC_URL/realms/$REALM/protocol/openid-connect/token" \
  -d grant_type=password -d "client_id=$CLIENT_ID" \
  --data-urlencode "client_secret=$CLIENT_SECRET" \
  --data-urlencode "username=$USERNAME" --data-urlencode "password=$PASSWORD")

RESPONSE="$RESPONSE" python3 - <<'PY'
import base64, json, os, sys
r = json.loads(os.environ["RESPONSE"])
if "access_token" not in r:
    sys.exit("Echec : " + r.get("error_description", r.get("error", "reponse inattendue")))
token = r["access_token"]
payload = token.split(".")[1]
claims = json.loads(base64.urlsafe_b64decode(payload + "=" * (-len(payload) % 4)))
print("Utilisateur :", claims.get("preferred_username"))
print("Roles       :", ", ".join(claims.get("realm_access", {}).get("roles", [])))
print("Emetteur    :", claims.get("iss"))
print("Expire dans :", r.get("expires_in"), "s")
print()
print(token)
PY
