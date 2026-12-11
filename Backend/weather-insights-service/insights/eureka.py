"""
Enregistrement du service dans Eureka (le service est un « Eureka client », comme les microservices Spring).

L'enregistrement se fait dans un thread d'arrière-plan : le démarrage de Django n'attend jamais Eureka.
Tant que le serveur est injoignable, un seul avertissement clair est journalisé et on réessaie ;
une fois joignable, `py_eureka_client` enregistre l'instance puis envoie un heartbeat toutes les 30 s.
Le service apparaît alors sous le nom WEATHER-INSIGHTS-SERVICE, avec le vipAddress `weather-insights-service`,
ce qui permet à la passerelle d'utiliser `lb://weather-insights-service`.
"""
import atexit
import logging
import threading
import time
import urllib.error
import urllib.request

from django.conf import settings

logger = logging.getLogger(__name__)

_lock = threading.Lock()
_started = False


def build_init_kwargs() -> dict:
    """Paramètres passés à `py_eureka_client.eureka_client.init` (reproduisent ceux d'un client Spring)."""
    host = settings.EUREKA_INSTANCE_HOST
    port = settings.SERVICE_PORT
    name = settings.SERVICE_NAME
    base = f"http://{host}:{port}"
    return {
        "eureka_server": settings.EUREKA_SERVER,
        "app_name": name,
        "instance_id": f"{host}:{name}:{port}",
        "instance_host": host,
        "instance_ip": settings.EUREKA_INSTANCE_IP,
        "instance_port": port,
        "home_page_url": f"{base}/",
        "status_page_url": f"{base}/health",
        "health_check_url": f"{base}/health",
        "vip_adr": name,
        "should_register": True,
        "should_discover": False,  # ce service ne rappelle aucun autre service : pas besoin du registre
        "renewal_interval_in_secs": 30,
        "duration_in_secs": 90,
        "metadata": {"language": "python", "framework": "django"},
    }


def eureka_reachable(timeout: float = 3.0) -> bool:
    """`True` si le serveur Eureka répond (même par une erreur HTTP)."""
    url = settings.EUREKA_SERVER.rstrip("/") + "/apps"
    try:
        request = urllib.request.Request(url, headers={"Accept": "application/json"})
        with urllib.request.urlopen(request, timeout=timeout):
            return True
    except urllib.error.HTTPError:
        return True
    except Exception:  # connexion refusée, délai dépassé, DNS…
        return False


def start_registration() -> None:
    """Lance (une seule fois par processus) l'enregistrement en arrière-plan."""
    global _started
    with _lock:
        if _started:
            return
        _started = True
    threading.Thread(target=_register_when_available, name="eureka-registration", daemon=True).start()


def _register_when_available() -> None:
    delay = max(1, settings.EUREKA_RETRY_SECONDS)
    attempts = 0
    while True:
        if eureka_reachable():
            try:
                import py_eureka_client.eureka_client as eureka_client

                eureka_client.init(**build_init_kwargs())
                atexit.register(stop)
                logger.info(
                    "Enregistré dans Eureka (%s) sous le nom %s sur le port %s",
                    settings.EUREKA_SERVER,
                    settings.SERVICE_NAME,
                    settings.SERVICE_PORT,
                )
                return
            except Exception as exc:  # noqa: BLE001 - on réessaie plus tard, sans jamais faire tomber le service
                logger.warning("Enregistrement Eureka impossible (%s) : nouvel essai dans %s s.", exc, delay)
        else:
            attempts += 1
            if attempts == 1 or attempts % 10 == 0:
                logger.warning(
                    "Serveur Eureka injoignable (%s) : nouvel essai toutes les %s s.", settings.EUREKA_SERVER, delay
                )
        time.sleep(delay)


def stop() -> None:
    """Désenregistre l'instance à l'arrêt (meilleur effort)."""
    try:
        import py_eureka_client.eureka_client as eureka_client

        eureka_client.stop()
    except Exception:  # noqa: BLE001
        pass
