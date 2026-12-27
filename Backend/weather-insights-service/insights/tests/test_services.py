from django.test import TestCase, override_settings
from rest_framework.test import APITestCase

from insights import services
from insights.models import Recommendation, RecommendationRule
from insights.services import WeatherMetrics


class ComfortTests(TestCase):
    def test_mild_weather_is_unchanged(self):
        self.assertEqual(services.feels_like(20, 50, 5), 20.0)

    def test_wind_chill(self):
        # 0 °C et 20 km/h : 13,12 - 11,37 * 20^0,16 = -5,2 °C (Environnement Canada)
        self.assertAlmostEqual(services.feels_like(0, 60, 20), -5.2, places=1)

    def test_heat_index(self):
        # 35 °C (95 °F) à 60 % : environ 45 °C (tableau du NOAA : 113 °F)
        self.assertAlmostEqual(services.feels_like(35, 60, 5), 45.0, delta=1.0)

    def test_labels(self):
        self.assertEqual(services.comfort_label(20), "Confortable")
        self.assertEqual(services.comfort_label(-20), "Froid extrême")
        self.assertEqual(services.comfort_label(45), "Chaleur extrême")


class RiskTests(TestCase):
    def test_low(self):
        self.assertEqual(services.assess_risk(WeatherMetrics(20, 50, 10)), ("LOW", []))

    def test_moderate_for_strong_wind(self):
        level, reasons = services.assess_risk(WeatherMetrics(20, 50, 60))
        self.assertEqual(level, "MODERATE")
        self.assertTrue(any("Vent fort" in r for r in reasons))

    def test_high_for_heat_and_storm(self):
        level, reasons = services.assess_risk(WeatherMetrics(38, 70, 90, precipitation_amount=35))
        self.assertEqual(level, "HIGH")
        self.assertGreaterEqual(len(reasons), 3)

    def test_probability_alone_is_moderate(self):
        self.assertEqual(services.assess_risk(WeatherMetrics(20, 50, 10, precipitation_probability=80))[0], "MODERATE")


class ApiTests(APITestCase):
    def setUp(self):
        from django.core.management import call_command

        call_command("seed_rules", verbosity=0)

    def test_comfort_endpoint(self):
        res = self.client.post("/api/insights/comfort", {"temperature": 20, "humidity": 50, "windSpeed": 5}, format="json")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json(), {"comfortIndex": 20.0, "label": "Confortable"})

    def test_risk_endpoint(self):
        res = self.client.post("/api/insights/risk", {"temperature": 20, "humidity": 50, "windSpeed": 60}, format="json")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["riskLevel"], "MODERATE")

    def test_validation(self):
        res = self.client.post("/api/insights/comfort", {"temperature": 500, "humidity": -3}, format="json")
        self.assertEqual(res.status_code, 400)
        self.assertEqual(set(res.json()["errors"]), {"temperature", "humidity", "windSpeed"})

    def test_seed_is_idempotent(self):
        from django.core.management import call_command

        before = RecommendationRule.objects.count()
        call_command("seed_rules", verbosity=0)
        self.assertEqual(RecommendationRule.objects.count(), before)
        self.assertEqual(before, len(services.DEFAULT_RULES))

    def test_analyze_creates_recommendations_from_rules(self):
        payload = {"city": "Tunis", "cityId": 1, "temperature": 36, "humidity": 40, "windSpeed": 10, "precipitationProbability": 80}
        res = self.client.post("/api/insights/analyze", payload, format="json")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        categories = {r["category"] for r in body["recommendations"]}
        self.assertEqual(categories, {"UMBRELLA", "CLOTHING", "HEALTH"})  # pluie probable, chaleur, forte chaleur
        self.assertEqual(Recommendation.objects.filter(city_id=1).count(), 3)
        self.assertIn(body["riskLevel"], {"MODERATE", "HIGH"})
        # lisible ensuite par GET /recommendations?city=
        listed = self.client.get("/api/insights/recommendations?city=Tunis").json()
        self.assertEqual(len(listed), 3)

    def test_analyze_ignores_rules_without_data_and_inactive_rules(self):
        RecommendationRule.objects.filter(name="Forte chaleur").update(active=False)
        payload = {"city": "Tunis", "temperature": 36, "humidity": 40, "windSpeed": 10}  # pas de probabilité de pluie
        body = self.client.post("/api/insights/analyze", payload, format="json").json()
        self.assertEqual({r["category"] for r in body["recommendations"]}, {"CLOTHING"})

    def test_analyze_deduplicates_within_window(self):
        payload = {"cityId": 1, "city": "Tunis", "temperature": 5, "humidity": 50, "windSpeed": 5}
        first = self.client.post("/api/insights/analyze", payload, format="json").json()
        second = self.client.post("/api/insights/analyze", payload, format="json").json()
        self.assertEqual([r["id"] for r in first["recommendations"]], [r["id"] for r in second["recommendations"]])
        self.assertEqual(Recommendation.objects.count(), 1)

    @override_settings(RECOMMENDATION_DEDUP_MINUTES=0)
    def test_dedup_can_be_disabled(self):
        payload = {"cityId": 1, "city": "Tunis", "temperature": 5, "humidity": 50, "windSpeed": 5}
        self.client.post("/api/insights/analyze", payload, format="json")
        self.client.post("/api/insights/analyze", payload, format="json")
        self.assertEqual(Recommendation.objects.count(), 2)

    def test_analyze_requires_a_city(self):
        res = self.client.post("/api/insights/analyze", {"temperature": 20, "humidity": 50, "windSpeed": 5}, format="json")
        self.assertEqual(res.status_code, 400)

    def test_health(self):
        res = self.client.get("/health")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["status"], "UP")
        self.assertEqual(self.client.get("/actuator/health").status_code, 200)
