import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { delay, of, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../auth/auth.service';
import {
  AlertStatus,
  ComparisonOperator,
  DeliveryStatus,
  Granularity,
  Language,
  NotificationChannel,
  RecommendationCategory,
  RiskLevel,
  Severity,
  TemperatureUnit,
  TripStatus,
  WeatherParameter,
  WindSpeedUnit,
} from '../../models/enums';

/**
 * Intercepteur STRICTEMENT réservé à l'environnement de démonstration (`ng serve -c demo`).
 * Désactivé par défaut (`environment.demoMode === false`) : en mode normal et production,
 * toutes les requêtes transitent directement vers Spring Cloud Gateway (`port 8088`).
 */
const demoCities = [
  { id: 1, name: 'Tunis', country: 'Tunisie', latitude: 36.8065, longitude: 10.1815, timezone: 'Africa/Tunis' },
  { id: 2, name: 'Sousse', country: 'Tunisie', latitude: 35.8256, longitude: 10.6369, timezone: 'Africa/Tunis' },
  { id: 3, name: 'Paris', country: 'France', latitude: 48.8566, longitude: 2.3522, timezone: 'Europe/Paris' },
  { id: 4, name: 'Lyon', country: 'France', latitude: 45.764, longitude: 4.8357, timezone: 'Europe/Paris' },
  { id: 5, name: 'Marseille', country: 'France', latitude: 43.2965, longitude: 5.3698, timezone: 'Europe/Paris' },
];

let demoFavorites = [
  { id: 101, addedAt: new Date().toISOString(), alias: 'Domicile', city: demoCities[0] },
  { id: 102, addedAt: new Date().toISOString(), alias: 'Déplacement', city: demoCities[2] },
];

let demoRules = [
  {
    id: 1,
    name: 'Canicule Tunis',
    parameter: WeatherParameter.TEMPERATURE,
    operator: ComparisonOperator.GREATER_THAN,
    threshold: 35,
    severity: Severity.CRITICAL,
    active: true,
    city: demoCities[0],
  },
  {
    id: 2,
    name: 'Rafales côtières',
    parameter: WeatherParameter.WIND_SPEED,
    operator: ComparisonOperator.GREATER_OR_EQUAL,
    threshold: 50,
    severity: Severity.WARNING,
    active: true,
    city: demoCities[1],
  },
];

let demoPreferences = {
  id: 1,
  userId: 'demo-user-sub-001',
  temperatureUnit: TemperatureUnit.CELSIUS,
  windSpeedUnit: WindSpeedUnit.KM_H,
  language: Language.FR,
  notificationsEnabled: true,
};

let demoTrips = [
  {
    id: 1,
    title: 'Mission Tunis – Paris',
    description: 'Déplacement professionnel avec suivi météo par étape',
    startDate: '2026-12-01',
    endDate: '2026-12-05',
    status: TripStatus.PLANNED,
    stops: [
      {
        id: 11,
        arrivalDate: '2026-12-01',
        departureDate: '2026-12-02',
        weatherSummary: 'Ensoleillé, 22°C, vent modéré 14 km/h',
        riskLevel: RiskLevel.LOW,
        city: demoCities[0],
      },
      {
        id: 12,
        arrivalDate: '2026-12-03',
        departureDate: '2026-12-05',
        weatherSummary: 'Pluie passagère, 11°C, rafales 32 km/h',
        riskLevel: RiskLevel.MODERATE,
        city: demoCities[2],
      },
    ],
  },
];

let demoRecRules = [
  {
    id: 1,
    name: 'Alerte pluie probable',
    parameter: WeatherParameter.PRECIPITATION,
    operator: ComparisonOperator.GREATER_OR_EQUAL,
    threshold: 60,
    category: RecommendationCategory.UMBRELLA,
    message: 'Prévoyez un parapluie ou un imperméable pour vos déplacements.',
    active: true,
  },
  {
    id: 2,
    name: 'Temps frais',
    parameter: WeatherParameter.TEMPERATURE,
    operator: ComparisonOperator.LESS_THAN,
    threshold: 14,
    category: RecommendationCategory.CLOTHING,
    message: 'Portez une veste chaude ou un manteau léger.',
    active: true,
  },
];

const demoMeasures = new Map<string, { kind: string; body: any }>();
const demoDeleted = new Set<string>();

export const demoMockInterceptor: HttpInterceptorFn = (req, next) => {
  if (!environment.demoMode || !req.url.includes('/api/')) {
    return next(req);
  }

  const authService = inject(AuthService);
  const url = req.urlWithParams;
  const now = new Date();

  if (!authService.isAuthenticated()) {
    return throwError(
      () =>
        new HttpErrorResponse({
          status: 401,
          statusText: 'Unauthorized',
          url,
          error: { message: 'Jeton JWT manquant : authentification Keycloak requise.' },
        })
    );
  }

  // Mode `local` : ces routes sont servies par un VRAI microservice (proxy de développement),
  // l'utilisateur simulé est transmis via l'en-tête X-User-Id (en attendant la lecture du `sub` du JWT côté service).
  if (environment.liveRoutes?.some((route) => req.url.includes(route))) {
    const sub = authService.user()?.sub;
    return next(environment.sendUserIdHeader && sub ? req.clone({ setHeaders: { 'X-User-Id': sub } }) : req);
  }

  const isAdminEndpoint =
    url.includes('/api/alerts/admin/') ||
    url.includes('/api/insights/rules') ||
    url.includes('/refresh-auto');

  if (isAdminEndpoint && !authService.isAdmin()) {
    return throwError(
      () =>
        new HttpErrorResponse({
          status: 403,
          statusText: 'Forbidden',
          url,
          error: { message: 'Accès refusé : le rôle ADMIN est requis pour cette opération.' },
        })
    );
  }

  const respond = <T>(body: T, status = 200) =>
    of(new HttpResponse({ status, body })).pipe(delay(220));

  // Weather-Data-Service (mêmes routes et mêmes formes que le vrai service)
  const cityId = Number(req.params.get('cityId') ?? 1);
  const isParis = cityId === 3;
  const observation = (at: Date, idx = 0) => ({
    id: `demo-${cityId}-${at.getTime()}`,
    cityId,
    observedAt: at.toISOString(),
    temperature: Number(((isParis ? 13.4 : 23.8) + Math.sin(idx * 0.7) * 4).toFixed(1)),
    humidity: isParis ? 76 : 54,
    pressure: 1016,
    windSpeed: (isParis ? 22 : 14) + idx,
    windDirection: 215,
    description: isParis ? 'Partiellement nuageux' : 'Ciel dégagé',
  });

  if (url.includes('/api/weather/observations/latest')) {
    return respond(observation(now));
  }

  // Gestion des mesures (ADMIN) : ajouts, modifications et suppressions gardés en mémoire
  const write = /\/api\/(weather\/observations|weather\/forecasts|air-quality)(?:\/([^/?]+))?$/.exec(req.url);
  if (write && req.method !== 'GET' && write[2] !== 'refresh') {
    const id = write[2] ? decodeURIComponent(write[2]) : `demo-new-${now.getTime()}`;
    if (req.method === 'DELETE') {
      demoMeasures.delete(id);
      demoDeleted.add(id);
      return respond(null, 204);
    }
    const saved = { ...(req.body as object), id };
    demoMeasures.set(id, { kind: write[1], body: saved });
    return respond(saved, req.method === 'POST' ? 201 : 200);
  }
  /** Applique à une liste simulée les changements faits par l'administrateur. */
  const withEdits = (kind: string, list: any[], dateOf: (m: any) => string, city = cityId) => {
    const ids = new Set(list.map((m) => m.id));
    const added = [...demoMeasures.values()].filter((m) => m.kind === kind && m.body.cityId === city && !ids.has(m.body.id)).map((m) => m.body);
    return [...list.map((m) => demoMeasures.get(m.id)?.body ?? m), ...added]
      .filter((m) => !demoDeleted.has(m.id))
      .sort((a, b) => dateOf(b).localeCompare(dateOf(a)));
  };

  if (url.includes('/api/weather/observations')) {
    const content = Array.from({ length: 8 }, (_, idx) => observation(new Date(Math.floor(now.getTime() / 3600000) * 3600000 - idx * 3 * 3600 * 1000), idx));
    const page = withEdits('weather/observations', content, (m) => m.observedAt);
    return respond({ content: page, page: { size: page.length, number: 0, totalElements: page.length, totalPages: 1 } });
  }

  if (url.includes('/api/weather/forecasts')) {
    const granularity = req.params.get('granularity') === Granularity.DAILY ? Granularity.DAILY : Granularity.HOURLY;
    const step = (granularity === Granularity.DAILY ? 24 : 1) * 3600 * 1000;
    const from = Math.floor(Date.parse(req.params.get('from') ?? now.toISOString()) / step) * step;
    const to = Date.parse(req.params.get('to') ?? now.toISOString());
    const spread = granularity === Granularity.DAILY ? 5 : 0;
    const list = Array.from({ length: Math.max(0, Math.ceil((to - from) / step)) }, (_, idx) => {
        const start = from + idx * step;
        const base = (isParis ? 12 : 21) + Math.sin((start / step) * 0.5) * 3;
        const rainy = Math.floor(start / step) % 5 === 0;
        return {
          id: `demo-${granularity}-${cityId}-${start}`,
          cityId,
          period: { startTime: new Date(start).toISOString(), endTime: new Date(start + step).toISOString(), granularity },
          temperatureMin: Number((base - spread).toFixed(1)),
          temperatureMax: Number(base.toFixed(1)),
          precipitationProbability: rainy ? 65 : 10,
          precipitationAmount: rainy ? 4.2 : 0,
          windSpeed: 14,
          condition: rainy ? 'Averses' : 'Ciel dégagé',
        };
      });
    return respond(
      withEdits('weather/forecasts', list, (m) => m.period.startTime)
        .filter((m) => m.period.granularity === granularity)
        .reverse()
    );
  }

  if (url.includes('/api/weather/refresh') && req.method === 'POST') {
    return respond({ status: 'OK', message: 'Météo actualisée', acceptedAt: now.toISOString() });
  }

  // Air-Quality-Service
  if (url.includes('/api/air-quality/')) {
    const cityId = Number(/city\/(\d+)/.exec(url)?.[1] ?? 1);
    const measure = (idx: number, id = cityId) => ({
      id: `demo-air-${id}-${idx}`,
      cityId: id,
      observedAt: new Date(now.getTime() - idx * 3 * 3600 * 1000).toISOString(),
      source: 'Démonstration',
      pollutants: [
        { type: 'PM2_5', value: 14 + idx, unit: 'µg/m³' },
        { type: 'O3', value: 60, unit: 'µg/m³' },
      ],
      airQualityIndex: { aqiValue: 40 + id * 9 + idx * 4, category: 'MODERATE', dominantPollutant: 'PM2_5' },
    });
    if (url.endsWith('/api/air-quality/history')) {
      return respond(demoCities.slice(0, 3).flatMap((c) => Array.from({ length: 8 }, (_, idx) => measure(idx, c.id))));
    }
    return respond(
      url.includes('/history')
        ? withEdits('air-quality', Array.from({ length: 8 }, (_, idx) => measure(idx)), (m) => m.observedAt, cityId)
        : measure(0)
    );
  }

  // City & Favorites-Service
  if (url.endsWith('/api/cities') && req.method === 'GET') {
    return respond(demoCities);
  }

  if (url.includes('/api/cities/search')) {
    if (req.params.has('lat')) return respond(demoCities[0]); // recherche par coordonnées : une seule ville
    const q = (req.params.get('name') || '').toLowerCase();
    const results = q ? demoCities.filter((c) => c.name.toLowerCase().includes(q) || c.country.toLowerCase().includes(q)) : demoCities;
    return respond(results);
  }

  if (url.includes('/api/cities/favorites') && req.method === 'GET') {
    return respond(demoFavorites);
  }

  if (url.includes('/api/cities/favorites') && req.method === 'POST') {
    const body = req.body as { cityId: number; alias?: string };
    const exists = demoFavorites.some((f) => f.city.id === body.cityId);
    if (exists) {
      return respond({ message: 'Cette ville figure déjà dans vos favoris.' }, 409);
    }
    const city = demoCities.find((c) => c.id === body.cityId) ?? demoCities[0];
    const created = { id: Date.now(), addedAt: now.toISOString(), alias: body.alias || city.name, city };
    demoFavorites = [...demoFavorites, created];
    return respond(created, 201);
  }

  if (url.includes('/api/cities/favorites/') && req.method === 'DELETE') {
    const id = Number(url.split('/').pop());
    demoFavorites = demoFavorites.filter((f) => f.id !== id);
    return respond(null, 204);
  }

  if (url.includes('/api/cities/favorites/') && req.method === 'PUT') {
    const id = Number(url.split('/').pop());
    const body = req.body as { alias?: string };
    demoFavorites = demoFavorites.map((f) => (f.id === id ? { ...f, alias: body.alias ?? f.alias } : f));
    const updated = demoFavorites.find((f) => f.id === id);
    return updated
      ? respond(updated)
      : throwError(
          () =>
            new HttpErrorResponse({
              status: 404,
              statusText: 'Not Found',
              url,
              error: { message: 'Favori introuvable.' },
            })
        );
  }

  if (url.endsWith('/api/cities') && req.method === 'POST') {
    const body = req.body as Omit<(typeof demoCities)[number], 'id'>;
    const created = { ...body, id: Date.now() };
    demoCities.push(created);
    return respond(created, 201);
  }

  if (/\/api\/cities\/\d+$/.test(url) && req.method === 'DELETE') {
    const id = Number(url.split('/').pop());
    const idx = demoCities.findIndex((c) => c.id === id);
    if (idx >= 0) {
      demoCities.splice(idx, 1);
    }
    return respond(null, 204);
  }

  // Weather-Alert-Service
  if (url.endsWith('/api/alerts/rules') && req.method === 'GET') {
    return respond(demoRules);
  }
  if (url.endsWith('/api/alerts/rules') && req.method === 'POST') {
    const body = req.body as any;
    const city = demoCities.find((c) => c.id === Number(body.cityId)) ?? demoCities[0];
    const created = { ...body, id: Date.now(), city };
    demoRules = [created, ...demoRules];
    return respond(created, 201);
  }
  if (url.includes('/api/alerts/rules/') && req.method === 'PUT') {
    const id = Number(url.split('/').pop());
    const body = req.body as any;
    demoRules = demoRules.map((r) => (r.id === id ? { ...r, ...body, id } : r));
    return respond(demoRules.find((r) => r.id === id));
  }
  if (url.includes('/api/alerts/rules/') && req.method === 'DELETE') {
    const id = Number(url.split('/').pop());
    demoRules = demoRules.filter((r) => r.id !== id);
    return respond(null, 204);
  }
  if (url.endsWith('/api/alerts') || url.endsWith('/api/alerts/admin/all')) {
    return respond([
      {
        id: 501,
        triggeredAt: now.toISOString(),
        measuredValue: 54.2,
        severity: Severity.WARNING,
        status: AlertStatus.ACTIVE,
        message: 'Seuil de vent dépassé à Sousse (54.2 km/h ≥ 50 km/h).',
        expiresAt: new Date(now.getTime() + 6 * 3600 * 1000).toISOString(),
        rule: demoRules[1],
        city: demoCities[1],
      },
      {
        id: 502,
        triggeredAt: new Date(now.getTime() - 86400 * 1000).toISOString(),
        measuredValue: 36.1,
        severity: Severity.CRITICAL,
        status: AlertStatus.RESOLVED,
        message: 'Température élevée détectée à Tunis (36.1°C > 35°C).',
        rule: demoRules[0],
        city: demoCities[0],
      },
    ]);
  }
  if (url.endsWith('/api/alerts/notifications')) {
    return respond([
      {
        id: 901,
        sentAt: now.toISOString(),
        channel: NotificationChannel.EMAIL,
        status: DeliveryStatus.SENT,
        attempts: 1,
        errorMessage: null,
      },
      {
        id: 902,
        sentAt: new Date(now.getTime() - 3600 * 1000).toISOString(),
        channel: NotificationChannel.EMAIL,
        status: DeliveryStatus.FAILED,
        attempts: 2,
        errorMessage: 'Délai SMTP expiré lors de la première tentative',
      },
    ]);
  }

  // User-Preferences-Service
  if (url.includes('/api/preferences/me/notifications') && req.method === 'PATCH') {
    const body = req.body as { notificationsEnabled: boolean };
    demoPreferences = { ...demoPreferences, notificationsEnabled: body.notificationsEnabled };
    return respond(demoPreferences);
  }
  if (url.includes('/api/preferences/me') && req.method === 'GET') {
    return respond(demoPreferences);
  }
  if (url.includes('/api/preferences/me') && req.method === 'PUT') {
    demoPreferences = { ...demoPreferences, ...(req.body as any) };
    return respond(demoPreferences);
  }
  if (url.includes('/api/preferences/me') && req.method === 'DELETE') {
    demoPreferences = {
      id: 1,
      userId: 'demo-user-sub-001',
      temperatureUnit: TemperatureUnit.CELSIUS,
      windSpeedUnit: WindSpeedUnit.KM_H,
      language: Language.FR,
      notificationsEnabled: true,
    };
    return respond(null, 204);
  }
  if (url.includes('/api/preferences/')) {
    return respond(demoPreferences);
  }

  // Trip-Planner-Service
  if (url.endsWith('/api/trips') && req.method === 'GET') {
    return respond(demoTrips);
  }
  if (url.endsWith('/api/trips') && req.method === 'POST') {
    const body = req.body as any;
    const created = { ...body, id: Date.now(), stops: [] };
    demoTrips = [created, ...demoTrips];
    return respond(created, 201);
  }
  if (url.includes('/api/trips/') && url.endsWith('/stops') && req.method === 'POST') {
    const tripId = Number(url.split('/')[url.split('/').length - 2]);
    const body = req.body as any;
    const city = demoCities.find((c) => c.id === Number(body.cityId)) ?? demoCities[0];
    const stop = {
      id: Date.now(),
      arrivalDate: body.arrivalDate,
      departureDate: body.departureDate,
      weatherSummary: 'Prévision synchronisée avec Weather-Data-Service',
      riskLevel: RiskLevel.LOW,
      city,
    };
    demoTrips = demoTrips.map((t) => (t.id === tripId ? { ...t, stops: [...t.stops, stop] } : t));
    return respond(stop, 201);
  }
  if (url.includes('/api/trips/') && url.endsWith('/summary')) {
    const tripId = Number(url.split('/')[url.split('/').length - 2]);
    const trip = demoTrips.find((t) => t.id === tripId) ?? demoTrips[0];
    return respond({
      trip,
      overallRiskLevel: RiskLevel.MODERATE,
      stopsSummary: trip.stops.map((s) => ({
        stop: s,
        riskLevel: s.riskLevel ?? RiskLevel.LOW,
        weatherSummary: s.weatherSummary ?? 'Conditions stables',
        airQuality: {
          id: 'demo-air',
          cityId: s.city?.id ?? 1,
          observedAt: now.toISOString(),
          airQualityIndex: { aqiValue: 58, category: 'MODERATE', dominantPollutant: 'PM2_5' },
        },
      })),
    });
  }
  if (url.includes('/api/trips/') && req.method === 'DELETE') {
    const id = Number(url.split('/').pop());
    demoTrips = demoTrips.filter((t) => t.id !== id);
    return respond(null, 204);
  }

  // Weather-Insights-Service
  if (url.includes('/api/insights/comfort') && req.method === 'POST') {
    const m = req.body as any;
    const comfort = Number((m.temperature - 0.12 * m.windSpeed + 0.03 * (m.humidity - 50)).toFixed(1));
    return respond({ comfortIndex: comfort, label: comfort >= 18 && comfort <= 26 ? 'Confort optimal' : 'Confort modéré' });
  }
  if (url.includes('/api/insights/risk') && req.method === 'POST') {
    const m = req.body as any;
    const level = m.windSpeed > 45 || m.temperature > 35 ? RiskLevel.HIGH : m.windSpeed > 25 ? RiskLevel.MODERATE : RiskLevel.LOW;
    return respond({ riskLevel: level, reasons: ['Évaluation basée sur température, vent et précipitations'] });
  }
  if (url.includes('/api/insights/recommendations') || url.includes('/api/insights/analyze')) {
    const recommendations = [
      {
        id: 1,
        generatedAt: now.toISOString(),
        category: RecommendationCategory.ACTIVITY,
        message: 'Conditions favorables pour les activités en extérieur en fin d’après-midi.',
        comfortIndex: 22.4,
        riskLevel: RiskLevel.LOW,
      },
      {
        id: 2,
        generatedAt: now.toISOString(),
        category: RecommendationCategory.HEALTH,
        message: 'Maintenez une bonne hydratation et protégez-vous des UV entre 12h et 15h.',
        comfortIndex: 22.4,
        riskLevel: RiskLevel.LOW,
      },
    ];
    return respond(
      url.includes('/analyze') ? { comfortIndex: 22.4, label: 'Confortable', riskLevel: RiskLevel.LOW, reasons: [], recommendations } : recommendations
    );
  }
  if (url.includes('/api/insights/rules') && req.method === 'GET') {
    return respond(demoRecRules);
  }
  if (url.includes('/api/insights/rules') && req.method === 'POST') {
    const created = { ...(req.body as any), id: Date.now() };
    demoRecRules = [created, ...demoRecRules];
    return respond(created, 201);
  }
  if (url.includes('/api/insights/rules/') && req.method === 'PUT') {
    const id = Number(url.split('/').pop());
    demoRecRules = demoRecRules.map((r) => (r.id === id ? { ...(req.body as any), id } : r));
    return respond(demoRecRules.find((r) => r.id === id));
  }
  if (url.includes('/api/insights/rules/') && req.method === 'DELETE') {
    const id = Number(url.split('/').pop());
    demoRecRules = demoRecRules.filter((r) => r.id !== id);
    return respond(null, 204);
  }

  return next(req);
};
