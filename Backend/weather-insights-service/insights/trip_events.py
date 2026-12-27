"""
Traitement de l'evenement TripEnvironmentalDataUpdated (publie par Trip-Planner).

Contrat (JSON) : eventType = "TripEnvironmentalDataUpdated", tripId, city, aqi (0..500), category,
riskLevel (LOW|MODERATE|HIGH), timestamp (ISO-8601). Sans dependance a RabbitMQ : testable seul.
"""
from datetime import datetime
from typing import Any

from django.db import IntegrityError, transaction
from django.utils import timezone

from .models import RiskLevel, TripEnvironmentalInsight

EVENT_TYPE = "TripEnvironmentalDataUpdated"


class InvalidTripEvent(ValueError):
    """Message definitivement invalide : inutile de le rejouer."""


def compute_risk(aqi: int, source_risk: str) -> tuple[str, str]:
    """Niveau de risque environnemental + conseil sante. Pire entre l'AQI et le niveau du Trip-Planner."""
    if aqi <= 50:
        level, advice = RiskLevel.LOW, "Air de bonne qualite : aucune precaution particuliere."
    elif aqi <= 100:
        level, advice = RiskLevel.LOW, "Qualite de l'air acceptable ; personnes tres sensibles : rester attentif."
    elif aqi <= 150:
        level, advice = RiskLevel.MODERATE, "Air mauvais pour les personnes sensibles : limiter l'effort prolonge en exterieur."
    elif aqi <= 200:
        level, advice = RiskLevel.HIGH, "Air mauvais pour tous : reduire les activites en exterieur, masque conseille."
    else:
        level, advice = RiskLevel.HIGH, "Air tres dangereux : eviter toute activite en exterieur."
    order = {RiskLevel.LOW: 0, RiskLevel.MODERATE: 1, RiskLevel.HIGH: 2}
    if order[RiskLevel(source_risk)] > order[level]:
        level = RiskLevel(source_risk)
    return level, advice


def _parse(payload: Any) -> dict:
    if not isinstance(payload, dict):
        raise InvalidTripEvent("le message doit etre un objet JSON")
    if payload.get("eventType") != EVENT_TYPE:
        raise InvalidTripEvent(f"eventType attendu : {EVENT_TYPE}")
    trip_id = payload.get("tripId")
    if isinstance(trip_id, bool) or not isinstance(trip_id, int) or trip_id <= 0:
        raise InvalidTripEvent("tripId invalide")
    city = payload.get("city")
    if not isinstance(city, str) or not city.strip() or len(city) > 120:
        raise InvalidTripEvent("city invalide")
    aqi = payload.get("aqi")
    if isinstance(aqi, bool) or not isinstance(aqi, int) or not 0 <= aqi <= 500:
        raise InvalidTripEvent("aqi invalide (0..500)")
    category = payload.get("category")
    if not isinstance(category, str) or not category.strip() or len(category) > 100:
        raise InvalidTripEvent("category invalide")
    risk = payload.get("riskLevel")
    if risk not in RiskLevel.values:
        raise InvalidTripEvent("riskLevel invalide")
    try:
        ts = datetime.fromisoformat(str(payload.get("timestamp")))
    except ValueError:
        raise InvalidTripEvent("timestamp invalide") from None
    if timezone.is_naive(ts):
        ts = timezone.make_aware(ts)
    return {"trip_id": trip_id, "city": city.strip(), "aqi": aqi, "category": category.strip(),
            "risk": risk, "timestamp": ts}


def process_trip_event(payload: Any) -> tuple[TripEnvironmentalInsight, bool]:
    """Valide, calcule et enregistre. Retourne (insight, cree). cree=False pour un doublon."""
    e = _parse(payload)
    key = f"{e['trip_id']}|{e['city'].lower()}|{e['timestamp'].isoformat()}|{e['aqi']}"
    existing = TripEnvironmentalInsight.objects.filter(event_key=key).first()
    if existing:
        return existing, False
    level, advice = compute_risk(e["aqi"], e["risk"])
    try:
        with transaction.atomic():
            obj = TripEnvironmentalInsight.objects.create(
                trip_id=e["trip_id"], city_name=e["city"], aqi=e["aqi"], aqi_category=e["category"],
                source_risk_level=e["risk"], event_timestamp=e["timestamp"], risk_level=level,
                health_advice=advice, event_key=key,
            )
    except IntegrityError:
        return TripEnvironmentalInsight.objects.get(event_key=key), False
    return obj, True
