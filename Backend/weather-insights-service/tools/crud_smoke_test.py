"""
Test de bout en bout du CRUD sur un service déjà démarré (sans dépendance : bibliothèque standard uniquement).

    python tools/crud_smoke_test.py                       # http://localhost:8000
    python tools/crud_smoke_test.py http://localhost:8000

Keycloak actif (défaut) : mettre un jeton ADMIN dans la variable d'environnement INSIGHTS_TOKEN.

Crée, lit, modifie et supprime une règle puis une recommandation, vérifie les codes HTTP et le format des erreurs,
puis nettoie ce qu'il a créé. Code de sortie 0 si tout passe.
"""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8000").rstrip("/")
API = f"{BASE}/api/insights"
HEADERS = {"Content-Type": "application/json"}
if os.environ.get("INSIGHTS_TOKEN"):
    HEADERS["Authorization"] = f"Bearer {os.environ['INSIGHTS_TOKEN']}"
failures = 0


def call(method, url, body=None):
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method=method, headers=HEADERS)
    try:
        with urllib.request.urlopen(req, timeout=10) as res:
            raw = res.read().decode("utf-8")
            return res.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            return e.code, json.loads(raw)
        except ValueError:
            return e.code, raw


def check(label, condition, detail=""):
    global failures
    print(f"{'PASS' if condition else 'FAIL'}  {label}" + (f"  — {detail}" if detail else ""))
    if not condition:
        failures += 1


status, body = call("GET", f"{BASE}/health")
check("GET /health → 200 UP", status == 200 and body.get("status") == "UP", str(body))

# ---- Règles
rule = {"name": "Smoke test", "parameter": "TEMPERATURE", "operator": "GREATER_THAN", "threshold": 33,
        "category": "HEALTH", "message": "Test de bout en bout.", "active": True}
status, body = call("POST", f"{API}/rules", rule)
check("POST /rules → 201 avec id", status == 201 and isinstance(body.get("id"), int), str(body))
rid = body.get("id") if isinstance(body, dict) else None

if rid:
    status, body = call("GET", f"{API}/rules/{rid}")
    check("GET /rules/{id} → 200", status == 200 and body["threshold"] == 33)
    status, body = call("GET", f"{API}/rules")
    check("GET /rules → liste contenant la règle", status == 200 and any(r["id"] == rid for r in body))
    status, body = call("PUT", f"{API}/rules/{rid}", {**rule, "threshold": 36})
    check("PUT /rules/{id} → 200 modifiée", status == 200 and body["threshold"] == 36)
    status, body = call("PATCH", f"{API}/rules/{rid}", {"active": False})
    check("PATCH /rules/{id} → 200 désactivée", status == 200 and body["active"] is False)
    status, body = call("POST", f"{API}/rules", {**rule, "parameter": "PRESSURE"})
    check("POST invalide → 400 avec détail du champ", status == 400 and "parameter" in body.get("errors", {}), str(body))
    status, body = call("POST", f"{API}/rules", rule)
    check("POST doublon de nom → 400", status == 400 and "name" in body.get("errors", {}), str(body))
    status, _ = call("DELETE", f"{API}/rules/{rid}")
    check("DELETE /rules/{id} → 204", status == 204)
    status, body = call("GET", f"{API}/rules/{rid}")
    check("GET après suppression → 404", status == 404 and body.get("status") == 404, str(body))

# ---- Recommandations
rec = {"cityId": 2, "cityName": "SmokeTest", "category": "UMBRELLA", "message": "Prenez un parapluie.",
       "comfortIndex": 18.5, "riskLevel": "LOW"}
status, body = call("POST", f"{API}/recommendations", rec)
check("POST /recommendations → 201", status == 201 and isinstance(body.get("id"), int), str(body))
cid = body.get("id") if isinstance(body, dict) else None
if cid:
    status, body = call("GET", f"{API}/recommendations?city=SmokeTest")
    check("GET /recommendations?city= → filtré", status == 200 and any(r["id"] == cid for r in body))
    status, body = call("PUT", f"{API}/recommendations/{cid}", {**rec, "riskLevel": "HIGH"})
    check("PUT /recommendations/{id} → 200", status == 200 and body["riskLevel"] == "HIGH")
    status, _ = call("DELETE", f"{API}/recommendations/{cid}")
    check("DELETE /recommendations/{id} → 204", status == 204)
status, body = call("POST", f"{API}/recommendations", {**rec, "cityId": None, "cityName": ""})
check("POST sans ville → 400", status == 400, str(body))

# ---- Calculs
status, body = call("POST", f"{API}/comfort", {"temperature": 0, "humidity": 60, "windSpeed": 20})
check("POST /comfort → ressenti -5,2 °C", status == 200 and abs(body["comfortIndex"] - (-5.2)) < 0.1, str(body))
status, body = call("POST", f"{API}/risk", {"temperature": 20, "humidity": 50, "windSpeed": 60})
check("POST /risk → MODERATE", status == 200 and body["riskLevel"] == "MODERATE", str(body))

print("\nTOUS LES TESTS PASSENT" if failures == 0 else f"\n{failures} TEST(S) EN ÉCHEC")
sys.exit(1 if failures else 0)
