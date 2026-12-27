from rest_framework import serializers

from .models import Recommendation, RecommendationRule, TripEnvironmentalInsight


class RecommendationRuleSerializer(serializers.ModelSerializer):
    class Meta:
        model = RecommendationRule
        fields = ["id", "name", "parameter", "operator", "threshold", "category", "message", "active"]
        extra_kwargs = {"name": {"error_messages": {"unique": "Une rÃ¨gle porte dÃ©jÃ  ce nom."}}}

    def validate_name(self, value):
        value = value.strip()
        if not value:
            raise serializers.ValidationError("Le nom est obligatoire.")
        return value

    def validate_message(self, value):
        value = value.strip()
        if not value:
            raise serializers.ValidationError("Le message est obligatoire.")
        return value


class RecommendationSerializer(serializers.ModelSerializer):
    """Noms de champs en camelCase, comme le contrat du front et des autres microservices."""

    cityId = serializers.IntegerField(source="city_id", required=False, allow_null=True, min_value=1)
    cityName = serializers.CharField(source="city_name", required=False, allow_blank=True, max_length=120)
    generatedAt = serializers.DateTimeField(source="generated_at", required=False)
    comfortIndex = serializers.FloatField(source="comfort_index")
    riskLevel = serializers.ChoiceField(source="risk_level", choices=Recommendation._meta.get_field("risk_level").choices)
    ruleId = serializers.PrimaryKeyRelatedField(
        source="rule", queryset=RecommendationRule.objects.all(), required=False, allow_null=True
    )

    class Meta:
        model = Recommendation
        fields = ["id", "cityId", "cityName", "generatedAt", "category", "message", "comfortIndex", "riskLevel", "ruleId"]

    def validate(self, attrs):
        if self.partial:
            return attrs
        if not attrs.get("city_id") and not (attrs.get("city_name") or "").strip():
            raise serializers.ValidationError("cityId ou cityName est obligatoire.")
        return attrs


class WeatherMetricsSerializer(serializers.Serializer):
    """Mesures mÃ©tÃ©o envoyÃ©es dans le corps JSON (le service ne lit aucune autre source)."""

    temperature = serializers.FloatField(min_value=-90, max_value=60)
    humidity = serializers.FloatField(min_value=0, max_value=100)
    windSpeed = serializers.FloatField(min_value=0, max_value=500)
    precipitationProbability = serializers.FloatField(required=False, allow_null=True, min_value=0, max_value=100)
    precipitationAmount = serializers.FloatField(required=False, allow_null=True, min_value=0)


class AnalyzeSerializer(WeatherMetricsSerializer):
    cityId = serializers.IntegerField(required=False, allow_null=True, min_value=1)
    city = serializers.CharField(required=False, allow_blank=True, max_length=120)

    def validate(self, attrs):
        if not attrs.get("cityId") and not (attrs.get("city") or "").strip():
            raise serializers.ValidationError("cityId ou city est obligatoire.")
        return attrs


class TripEnvironmentalInsightSerializer(serializers.ModelSerializer):
    class Meta:
        model = TripEnvironmentalInsight
        fields = ["id", "trip_id", "city_name", "aqi", "aqi_category", "source_risk_level",
                  "event_timestamp", "risk_level", "health_advice", "processed_at"]
        read_only_fields = fields
