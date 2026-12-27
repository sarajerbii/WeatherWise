from django.contrib import admin
from django.urls import include, path

from insights import views

urlpatterns = [
    path("api/insights/", include("insights.urls")),
    path("health", views.health),
    path("actuator/health", views.health),  # même chemin que les services Spring (healthcheck Eureka)
    path("admin/", admin.site.urls),
]

handler404 = "insights.views.json_not_found"
