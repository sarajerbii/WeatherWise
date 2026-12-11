import time
from types import SimpleNamespace
from unittest import mock

import jwt
from cryptography.hazmat.primitives.asymmetric import rsa
from django.test import override_settings
from rest_framework.test import APITestCase

ISSUER = "http://localhost:8180/realms/weatherwise"
_KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)


def make_token(roles, issuer=ISSUER, exp_in=300):
    claims = {
        "sub": "user-1",
        "preferred_username": "alice",
        "iss": issuer,
        "exp": int(time.time()) + exp_in,
        "realm_access": {"roles": roles},
    }
    return jwt.encode(claims, _KEY, algorithm="RS256", headers={"kid": "test-key"})


def fake_jwks():
    return SimpleNamespace(get_signing_key_from_jwt=lambda token: SimpleNamespace(key=_KEY.public_key()))


@override_settings(KEYCLOAK_AUTH_ENABLED=True, KEYCLOAK_ISSUER=ISSUER)
class KeycloakAuthTests(APITestCase):
    def setUp(self):
        patcher = mock.patch("insights.auth._jwks_client", fake_jwks)
        patcher.start()
        self.addCleanup(patcher.stop)

    def _get(self, url, token=None):
        headers = {"HTTP_AUTHORIZATION": f"Bearer {token}"} if token else {}
        return self.client.get(url, **headers)

    def test_no_token_is_unauthorized(self):
        self.assertEqual(self._get("/api/insights/recommendations").status_code, 401)

    def test_user_can_read_recommendations_but_not_rules(self):
        token = make_token(["USER"])
        self.assertEqual(self._get("/api/insights/recommendations", token).status_code, 200)
        self.assertEqual(self._get("/api/insights/rules", token).status_code, 403)

    def test_user_can_compute_but_not_write(self):
        token = make_token(["USER"])
        ok = self.client.post("/api/insights/comfort", {"temperature": 20, "humidity": 50, "windSpeed": 5}, format="json", HTTP_AUTHORIZATION=f"Bearer {token}")
        self.assertEqual(ok.status_code, 200)
        denied = self.client.post("/api/insights/recommendations", {"cityId": 1, "category": "HEALTH", "message": "x", "comfortIndex": 1, "riskLevel": "LOW"}, format="json", HTTP_AUTHORIZATION=f"Bearer {token}")
        self.assertEqual(denied.status_code, 403)

    def test_admin_can_manage_rules(self):
        token = make_token(["ADMIN"])
        rule = {"name": "R", "parameter": "TEMPERATURE", "operator": "LESS_THAN", "threshold": 5, "category": "CLOTHING", "message": "Froid"}
        created = self.client.post("/api/insights/rules", rule, format="json", HTTP_AUTHORIZATION=f"Bearer {token}")
        self.assertEqual(created.status_code, 201)

    def test_expired_token_is_rejected(self):
        self.assertEqual(self._get("/api/insights/recommendations", make_token(["USER"], exp_in=-10)).status_code, 401)

    def test_wrong_issuer_is_rejected(self):
        self.assertEqual(self._get("/api/insights/recommendations", make_token(["USER"], issuer="http://evil/realms/x")).status_code, 401)

    def test_garbage_token_is_rejected(self):
        self.assertEqual(self._get("/api/insights/recommendations", "not-a-jwt").status_code, 401)

    def test_health_stays_public(self):
        self.assertEqual(self.client.get("/health").status_code, 200)
