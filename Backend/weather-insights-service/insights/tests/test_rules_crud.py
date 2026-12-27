from rest_framework.test import APITestCase

from insights.models import RecommendationRule

RULE = {
    "name": "Parapluie test",
    "parameter": "PRECIPITATION",
    "operator": "GREATER_THAN",
    "threshold": 60,
    "category": "UMBRELLA",
    "message": "Prenez un parapluie.",
    "active": True,
}


class RuleCrudTests(APITestCase):
    def test_full_crud_cycle(self):
        # CREATE -> 201 avec un id numérique
        created = self.client.post("/api/insights/rules", RULE, format="json")
        self.assertEqual(created.status_code, 201)
        rule_id = created.json()["id"]
        self.assertIsInstance(rule_id, int)
        self.assertEqual(created.json()["name"], "Parapluie test")

        # READ liste et détail
        listing = self.client.get("/api/insights/rules")
        self.assertEqual(listing.status_code, 200)
        self.assertIsInstance(listing.json(), list)  # tableau simple, sans pagination
        self.assertEqual(len(listing.json()), 1)
        detail = self.client.get(f"/api/insights/rules/{rule_id}")
        self.assertEqual(detail.status_code, 200)
        self.assertEqual(detail.json()["threshold"], 60)

        # UPDATE complet (PUT) puis partiel (PATCH)
        put = self.client.put(f"/api/insights/rules/{rule_id}", {**RULE, "threshold": 75, "active": False}, format="json")
        self.assertEqual(put.status_code, 200)
        self.assertEqual(put.json()["threshold"], 75)
        self.assertFalse(put.json()["active"])
        patch = self.client.patch(f"/api/insights/rules/{rule_id}", {"active": True}, format="json")
        self.assertEqual(patch.status_code, 200)
        self.assertTrue(RecommendationRule.objects.get(pk=rule_id).active)

        # DELETE -> 204 puis 404 au format commun
        self.assertEqual(self.client.delete(f"/api/insights/rules/{rule_id}").status_code, 204)
        gone = self.client.get(f"/api/insights/rules/{rule_id}")
        self.assertEqual(gone.status_code, 404)
        self.assertEqual(gone.json()["status"], 404)
        self.assertIn("error", gone.json())
        self.assertEqual(RecommendationRule.objects.count(), 0)

    def test_validation_errors_use_common_format(self):
        bad = self.client.post(
            "/api/insights/rules",
            {**RULE, "parameter": "PRESSURE", "message": "  ", "threshold": "abc"},
            format="json",
        )
        self.assertEqual(bad.status_code, 400)
        body = bad.json()
        self.assertEqual(body["status"], 400)
        self.assertEqual(set(body["errors"]), {"parameter", "message", "threshold"})

    def test_missing_fields_are_rejected(self):
        bad = self.client.post("/api/insights/rules", {"name": "x"}, format="json")
        self.assertEqual(bad.status_code, 400)
        self.assertIn("parameter", bad.json()["errors"])

    def test_duplicate_name_is_rejected(self):
        self.assertEqual(self.client.post("/api/insights/rules", RULE, format="json").status_code, 201)
        dup = self.client.post("/api/insights/rules", RULE, format="json")
        self.assertEqual(dup.status_code, 400)
        self.assertIn("name", dup.json()["errors"])

    def test_unknown_route_returns_json_404(self):
        res = self.client.get("/api/insights/nope")
        self.assertEqual(res.status_code, 404)
        self.assertEqual(res.json()["status"], 404)
