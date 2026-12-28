from django.contrib import admin
from django.contrib.staticfiles.urls import staticfiles_urlpatterns
from django.urls import include, path
from drf_spectacular.views import SpectacularAPIView, SpectacularSwaggerView

from insights import metrics, views

urlpatterns = [
    path("api/insights/", include("insights.urls")),
    path("health", views.health),
    path("actuator/health", views.health),  # même chemin que les services Spring (healthcheck Eureka)
    path("actuator/prometheus", metrics.prometheus),
    path("admin/", admin.site.urls),
    # Documentation publique, mêmes chemins que springdoc dans les services Java
    path("v3/api-docs", SpectacularAPIView.as_view(), name="schema"),
    path("swagger-ui/index.html", SpectacularSwaggerView.as_view(url_name="schema"), name="swagger-ui"),
]
urlpatterns += staticfiles_urlpatterns()  # fichiers de Swagger UI avec Gunicorn (seulement si DEBUG)

handler404 = "insights.views.json_not_found"
