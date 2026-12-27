"""
Moteur de recommandations : calculs simples et explicables (rapport §3.2), sans apprentissage automatique.

- indice de confort = température ressentie (°C) : refroidissement éolien par temps froid et venteux,
  indice de chaleur par temps chaud et humide, température mesurée sinon ;
- niveau de risque : faible, modéré ou élevé, avec la liste des raisons ;
- recommandations : règles `RecommendationRule` actives dont la condition est satisfaite.
"""
from dataclasses import dataclass
from datetime import timedelta
from typing import Optional

from django.conf import settings
from django.utils import timezone

from .models import (
    ComparisonOperator,
    Recommendation,
    RecommendationRule,
    RiskLevel,
    WeatherParameter,
)


@dataclass(frozen=True)
class WeatherMetrics:
    temperature: float  # °C
    humidity: float  # %
    wind_speed: float  # km/h
    precipitation_probability: Optional[float] = None  # %
    precipitation_amount: Optional[float] = None  # mm


# ----------------------------------------------------------------------------- indice de confort
def feels_like(temperature: float, humidity: float, wind_speed: float) -> float:
    """Température ressentie en °C."""
    t, h, v = temperature, humidity, wind_speed

    # Refroidissement éolien (formule d'Environnement Canada) : t <= 10 °C et vent > 4,8 km/h
    if t <= 10 and v > 4.8:
        v16 = v**0.16
        return round(13.12 + 0.6215 * t - 11.37 * v16 + 0.3965 * t * v16, 1)

    # Indice de chaleur (régression de Rothfusz, en °F) : t >= 27 °C et humidité >= 40 %
    if t >= 27 and h >= 40:
        tf = t * 9 / 5 + 32
        hi = (
            -42.379
            + 2.04901523 * tf
            + 10.14333127 * h
            - 0.22475541 * tf * h
            - 0.00683783 * tf**2
            - 0.05481717 * h**2
            + 0.00122874 * tf**2 * h
            + 0.00085282 * tf * h**2
            - 0.00000199 * tf**2 * h**2
        )
        return round((hi - 32) * 5 / 9, 1)

    return round(t, 1)


def comfort_label(value: float) -> str:
    if value < -10:
        return "Froid extrême"
    if value < 5:
        return "Froid"
    if value < 15:
        return "Frais"
    if value < 27:
        return "Confortable"
    if value < 32:
        return "Chaud"
    if value < 40:
        return "Très chaud"
    return "Chaleur extrême"


def comfort_index(m: WeatherMetrics) -> float:
    return feels_like(m.temperature, m.humidity, m.wind_speed)


# ----------------------------------------------------------------------------- niveau de risque
def assess_risk(m: WeatherMetrics) -> tuple[str, list[str]]:
    """Retourne (niveau, raisons). Seuils volontairement simples et documentés."""
    ressenti = comfort_index(m)
    high: list[str] = []
    moderate: list[str] = []

    if ressenti >= 38:
        high.append(f"Chaleur dangereuse (ressenti {ressenti} °C)")
    elif ressenti >= 32:
        moderate.append(f"Forte chaleur (ressenti {ressenti} °C)")
    if ressenti <= -10:
        high.append(f"Froid dangereux (ressenti {ressenti} °C)")
    elif ressenti <= 0:
        moderate.append(f"Gel (ressenti {ressenti} °C)")

    if m.wind_speed >= 80:
        high.append(f"Vent très violent ({m.wind_speed} km/h)")
    elif m.wind_speed >= 50:
        moderate.append(f"Vent fort ({m.wind_speed} km/h)")

    if m.precipitation_amount is not None:
        if m.precipitation_amount >= 30:
            high.append(f"Précipitations très abondantes ({m.precipitation_amount} mm)")
        elif m.precipitation_amount >= 10:
            moderate.append(f"Précipitations abondantes ({m.precipitation_amount} mm)")
    if m.precipitation_probability is not None and m.precipitation_probability >= 70:
        moderate.append(f"Pluie très probable ({m.precipitation_probability} %)")

    if high:
        return RiskLevel.HIGH, high + moderate
    if moderate:
        return RiskLevel.MODERATE, moderate
    return RiskLevel.LOW, []


# ----------------------------------------------------------------------------- règles
def metric_value(parameter: str, m: WeatherMetrics) -> Optional[float]:
    """Valeur comparée à une règle ; `PRECIPITATION` = probabilité de pluie en %."""
    return {
        WeatherParameter.TEMPERATURE: m.temperature,
        WeatherParameter.WIND_SPEED: m.wind_speed,
        WeatherParameter.HUMIDITY: m.humidity,
        WeatherParameter.PRECIPITATION: m.precipitation_probability,
    }.get(parameter)


def rule_matches(rule: RecommendationRule, m: WeatherMetrics) -> bool:
    value = metric_value(rule.parameter, m)
    if value is None:
        return False  # donnée absente : la règle ne s'applique pas
    t = rule.threshold
    return {
        ComparisonOperator.GREATER_THAN: value > t,
        ComparisonOperator.GREATER_OR_EQUAL: value >= t,
        ComparisonOperator.LESS_THAN: value < t,
        ComparisonOperator.LESS_OR_EQUAL: value <= t,
    }[rule.operator]


def generate_recommendations(m: WeatherMetrics, city_id: Optional[int], city_name: str) -> list[Recommendation]:
    """Crée (ou réutilise, pendant la fenêtre anti-doublon) une recommandation par règle active satisfaite."""
    index = comfort_index(m)
    risk, _ = assess_risk(m)
    window = timedelta(minutes=settings.RECOMMENDATION_DEDUP_MINUTES)
    since = timezone.now() - window
    result: list[Recommendation] = []

    for rule in RecommendationRule.objects.filter(active=True).order_by("id"):
        if not rule_matches(rule, m):
            continue
        existing = None
        if window.total_seconds() > 0:
            qs = Recommendation.objects.filter(rule=rule, generated_at__gte=since)
            qs = qs.filter(city_id=city_id) if city_id is not None else qs.filter(city_id__isnull=True, city_name__iexact=city_name)
            existing = qs.order_by("-generated_at").first()
        if existing:
            result.append(existing)
            continue
        result.append(
            Recommendation.objects.create(
                city_id=city_id,
                city_name=city_name,
                category=rule.category,
                message=rule.message,
                comfort_index=index,
                risk_level=risk,
                rule=rule,
            )
        )
    return result


DEFAULT_RULES = [
    ("Parapluie si pluie probable", "PRECIPITATION", "GREATER_THAN", 50, "UMBRELLA",
     "Prenez un parapluie : forte probabilité de pluie."),
    ("Vêtements chauds", "TEMPERATURE", "LESS_THAN", 12, "CLOTHING",
     "Il fait froid : prévoyez des vêtements chauds."),
    ("Vêtements légers", "TEMPERATURE", "GREATER_THAN", 30, "CLOTHING",
     "Il fait chaud : portez des vêtements légers et hydratez-vous."),
    ("Forte chaleur", "TEMPERATURE", "GREATER_OR_EQUAL", 35, "HEALTH",
     "Forte chaleur : évitez l'effort physique aux heures les plus chaudes."),
    ("Vent fort", "WIND_SPEED", "GREATER_THAN", 40, "ACTIVITY",
     "Vent fort : évitez les activités exposées en extérieur (vélo, randonnée en crête)."),
    ("Air très humide", "HUMIDITY", "GREATER_THAN", 85, "HEALTH",
     "Air très humide : sensation d'inconfort, aérez et hydratez-vous."),
]
