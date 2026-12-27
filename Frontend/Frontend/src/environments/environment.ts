import { EnvironmentConfig } from './environment.model';

export const environment: EnvironmentConfig = {
  production: false,
  demoMode: false,
  gatewayUrl: '', // /api passe par le proxy de développement (proxy.conf.json) vers la Gateway 8088
  keycloak: {
    issuer: 'http://localhost:8180/realms/weatherwise',
    clientId: 'weatherwise-frontend',
    realm: 'weatherwise',
    redirectUri: typeof window !== 'undefined' ? `${window.location.origin}/auth/callback` : 'http://localhost:4200/auth/callback',
    postLogoutRedirectUri: typeof window !== 'undefined' ? window.location.origin : 'http://localhost:4200',
    scope: 'openid profile email roles',
  },
  apiRoutes: {
    weather: '/api/weather',
    airQuality: '/api/air-quality',
    alerts: '/api/alerts',
    cities: '/api/cities',
    preferences: '/api/preferences',
    trips: '/api/trips',
    insights: '/api/insights',
  },
};
