from django.contrib import admin

from .models import Recommendation, RecommendationRule


@admin.register(RecommendationRule)
class RecommendationRuleAdmin(admin.ModelAdmin):
    list_display = ("id", "name", "parameter", "operator", "threshold", "category", "active")
    list_filter = ("category", "parameter", "active")
    search_fields = ("name", "message")


@admin.register(Recommendation)
class RecommendationAdmin(admin.ModelAdmin):
    list_display = ("id", "city_name", "city_id", "category", "risk_level", "comfort_index", "generated_at")
    list_filter = ("category", "risk_level")
    search_fields = ("city_name", "message")
