import { AuthConfig } from 'angular-oauth2-oidc';
import { environment } from '../../../environments/environment';

export const keycloakAuthConfig: AuthConfig = {
  issuer: environment.keycloak.issuer,
  redirectUri: environment.keycloak.redirectUri,
  postLogoutRedirectUri: environment.keycloak.postLogoutRedirectUri,
  clientId: environment.keycloak.clientId,
  responseType: 'code', // Authorization Code Flow + PKCE (S256 automatique avec angular-oauth2-oidc)
  scope: environment.keycloak.scope,
  showDebugInformation: !environment.production,
  requireHttps: false, // HTTP autorisé en environnement local Docker (http://localhost:8180)
  strictDiscoveryDocumentValidation: false,
  useSilentRefresh: false,
  sessionChecksEnabled: false,
  clearHashAfterLogin: true,
};
