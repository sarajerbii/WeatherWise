from rest_framework.test import APITestCase


class MetricsTests(APITestCase):
    def test_requests_are_counted_by_route(self):
        self.client.get("/api/insights/rules/123")
        res = self.client.get("/actuator/prometheus")
        self.assertEqual(res.status_code, 200)
        self.assertIn("http_server_requests_seconds_count", res.content.decode())
        self.assertNotIn("rules/123", res.content.decode())

    def test_errors_are_problem_details(self):
        body = self.client.get("/api/insights/nope").json()
        self.assertEqual((body["status"], body["title"]), (404, "Not Found"))
        self.assertIn("nope", body["detail"])
