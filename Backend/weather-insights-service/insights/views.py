from django.db import connection
from django.http import JsonResponse
from rest_framework import status, viewsets
from rest_framework.exceptions import ValidationError
from rest_framework.decorators import api_view, authentication_classes, permission_classes
from rest_framework.response import Response

from . import services
from .auth import IsAdmin, IsUser, KeycloakJWTAuthentication
from .models import Recommendation, RecommendationRule, TripEnvironmentalInsight
from .serializers import (
    AnalyzeSerializer,
    RecommendationRuleSerializer,
    RecommendationSerializer,
    TripEnvironmentalInsightSerializer,
    WeatherMetricsSerializer,
)

AUTH = [KeycloakJWTAuthentication]
MAX_LIMIT = 500


def _metrics(data) -> services.WeatherMetrics:
    return services.WeatherMetrics(
        temperature=data["temperature"],
        humidity=data["humidity"],
        wind_speed=data["windSpeed"],
        precipitation_probability=data.get("precipitationProbability"),
        precipitation_amount=data.get("precipitationAmount"),
    )


# ----------------------------------------------------------------------------- CRUD des rÃ¨gles (ADMIN)
class RecommendationRuleViewSet(viewsets.ModelViewSet):
    """GET/POST /rules, GET/PUT/PATCH/DELETE /rules/{id}."""

    queryset = RecommendationRule.objects.all().order_by("id")
    serializer_class = RecommendationRuleSerializer
    authentication_classes = AUTH
    permission_classes = [IsAdmin]
    pagination_class = None


# ----------------------------------------------------------------------------- CRUD des recommandations
class RecommendationViewSet(viewsets.ModelViewSet):
    """
    GET /recommendations?city=&cityId=&category=&riskLevel=&limit=  Â· POST Â· GET/PUT/PATCH/DELETE /recommendations/{id}.
    Lecture : USER ou ADMIN ; Ã©criture : ADMIN.
    """

    serializer_class = RecommendationSerializer
    authentication_classes = AUTH
    pagination_class = None

    def get_permissions(self):
        return [IsUser()] if self.request.method in ("GET", "HEAD", "OPTIONS") else [IsAdmin()]

    def get_queryset(self):
        qs = Recommendation.objects.select_related("rule").order_by("-generated_at", "-id")
        if self.action != "list":
            return qs
        p = self.request.query_params
        if p.get("city"):
            qs = qs.filter(city_name__iexact=p["city"].strip())
        if p.get("cityId", "").isdigit():
            qs = qs.filter(city_id=int(p["cityId"]))
        if p.get("category"):
            qs = qs.filter(category=p["category"].upper())
        if p.get("riskLevel"):
            qs = qs.filter(risk_level=p["riskLevel"].upper())
        limit = int(p["limit"]) if p.get("limit", "").isdigit() else 100
        return qs[: max(1, min(limit, MAX_LIMIT))]


# ----------------------------------------------------------------------------- calculs
@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def comfort(request):
    """POST /comfort : indice de confort (tempÃ©rature ressentie) Ã  partir des mesures."""
    s = WeatherMetricsSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    index = services.comfort_index(_metrics(s.validated_data))
    return Response({"comfortIndex": index, "label": services.comfort_label(index)})


@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def risk(request):
    """POST /risk : niveau de risque (LOW, MODERATE, HIGH) et ses raisons."""
    s = WeatherMetricsSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    level, reasons = services.assess_risk(_metrics(s.validated_data))
    return Response({"riskLevel": level, "reasons": reasons})


@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def analyze(request):
    """POST /analyze : confort + risque + recommandations enregistrÃ©es pour une ville."""
    s = AnalyzeSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    d = s.validated_data
    metrics = _metrics(d)
    index = services.comfort_index(metrics)
    level, reasons = services.assess_risk(metrics)
    recs = services.generate_recommendations(metrics, d.get("cityId"), (d.get("city") or "").strip())
    return Response(
        {
            "comfortIndex": index,
            "label": services.comfort_label(index),
            "riskLevel": level,
            "reasons": reasons,
            "recommendations": RecommendationSerializer(recs, many=True).data,
        },
        status=status.HTTP_200_OK,
    )


# ----------------------------------------------------------------------------- santÃ© et erreurs
def health(request):
    """SantÃ© du service : utilisÃ©e par Eureka (healthCheckUrl) et pour un contrÃ´le manuel."""
    try:
        connection.ensure_connection()
        db = "UP"
    except Exception:  # base injoignable
        db = "DOWN"
    body = {"status": "UP" if db == "UP" else "DOWN", "service": "weather-insights-service", "components": {"db": {"status": db}}}
    return JsonResponse(body, status=200 if db == "UP" else 503)


def json_not_found(request, exception=None):
    return JsonResponse({"status": 404, "error": f"Route introuvable : {request.path}"}, status=404)


# ----------------------------------------------------------------------------- resultats des evenements RabbitMQ
class TripEnvironmentalInsightViewSet(viewsets.ReadOnlyModelViewSet):
    """GET /trip-environment?tripId=&city=&limit= et /trip-environment/{id} (USER ou ADMIN)."""

    serializer_class = TripEnvironmentalInsightSerializer
    authentication_classes = AUTH
    permission_classes = [IsUser]
    pagination_class = None

    def get_queryset(self):
        qs = TripEnvironmentalInsight.objects.all()
        if self.action == "list":
            p = self.request.query_params
            if "tripId" in p:
                if not p["tripId"].isdigit():
                    raise ValidationError({"tripId": "doit etre un entier positif"})
                qs = qs.filter(trip_id=int(p["tripId"]))
            if p.get("city"):
                qs = qs.filter(city_name__iexact=p["city"])
            limit = p.get("limit", "")
            qs = qs[: min(int(limit), MAX_LIMIT)] if limit.isdigit() and int(limit) > 0 else qs[:MAX_LIMIT]
        return qs
