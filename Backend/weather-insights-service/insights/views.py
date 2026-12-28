from django.db import connection
from django.http import JsonResponse
from drf_spectacular.utils import extend_schema, extend_schema_view
from rest_framework import status, viewsets
from rest_framework.exceptions import ValidationError
from rest_framework.decorators import api_view, authentication_classes, permission_classes
from rest_framework.response import Response

from . import services
from .exceptions import as_problem
from .auth import IsAdmin, IsUser, KeycloakJWTAuthentication
from .models import Recommendation, RecommendationRule, TripEnvironmentalInsight
from .openapi import (
    ERR_400,
    ERR_404,
    ERR_AUTH,
    RECOMMENDATION_FILTERS,
    TRIP_FILTERS,
    AnalyzeResponseSerializer,
    ComfortResponseSerializer,
    RiskResponseSerializer,
)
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


# ----------------------------------------------------------------------------- CRUD des règles (ADMIN)
def _crud_docs(tag, serializer, read_role, what, filters=None):
    """Descriptions OpenAPI d'un CRUD : rôle requis et codes d'erreur de chaque opération."""
    def doc(summary, role, responses):
        return extend_schema(tags=[tag], summary=f"{summary} ({role})", responses={**responses, **ERR_AUTH})

    return extend_schema_view(
        list=extend_schema(tags=[tag], summary=f"Lister les {what}s ({read_role})", parameters=filters or [],
                           responses={200: serializer(many=True), **ERR_AUTH}),
        retrieve=doc(f"Lire une {what}", read_role, {200: serializer, **ERR_404}),
        create=doc(f"Créer une {what}", "ADMIN", {201: serializer, **ERR_400}),
        update=doc(f"Remplacer une {what}", "ADMIN", {200: serializer, **ERR_400, **ERR_404}),
        partial_update=doc(f"Modifier une {what}", "ADMIN", {200: serializer, **ERR_400, **ERR_404}),
        destroy=doc(f"Supprimer une {what}", "ADMIN", {204: None, **ERR_404}),
    )


@_crud_docs("Règles", RecommendationRuleSerializer, "ADMIN", "règle")
class RecommendationRuleViewSet(viewsets.ModelViewSet):
    """GET/POST /rules, GET/PUT/PATCH/DELETE /rules/{id}."""

    queryset = RecommendationRule.objects.all().order_by("id")
    serializer_class = RecommendationRuleSerializer
    authentication_classes = AUTH
    permission_classes = [IsAdmin]
    pagination_class = None


# ----------------------------------------------------------------------------- CRUD des recommandations
@_crud_docs("Recommandations", RecommendationSerializer, "USER", "recommandation", RECOMMENDATION_FILTERS)
class RecommendationViewSet(viewsets.ModelViewSet):
    """
    GET /recommendations?city=&cityId=&category=&riskLevel=&limit=  · POST · GET/PUT/PATCH/DELETE /recommendations/{id}.
    Lecture : USER ou ADMIN ; écriture : ADMIN.
    """

    queryset = Recommendation.objects.all()
    serializer_class = RecommendationSerializer
    authentication_classes = AUTH
    pagination_class = None

    def get_permissions(self):
        return [IsUser()] if self.request.method in ("GET", "HEAD", "OPTIONS") else [IsAdmin()]

    def get_queryset(self):
        if getattr(self, "swagger_fake_view", False):  # génération de la documentation : pas de requête
            return Recommendation.objects.none()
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
@extend_schema(tags=["Calculs"], summary="Indice de confort (USER)", request=WeatherMetricsSerializer, responses={200: ComfortResponseSerializer, **ERR_400, **ERR_AUTH})
@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def comfort(request):
    """POST /comfort : indice de confort (température ressentie) à partir des mesures."""
    s = WeatherMetricsSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    index = services.comfort_index(_metrics(s.validated_data))
    return Response({"comfortIndex": index, "label": services.comfort_label(index)})


@extend_schema(tags=["Calculs"], summary="Niveau de risque (USER)", request=WeatherMetricsSerializer, responses={200: RiskResponseSerializer, **ERR_400, **ERR_AUTH})
@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def risk(request):
    """POST /risk : niveau de risque (LOW, MODERATE, HIGH) et ses raisons."""
    s = WeatherMetricsSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    level, reasons = services.assess_risk(_metrics(s.validated_data))
    return Response({"riskLevel": level, "reasons": reasons})


@extend_schema(tags=["Calculs"], summary="Confort, risque et recommandations (USER)", request=AnalyzeSerializer, responses={200: AnalyzeResponseSerializer, **ERR_400, **ERR_AUTH})
@api_view(["POST"])
@authentication_classes(AUTH)
@permission_classes([IsUser])
def analyze(request):
    """POST /analyze : confort + risque + recommandations enregistrées pour une ville."""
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


# ----------------------------------------------------------------------------- santé et erreurs
def health(request):
    """Santé du service : utilisée par Eureka (healthCheckUrl) et pour un contrôle manuel."""
    try:
        connection.ensure_connection()
        db = "UP"
    except Exception:  # base injoignable
        db = "DOWN"
    body = {"status": "UP" if db == "UP" else "DOWN", "service": "weather-insights-service", "components": {"db": {"status": db}}}
    return JsonResponse(body, status=200 if db == "UP" else 503)


def json_not_found(request, exception=None):
    return JsonResponse(as_problem({"status": 404, "error": f"Route introuvable : {request.path}"}),
                        status=404, content_type="application/problem+json")


# ----------------------------------------------------------------------------- resultats des evenements RabbitMQ
@extend_schema_view(
    list=extend_schema(tags=["Voyages"], summary="Conseils santé des voyages (USER)", parameters=TRIP_FILTERS,
                       responses={200: TripEnvironmentalInsightSerializer(many=True), **ERR_400, **ERR_AUTH}),
    retrieve=extend_schema(tags=["Voyages"], summary="Lire un conseil santé (USER)",
                           responses={200: TripEnvironmentalInsightSerializer, **ERR_AUTH, **ERR_404}),
)
class TripEnvironmentalInsightViewSet(viewsets.ReadOnlyModelViewSet):
    """GET /trip-environment?tripId=&city=&limit= et /trip-environment/{id} (USER ou ADMIN)."""

    queryset = TripEnvironmentalInsight.objects.all()
    serializer_class = TripEnvironmentalInsightSerializer
    authentication_classes = AUTH
    permission_classes = [IsUser]
    pagination_class = None

    def get_queryset(self):
        if getattr(self, "swagger_fake_view", False):
            return TripEnvironmentalInsight.objects.none()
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
