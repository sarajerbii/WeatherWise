import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, from, map, mergeMap, of, timeout } from 'rxjs';
import { environment } from '../../environments/environment';
import { silentRequest } from '../core/interceptors/silent-request';

/** Une lecture simple par service ; le nom affiché est traduit par les écrans. */
export const MONITORED_SERVICES = [
  { name: 'Météo et prévisions', url: '/api/weather/observations/latest?cityId=1' },
  { name: 'Qualité de l’air', url: '/api/air-quality/history?from=2020-01-01T00:00:00Z&to=2020-01-02T00:00:00Z' },
  { name: 'Alertes', url: '/api/alerts' },
  { name: 'Villes & Favoris', url: '/api/cities' },
  { name: 'Préférences', url: '/api/preferences/me' },
  { name: 'Voyages', url: '/api/trips' },
  { name: 'Recommandations', url: '/api/insights/rules' },
] as const;

@Injectable({ providedIn: 'root' })
export class ServiceStatusService {
  private readonly http = inject(HttpClient);

  check(): Observable<{ url: string; up: boolean }> {
    return from(MONITORED_SERVICES).pipe(
      mergeMap(({ url }) =>
        this.http.get(environment.gatewayUrl + url, { context: silentRequest() }).pipe(
          timeout(10_000),
          map(() => ({ url, up: true })),
          // Une réponse 4xx vient d'un service qui fonctionne ; 0, 5xx ou délai dépassé : indisponible
          catchError((err: unknown) =>
            of({ url, up: err instanceof HttpErrorResponse && err.status >= 400 && err.status < 500 })
          )
        )
      )
    );
  }
}
