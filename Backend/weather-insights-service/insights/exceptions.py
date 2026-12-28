from http import HTTPStatus

from rest_framework.views import exception_handler


def as_problem(data):
    """Ajoute `title` et `detail` (Problem Details, RFC 9457), comme les services Java ; `error` et `errors` sont conservés."""
    errors = data.get("errors") or {}
    detail = data.get("error") or ", ".join(f"{field} : {message}" for field, message in errors.items())
    return {"title": HTTPStatus(data["status"]).phrase, "detail": detail, **data}


def _flatten(value):
    """Réduit les messages d'erreur DRF (listes, dictionnaires imbriqués) à des chaînes lisibles."""
    if isinstance(value, dict):
        return {k: _flatten(v) for k, v in value.items()}
    if isinstance(value, (list, tuple)):
        return "; ".join(str(_flatten(v)) for v in value)
    return str(value)


def api_exception_handler(exc, context):
    """Format d'erreur commun à WeatherWise : `{status, error}` ou `{status, errors: {champ: message}}`."""
    response = exception_handler(exc, context)
    if response is None:
        return None

    data = response.data
    if response.status_code == 400 and isinstance(data, dict):
        errors = _flatten(data)
        non_field = errors.pop("non_field_errors", None)
        if non_field and not errors:
            response.data = {"status": 400, "error": non_field}
        else:
            if non_field:
                errors["non_field_errors"] = non_field
            response.data = {"status": 400, "errors": errors}
    elif response.status_code == 400:
        response.data = {"status": 400, "error": str(_flatten(data))}
    elif response.status_code == 404:
        response.data = {"status": 404, "error": "Ressource introuvable."}
    else:
        detail = data.get("detail") if isinstance(data, dict) else data
        response.data = {"status": response.status_code, "error": str(detail)}
    response.data = as_problem(response.data)
    response.content_type = "application/problem+json"
    return response
