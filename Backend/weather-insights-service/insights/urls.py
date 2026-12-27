from django.urls import path
from rest_framework.routers import SimpleRouter

from . import views

router = SimpleRouter(trailing_slash=False)  # /rules et /rules/{id}, sans barre finale (contrat du front)
router.register("rules", views.RecommendationRuleViewSet, basename="rule")
router.register("recommendations", views.RecommendationViewSet, basename="recommendation")

router.register("trip-environment", views.TripEnvironmentalInsightViewSet, basename="trip-environment")

urlpatterns = [
    path("comfort", views.comfort),
    path("risk", views.risk),
    path("analyze", views.analyze),
    *router.urls,
]
