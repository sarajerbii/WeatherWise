"""Métriques Prometheus : mêmes noms que Micrometer (services Java), pour partager le même tableau Grafana."""
import os
import time

from django.http import HttpResponse
from prometheus_client import CONTENT_TYPE_LATEST, CollectorRegistry, Summary, generate_latest, multiprocess, REGISTRY

REQUESTS = Summary(
    "http_server_requests_seconds", "Durée des requêtes HTTP", ["method", "uri", "status"]
)


class MetricsMiddleware:
    def __init__(self, get_response):
        self.get_response = get_response

    def __call__(self, request):
        start = time.perf_counter()
        response = self.get_response(request)
        match = request.resolver_match
        uri = f"/{match.route}" if match else "UNKNOWN"  # la route, jamais l'URL réelle : peu de séries
        REQUESTS.labels(request.method, uri, response.status_code).observe(time.perf_counter() - start)
        return response


def prometheus(request):
    """Additionne les processus Gunicorn si PROMETHEUS_MULTIPROC_DIR est défini (Docker)."""
    registry = REGISTRY
    if os.environ.get("PROMETHEUS_MULTIPROC_DIR"):
        registry = CollectorRegistry()
        multiprocess.MultiProcessCollector(registry)
    return HttpResponse(generate_latest(registry), content_type=CONTENT_TYPE_LATEST)
