from django.test import override_settings
from rest_framework.test import APITestCase


@override_settings(KEYCLOAK_AUTH_ENABLED=True)
class OpenApiTests(APITestCase):
    def test_schema_is_public_and_complete(self):
        res = self.client.get("/v3/api-docs", HTTP_ACCEPT="application/json")
        self.assertEqual(res.status_code, 200)
        paths = res.json()["paths"]
        for route in ("rules", "rules/{id}", "recommendations", "recommendations/{id}", "comfort", "risk", "analyze", "trip-environment"):
            self.assertIn(f"/api/insights/{route}", paths)

    def test_schema_declares_bearer_token(self):
        doc = self.client.get("/v3/api-docs", HTTP_ACCEPT="application/json").json()
        self.assertEqual(doc["components"]["securitySchemes"]["keycloak"]["scheme"], "bearer")
        self.assertIn({"keycloak": []}, doc["paths"]["/api/insights/rules"]["get"]["security"])

    def test_swagger_ui_is_public(self):
        self.assertEqual(self.client.get("/swagger-ui/index.html").status_code, 200)
