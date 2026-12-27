from django.db import models
from django.utils import timezone


class WeatherParameter(models.TextChoices):
    TEMPERATURE = "TEMPERATURE", "Température (°C)"
    WIND_SPEED = "WIND_SPEED", "Vitesse du vent (km/h)"
    PRECIPITATION = "PRECIPITATION", "Probabilité de précipitations (%)"
    HUMIDITY = "HUMIDITY", "Humidité (%)"


class ComparisonOperator(models.TextChoices):
    GREATER_THAN = "GREATER_THAN", ">"
    GREATER_OR_EQUAL = "GREATER_OR_EQUAL", ">="
    LESS_THAN = "LESS_THAN", "<"
    LESS_OR_EQUAL = "LESS_OR_EQUAL", "<="


class RecommendationCategory(models.TextChoices):
    CLOTHING = "CLOTHING", "Vêtements"
    UMBRELLA = "UMBRELLA", "Parapluie"
    ACTIVITY = "ACTIVITY", "Activité"
    HEALTH = "HEALTH", "Santé"


class RiskLevel(models.TextChoices):
    LOW = "LOW", "Faible"
    MODERATE = "MODERATE", "Modéré"
    HIGH = "HIGH", "Élevé"


class RecommendationRule(models.Model):
    """Règle de recommandation configurable (rapport §3.2.1 : RecommendationRule)."""

    name = models.CharField(max_length=120, unique=True)
    parameter = models.CharField(max_length=20, choices=WeatherParameter.choices)
    operator = models.CharField(max_length=20, choices=ComparisonOperator.choices)
    threshold = models.FloatField()
    category = models.CharField(max_length=20, choices=RecommendationCategory.choices)
    message = models.CharField(max_length=300)
    active = models.BooleanField(default=True)

    class Meta:
        db_table = "recommendation_rule"
        ordering = ["id"]

    def __str__(self):
        return f"{self.name} ({self.parameter} {self.operator} {self.threshold})"


class Recommendation(models.Model):
    """Recommandation générée pour une ville (rapport §3.2.1 : Recommendation)."""

    # Références logiques vers le City & Favorites-Service : aucune clé étrangère entre bases.
    city_id = models.BigIntegerField(null=True, blank=True, db_index=True)
    city_name = models.CharField(max_length=120, blank=True, default="", db_index=True)
    generated_at = models.DateTimeField(default=timezone.now, db_index=True)
    category = models.CharField(max_length=20, choices=RecommendationCategory.choices)
    message = models.CharField(max_length=300)
    comfort_index = models.FloatField()
    risk_level = models.CharField(max_length=10, choices=RiskLevel.choices)
    rule = models.ForeignKey(
        RecommendationRule, null=True, blank=True, on_delete=models.SET_NULL, related_name="recommendations"
    )

    class Meta:
        db_table = "recommendation"
        ordering = ["-generated_at", "-id"]

    def __str__(self):
        return f"{self.category} · {self.city_name or self.city_id} · {self.generated_at:%Y-%m-%d %H:%M}"


class TripEnvironmentalInsight(models.Model):
    """Resultat du traitement de l'evenement TripEnvironmentalDataUpdated (RabbitMQ, Trip-Planner)."""

    # Reference logique vers le Trip-Planner (pas de cle etrangere entre bases).
    trip_id = models.BigIntegerField(db_index=True)
    city_name = models.CharField(max_length=120, db_index=True)
    aqi = models.IntegerField()
    aqi_category = models.CharField(max_length=100)
    source_risk_level = models.CharField(max_length=10)
    event_timestamp = models.DateTimeField()
    # Calcul Weather-Insights
    risk_level = models.CharField(max_length=10, choices=RiskLevel.choices)
    health_advice = models.CharField(max_length=300)
    # Idempotence : un meme evenement redelivre ne cree qu'une ligne.
    event_key = models.CharField(max_length=300, unique=True)
    processed_at = models.DateTimeField(default=timezone.now)

    class Meta:
        db_table = "trip_environmental_insight"
        ordering = ["-processed_at", "-id"]

    def __str__(self):
        return f"trip {self.trip_id} - {self.city_name} - AQI {self.aqi} - {self.risk_level}"
