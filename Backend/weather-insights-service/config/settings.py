"""Configuration Django — Weather-Insights-Service (microservice commun de WeatherWise)."""
import os
import sys
from pathlib import Path

from dotenv import load_dotenv

BASE_DIR = Path(__file__).resolve().parent.parent
load_dotenv(BASE_DIR / ".env")


def env(name, default=None):
    return os.environ.get(name, default)


def env_bool(name, default=False):
    return str(os.environ.get(name, str(default))).strip().lower() in ("1", "true", "yes", "on")


def env_int(name, default):
    return int(os.environ.get(name, default))


# --------------------------------------------------------------------------- Django
SECRET_KEY = env("DJANGO_SECRET_KEY", "dev-only-insecure-key-change-me")
DEBUG = env_bool("DJANGO_DEBUG", True)
ALLOWED_HOSTS = [h.strip() for h in env("DJANGO_ALLOWED_HOSTS", "*").split(",") if h.strip()]

INSTALLED_APPS = [
    "django.contrib.admin",
    "django.contrib.auth",
    "django.contrib.contenttypes",
    "django.contrib.sessions",
    "django.contrib.messages",
    "django.contrib.staticfiles",
    "rest_framework",
    "drf_spectacular",
    "drf_spectacular_sidecar",  # fichiers de Swagger UI en local (fonctionne sans Internet)
    "insights",
]

MIDDLEWARE = [
    "insights.metrics.MetricsMiddleware",
    "django.middleware.security.SecurityMiddleware",
    "django.contrib.sessions.middleware.SessionMiddleware",
    "django.middleware.common.CommonMiddleware",
    "django.middleware.csrf.CsrfViewMiddleware",
    "django.contrib.auth.middleware.AuthenticationMiddleware",
    "django.contrib.messages.middleware.MessageMiddleware",
    "django.middleware.clickjacking.XFrameOptionsMiddleware",
]

ROOT_URLCONF = "config.urls"
WSGI_APPLICATION = "config.wsgi.application"
APPEND_SLASH = False  # le front appelle /api/insights/rules, sans barre finale

TEMPLATES = [
    {
        "BACKEND": "django.template.backends.django.DjangoTemplates",
        "DIRS": [],
        "APP_DIRS": True,
        "OPTIONS": {
            "context_processors": [
                "django.template.context_processors.request",
                "django.contrib.auth.context_processors.auth",
                "django.contrib.messages.context_processors.messages",
            ],
        },
    },
]

# --------------------------------------------------------------------------- Base de données
TESTING = len(sys.argv) > 1 and sys.argv[1] == "test"
DB_ENGINE = env("DB_ENGINE", "mysql").lower()

if DB_ENGINE == "sqlite" or (TESTING and not env_bool("TEST_USE_MYSQL", False)):
    DATABASES = {
        "default": {
            "ENGINE": "django.db.backends.sqlite3",
            "NAME": ":memory:" if TESTING else BASE_DIR / "db.sqlite3",
        }
    }
else:
    DATABASES = {
        "default": {
            "ENGINE": "django.db.backends.mysql",
            "NAME": env("DB_NAME", "insights_db"),
            "USER": env("DB_USER", "root"),
            "PASSWORD": env("DB_PASSWORD", "admin"),
            "HOST": env("DB_HOST", "localhost"),
            "PORT": env("DB_PORT", "3306"),
            "OPTIONS": {"charset": "utf8mb4"},
        }
    }

DEFAULT_AUTO_FIELD = "django.db.models.BigAutoField"

AUTH_PASSWORD_VALIDATORS = [
    {"NAME": "django.contrib.auth.password_validation.UserAttributeSimilarityValidator"},
    {"NAME": "django.contrib.auth.password_validation.MinimumLengthValidator"},
    {"NAME": "django.contrib.auth.password_validation.CommonPasswordValidator"},
    {"NAME": "django.contrib.auth.password_validation.NumericPasswordValidator"},
]

LANGUAGE_CODE = "fr"
TIME_ZONE = "UTC"
USE_I18N = True
USE_TZ = True
STATIC_URL = "static/"

# --------------------------------------------------------------------------- API REST
REST_FRAMEWORK = {
    "DEFAULT_RENDERER_CLASSES": ["rest_framework.renderers.JSONRenderer"],
    "DEFAULT_PARSER_CLASSES": ["rest_framework.parsers.JSONParser"],
    "EXCEPTION_HANDLER": "insights.exceptions.api_exception_handler",
    "UNAUTHENTICATED_USER": None,
    "DEFAULT_SCHEMA_CLASS": "drf_spectacular.openapi.AutoSchema",
}

# --------------------------------------------------------------------------- Documentation OpenAPI
SPECTACULAR_SETTINGS = {
    "TITLE": "Weather-Insights-Service",
    "DESCRIPTION": "Indice de confort, niveau de risque et recommandations météo de WeatherWise.",
    "VERSION": "1.0.0",
    "SERVE_INCLUDE_SCHEMA": False,
    "SERVE_PUBLIC": True,
    "SERVE_AUTHENTICATION": [],
    "SERVE_PERMISSIONS": ["rest_framework.permissions.AllowAny"],
    "COMPONENT_SPLIT_REQUEST": True,
    "ENUM_NAME_OVERRIDES": {
        "RiskLevelEnum": "insights.models.RiskLevel",
        "CategoryEnum": "insights.models.RecommendationCategory",
    },
    "SWAGGER_UI_DIST": "SIDECAR",
    "SWAGGER_UI_FAVICON_HREF": "SIDECAR",
    "SWAGGER_UI_SETTINGS": {"persistAuthorization": True},
}

# --------------------------------------------------------------------------- Service et Eureka
SERVICE_NAME = env("SERVICE_NAME", "weather-insights-service")
SERVICE_PORT = env_int("SERVICE_PORT", 8000)

EUREKA_ENABLED = env_bool("EUREKA_ENABLED", True)
EUREKA_SERVER = env("EUREKA_SERVER", "http://localhost:8761/eureka")
EUREKA_INSTANCE_HOST = env("EUREKA_INSTANCE_HOST", "localhost")
EUREKA_INSTANCE_IP = env("EUREKA_INSTANCE_IP", "127.0.0.1")
EUREKA_RETRY_SECONDS = env_int("EUREKA_RETRY_SECONDS", 15)

# --------------------------------------------------------------------------- Keycloak (rapport §3.1)
# Active par défaut. Les tests automatiques l'activent eux-mêmes quand ils vérifient les jetons (test_auth.py).
KEYCLOAK_AUTH_ENABLED = False if TESTING else env_bool("KEYCLOAK_AUTH_ENABLED", True)
KEYCLOAK_ISSUER = env("KEYCLOAK_ISSUER", "http://localhost:8180/realms/weatherwise")
KEYCLOAK_JWKS_URL = env("KEYCLOAK_JWKS_URL", f"{KEYCLOAK_ISSUER}/protocol/openid-connect/certs")

# --------------------------------------------------------------------------- Recommandations
RECOMMENDATION_DEDUP_MINUTES = env_int("RECOMMENDATION_DEDUP_MINUTES", 30)

LOGGING = {
    "version": 1,
    "disable_existing_loggers": False,
    "formatters": {"std": {"format": "%(asctime)s %(levelname)-7s [%(name)s] %(message)s"}},
    "handlers": {"console": {"class": "logging.StreamHandler", "formatter": "std"}},
    "root": {"handlers": ["console"], "level": "INFO"},
}
