"""
Validation des jetons JWT émis par Keycloak (rapport §3.1) et contrôle des rôles USER / ADMIN.

Désactivée par défaut (`KEYCLOAK_AUTH_ENABLED=false`) pour pouvoir tester le CRUD sans jeton.
"""
import logging
from dataclasses import dataclass, field

import jwt
from django.conf import settings
from rest_framework.authentication import BaseAuthentication
from rest_framework.exceptions import AuthenticationFailed
from rest_framework.permissions import BasePermission

logger = logging.getLogger(__name__)
_jwks_client_instance = None


@dataclass
class KeycloakUser:
    sub: str
    username: str = ""
    roles: list = field(default_factory=list)
    is_authenticated: bool = True

    def has_role(self, role: str) -> bool:
        return role in self.roles


def _jwks_client():
    global _jwks_client_instance
    if _jwks_client_instance is None:
        _jwks_client_instance = jwt.PyJWKClient(settings.KEYCLOAK_JWKS_URL, cache_keys=True)
    return _jwks_client_instance


class KeycloakJWTAuthentication(BaseAuthentication):
    """Vérifie la signature (JWKS), l'expiration et l'émetteur du jeton `Authorization: Bearer`."""

    def authenticate(self, request):
        if not settings.KEYCLOAK_AUTH_ENABLED:
            return None
        header = request.headers.get("Authorization", "")
        if not header.startswith("Bearer "):
            return None
        token = header[7:].strip()
        try:
            signing_key = _jwks_client().get_signing_key_from_jwt(token)
            claims = jwt.decode(
                token,
                signing_key.key,
                algorithms=["RS256"],
                issuer=settings.KEYCLOAK_ISSUER,
                options={"verify_aud": False},  # Keycloak place l'audience dans `azp` pour les clients publics
            )
        except jwt.PyJWTError as exc:
            logger.warning("Jeton refusé : %s", exc)
            raise AuthenticationFailed("Jeton invalide ou expiré.") from exc
        roles = (claims.get("realm_access") or {}).get("roles", [])
        user = KeycloakUser(sub=claims.get("sub", ""), username=claims.get("preferred_username", ""), roles=roles)
        return user, token

    def authenticate_header(self, request):
        return "Bearer"


class HasRole(BasePermission):
    """Exige l'un des rôles de `required_roles` ; sans effet quand Keycloak est désactivé."""

    required_roles: tuple = ()
    message = "Rôle insuffisant pour cette opération."

    def has_permission(self, request, view):
        if not settings.KEYCLOAK_AUTH_ENABLED:
            return True
        user = request.user
        if not getattr(user, "is_authenticated", False):
            return False
        return any(user.has_role(r) for r in self.required_roles)


class IsUser(HasRole):
    required_roles = ("USER", "ADMIN")


class IsAdmin(HasRole):
    required_roles = ("ADMIN",)
