from rest_framework.test import APITestCase

from insights.models import Recommendation

REC = {
    "cityId": 2,
    "cityName": "Sousse",
    "category": "UMBRELLA",
    "message": "Prenez un parapluie.",
    "comfortIndex": 18.5,
    "riskLevel": "LOW",
}


class RecommendationCrudTests(APITestCase):
    def test_full_crud_cycle(self):
        created = self.client.post("/api/insights/recommendations", REC, format="json")
        self.assertEqual(created.status_code, 201)
        body = created.json()
        self.assertEqual(body["cityId"], 2)
        self.assertEqual(body["cityName"], "Sousse")
        self.assertIn("generatedAt", body)  # horodatage posé par le serveur
        rid = body["id"]

        # la base contient bien la ligne (noms de colonnes en snake_case)
        row = Recommendation.objects.get(pk=rid)
        self.assertEqual(row.city_id, 2)
        self.assertEqual(row.comfort_index, 18.5)
        self.assertEqual(row.risk_level, "LOW")

        self.assertEqual(self.client.get(f"/api/insights/recommendations/{rid}").status_code, 200)

        put = self.client.put(f"/api/insights/recommendations/{rid}", {**REC, "riskLevel": "HIGH", "message": "Restez chez vous."}, format="json")
        self.assertEqual(put.status_code, 200)
        self.assertEqual(Recommendation.objects.get(pk=rid).risk_level, "HIGH")

        patch = self.client.patch(f"/api/insights/recommendations/{rid}", {"comfortIndex": 22.0}, format="json")
        self.assertEqual(patch.status_code, 200)
        self.assertEqual(Recommendation.objects.get(pk=rid).comfort_index, 22.0)

        self.assertEqual(self.client.delete(f"/api/insights/recommendations/{rid}").status_code, 204)
        self.assertEqual(self.client.get(f"/api/insights/recommendations/{rid}").status_code, 404)

    def test_city_is_required(self):
        bad = self.client.post("/api/insights/recommendations", {k: v for k, v in REC.items() if k not in ("cityId", "cityName")}, format="json")
        self.assertEqual(bad.status_code, 400)
        self.assertIn("cityId ou cityName", str(bad.json()))

    def test_invalid_enums_are_rejected(self):
        bad = self.client.post("/api/insights/recommendations", {**REC, "category": "FOOD", "riskLevel": "EXTREME"}, format="json")
        self.assertEqual(bad.status_code, 400)
        self.assertEqual(set(bad.json()["errors"]), {"category", "riskLevel"})

    def test_list_filters(self):
        for city, cid, cat in [("Tunis", 1, "UMBRELLA"), ("Sousse", 2, "CLOTHING"), ("Sousse", 2, "HEALTH")]:
            self.client.post("/api/insights/recommendations", {**REC, "cityName": city, "cityId": cid, "category": cat}, format="json")
        by_name = self.client.get("/api/insights/recommendations?city=sousse").json()  # insensible à la casse
        self.assertEqual(len(by_name), 2)
        by_id = self.client.get("/api/insights/recommendations?cityId=1").json()
        self.assertEqual([r["cityName"] for r in by_id], ["Tunis"])
        by_cat = self.client.get("/api/insights/recommendations?category=health").json()
        self.assertEqual(len(by_cat), 1)
        limited = self.client.get("/api/insights/recommendations?limit=1").json()
        self.assertEqual(len(limited), 1)
        self.assertEqual(self.client.get("/api/insights/recommendations?city=Atlantide").json(), [])
