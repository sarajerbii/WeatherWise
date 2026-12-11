"""
Gunicorn = serveur d'application (WSGI) qui exécute Django, l'équivalent de Tomcat pour Spring Boot.
Ce n'est PAS une base de données : la base de ce service est MySQL (`insights_db`), accédée par l'ORM de Django.

`preload_app` charge Django une seule fois dans le processus maître : l'enregistrement dans Eureka
n'a donc lieu qu'une fois, quel que soit le nombre de workers.
"""
import os

bind = os.environ.get("GUNICORN_BIND", "0.0.0.0:8000")
workers = int(os.environ.get("GUNICORN_WORKERS", "2"))
preload_app = True
accesslog = "-"
errorlog = "-"
