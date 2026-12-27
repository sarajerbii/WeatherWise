import threading
from http.server import BaseHTTPRequestHandler, HTTPServer
from unittest import mock

from django.test import SimpleTestCase, override_settings

from insights import eureka
from insights.apps import is_server_process


class _Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Length", "2")
        self.end_headers()
        self.wfile.write(b"{}")

    def log_message(self, *args):
        pass


class EurekaConfigTests(SimpleTestCase):
    @override_settings(
        EUREKA_SERVER="http://eureka:8761/eureka",
        EUREKA_INSTANCE_HOST="insights-host",
        EUREKA_INSTANCE_IP="10.0.0.5",
        SERVICE_NAME="weather-insights-service",
        SERVICE_PORT=8000,
    )
    def test_registration_parameters_match_a_spring_client(self):
        kw = eureka.build_init_kwargs()
        self.assertEqual(kw["eureka_server"], "http://eureka:8761/eureka")
        self.assertEqual(kw["app_name"], "weather-insights-service")
        self.assertEqual(kw["vip_adr"], "weather-insights-service")  # lb://weather-insights-service
        self.assertEqual(kw["instance_id"], "insights-host:weather-insights-service:8000")
        self.assertEqual(kw["instance_port"], 8000)
        self.assertEqual(kw["instance_ip"], "10.0.0.5")
        self.assertEqual(kw["health_check_url"], "http://insights-host:8000/health")
        self.assertTrue(kw["should_register"])
        self.assertFalse(kw["should_discover"])

    def test_reachable_when_server_answers(self):
        server = HTTPServer(("127.0.0.1", 0), _Handler)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        try:
            with override_settings(EUREKA_SERVER=f"http://127.0.0.1:{server.server_port}/eureka"):
                self.assertTrue(eureka.eureka_reachable(timeout=2))
        finally:
            server.shutdown()
            server.server_close()

    def test_unreachable_when_nothing_listens(self):
        with override_settings(EUREKA_SERVER="http://127.0.0.1:9/eureka"):
            self.assertFalse(eureka.eureka_reachable(timeout=1))


class ServerDetectionTests(SimpleTestCase):
    def test_management_commands_never_register(self):
        for argv in (["manage.py", "migrate"], ["manage.py", "test"], ["manage.py", "seed_rules"], ["manage.py", "shell"]):
            with mock.patch("sys.argv", argv):
                self.assertFalse(is_server_process(), argv)

    def test_runserver_registers_only_in_reloader_child(self):
        with mock.patch("sys.argv", ["manage.py", "runserver"]), mock.patch.dict("os.environ", {}, clear=True):
            self.assertFalse(is_server_process())
        with mock.patch("sys.argv", ["manage.py", "runserver"]), mock.patch.dict("os.environ", {"RUN_MAIN": "true"}):
            self.assertTrue(is_server_process())
        with mock.patch("sys.argv", ["manage.py", "runserver", "--noreload"]), mock.patch.dict("os.environ", {}, clear=True):
            self.assertTrue(is_server_process())

    def test_gunicorn_registers(self):
        with mock.patch("sys.argv", ["/usr/bin/gunicorn", "config.wsgi:application"]):
            self.assertTrue(is_server_process())
