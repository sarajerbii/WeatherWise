import json

from django.test import TestCase
from rest_framework.test import APITestCase

from insights.models import TripEnvironmentalInsight
from insights.trip_events import InvalidTripEvent, compute_risk, process_trip_event


def event(**over):
    base = {"eventType": "TripEnvironmentalDataUpdated", "tripId": 7, "city": "Hammamet", "aqi": 155,
            "category": "Unhealthy", "riskLevel": "MODERATE", "timestamp": "2026-12-26T10:30:00"}
    base.update(over)
    return base


class ComputeRiskTests(TestCase):
    def test_levels(self):
        self.assertEqual(compute_risk(40, "LOW")[0], "LOW")
        self.assertEqual(compute_risk(120, "LOW")[0], "MODERATE")
        self.assertEqual(compute_risk(180, "LOW")[0], "HIGH")

    def test_source_risk_can_raise_level(self):
        self.assertEqual(compute_risk(40, "HIGH")[0], "HIGH")


class ProcessTripEventTests(TestCase):
    def test_valid_event_is_saved_with_computed_result(self):
        obj, created = process_trip_event(event())
        self.assertTrue(created)
        self.assertEqual((obj.trip_id, obj.city_name, obj.aqi, obj.risk_level), (7, "Hammamet", 155, "HIGH"))
        self.assertTrue(obj.health_advice)

    def test_duplicate_is_ignored(self):
        process_trip_event(event())
        _, created = process_trip_event(event())
        self.assertFalse(created)
        self.assertEqual(TripEnvironmentalInsight.objects.count(), 1)

    def test_different_timestamp_creates_new_row(self):
        process_trip_event(event())
        process_trip_event(event(timestamp="2026-12-26T11:30:00"))
        self.assertEqual(TripEnvironmentalInsight.objects.count(), 2)

    def test_invalid_events_rejected(self):
        for bad in (event(eventType="Other"), event(tripId="x"), event(city=" "), event(aqi=9999),
                    event(aqi=True), event(riskLevel="EXTREME"), event(timestamp="nope"), [1, 2], "x"):
            with self.subTest(bad=bad), self.assertRaises(InvalidTripEvent):
                process_trip_event(bad)
        self.assertEqual(TripEnvironmentalInsight.objects.count(), 0)


class TripEnvironmentEndpointTests(APITestCase):
    def test_list_and_filter(self):
        process_trip_event(event())
        process_trip_event(event(tripId=8, city="Paris", aqi=30, riskLevel="LOW"))
        r = self.client.get("/api/insights/trip-environment?tripId=8")
        self.assertEqual(r.status_code, 200)
        data = json.loads(r.content)
        self.assertEqual([d["city_name"] for d in data], ["Paris"])
        self.assertEqual(len(self.client.get("/api/insights/trip-environment").json()), 2)

    def test_trip_id_invalide_renvoie_400(self):
        self.assertEqual(self.client.get("/api/insights/trip-environment?tripId=abc").status_code, 400)
