"""Documentation OpenAPI (drf-spectacular) : jeton Keycloak, réponses de calcul et format d'erreur commun."""
from drf_spectacular.extensions import OpenApiAuthenticationExtension
from drf_spectacular.utils import OpenApiParameter, OpenApiResponse
from rest_framework import serializers

from .models import RecommendationCategory, RiskLevel
from .serializers import RecommendationSerializer


class KeycloakScheme(OpenApiAuthenticationExtension):
    """Affiche le bouton « Authorize » de Swagger UI pour coller un jeton Keycloak."""

    target_class = "insights.auth.KeycloakJWTAuthentication"
    name = "keycloak"

    def get_security_definition(self, auto_schema):
        return {"type": "http", "scheme": "bearer", "bearerFormat": "JWT", "description": "Jeton d'accès Keycloak (realm weatherwise)."}


class ErrorSerializer(serializers.Serializer):
    """Problem Details (RFC 9457) de WeatherWise : `title`, `status`, `detail`, plus `error`, ou `errors` (champ → message) pour une validation."""

    title = serializers.CharField()
    status = serializers.IntegerField()
    detail = serializers.CharField()
    error = serializers.CharField(required=False)
    errors = serializers.DictField(child=serializers.CharField(), required=False)


class ComfortResponseSerializer(serializers.Serializer):
    comfortIndex = serializers.FloatField(help_text="Température ressentie (°C)")
    label = serializers.CharField()


class RiskResponseSerializer(serializers.Serializer):
    riskLevel = serializers.ChoiceField(choices=RiskLevel.choices)
    reasons = serializers.ListField(child=serializers.CharField())


class AnalyzeResponseSerializer(ComfortResponseSerializer, RiskResponseSerializer):
    recommendations = RecommendationSerializer(many=True)


ERR_400 = {400: OpenApiResponse(ErrorSerializer, "Données invalides")}
ERR_AUTH = {
    401: OpenApiResponse(ErrorSerializer, "Jeton absent, invalide ou expiré"),
    403: OpenApiResponse(ErrorSerializer, "Rôle insuffisant"),
}
ERR_404 = {404: OpenApiResponse(ErrorSerializer, "Ressource introuvable")}

LIMIT = OpenApiParameter("limit", int, description="Nombre maximal de résultats (500 au plus)")
CITY = OpenApiParameter("city", str, description="Nom exact de la ville (sans tenir compte des majuscules)")
RECOMMENDATION_FILTERS = [
    CITY,
    OpenApiParameter("cityId", int),
    OpenApiParameter("category", str, enum=RecommendationCategory.values),
    OpenApiParameter("riskLevel", str, enum=RiskLevel.values),
    LIMIT,
]
TRIP_FILTERS = [OpenApiParameter("tripId", int, description="Identifiant du voyage (Trip-Planner)"), CITY, LIMIT]
