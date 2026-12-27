export interface EnvironmentConfig {
  production: boolean;
  demoMode: boolean;
  /** Mode `local` : routes appelées pour de vrai (non simulées), ex. ['/api/cities']. */
  liveRoutes?: string[];
  /** Mode `local` (sans Keycloak) : ajoute l'en-tête X-User-Id (sub de l'utilisateur) aux routes réelles. */
  sendUserIdHeader?: boolean;
  gatewayUrl: string;
  keycloak: {
    issuer: string;
    clientId: string;
    realm: string;
    redirectUri: string;
    postLogoutRedirectUri: string;
    scope: string;
  };
  apiRoutes: {
    weather: string;
    airQuality: string;
    alerts: string;
    cities: string;
    preferences: string;
    trips: string;
    insights: string;
  };
}
