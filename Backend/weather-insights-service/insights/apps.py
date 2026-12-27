import os
import sys

from django.apps import AppConfig
from django.conf import settings


def is_server_process() -> bool:
    """`True` seulement pour un vrai serveur (runserver, Gunicorn…), jamais pour migrate, test, shell…"""
    argv = sys.argv
    program = os.path.basename(argv[0]).lower()
    if any(name in program for name in ("gunicorn", "uvicorn", "daphne")):
        return True
    if len(argv) > 1 and argv[1] == "runserver":
        # `runserver` relance un processus fils (RUN_MAIN=true) : on n'enregistre que celui-là.
        return "--noreload" in argv or os.environ.get("RUN_MAIN") == "true"
    return False


class InsightsConfig(AppConfig):
    default_auto_field = "django.db.models.BigAutoField"
    name = "insights"

    def ready(self):
        if settings.EUREKA_ENABLED and is_server_process():
            from . import eureka

            eureka.start_registration()
