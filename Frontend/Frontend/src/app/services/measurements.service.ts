import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AirQualityObservationDto, ForecastDto, PagedModelDto, WeatherObservationDto } from '../core/api/api-dto';
import { toInstantParam } from '../core/api/mappers';
import { silentRequest } from '../core/interceptors/silent-request';
import { WeatherDataService } from './weather-data.service';

export type MeasurementKind = 'observations' | 'forecasts' | 'air';
export type MeasurementDto = WeatherObservationDto | ForecastDto | AirQualityObservationDto;

export interface MeasurementQuery {
  cityId: number;
  from: string;
  to: string;
  granularity: 'HOURLY' | 'DAILY';
}

/**
 * CRUD des mesures (écritures réservées au rôle ADMIN par les services) :
 *  - observations : /api/weather/observations (Weather-Data)
 *  - forecasts    : /api/weather/forecasts    (Weather-Data)
 *  - air          : /api/air-quality          (Air-Quality)
 */
@Injectable({ providedIn: 'root' })
export class MeasurementsService {
  private readonly http = inject(HttpClient);
  private readonly weather = inject(WeatherDataService);
  private readonly weatherUrl = `${environment.gatewayUrl}${environment.apiRoutes.weather}`;
  private readonly urls: Record<MeasurementKind, string> = {
    observations: `${this.weatherUrl}/observations`,
    forecasts: `${this.weatherUrl}/forecasts`,
    air: `${environment.gatewayUrl}${environment.apiRoutes.airQuality}`,
  };

  list(kind: MeasurementKind, q: MeasurementQuery): Observable<MeasurementDto[]> {
    const params = new HttpParams().set('from', toInstantParam(q.from)).set('to', toInstantParam(q.to, true));
    switch (kind) {
      case 'observations':
        return this.http
          .get<PagedModelDto<WeatherObservationDto>>(this.urls.observations, {
            params: params.set('cityId', q.cityId).set('size', 500),
          })
          .pipe(map((page) => page.content));
      case 'forecasts':
        return this.http.get<ForecastDto[]>(this.urls.forecasts, {
          params: params.set('cityId', q.cityId).set('granularity', q.granularity),
        });
      case 'air':
        return this.http
          .get<AirQualityObservationDto[]>(`${this.urls.air}/city/${q.cityId}/history`, { params })
          .pipe(map((list) => [...list].sort((a, b) => b.observedAt.localeCompare(a.observedAt))));
    }
  }

  // Ajout et modification : l'erreur s'affiche dans le formulaire, pas dans une notification
  create(kind: MeasurementKind, body: object): Observable<MeasurementDto> {
    return this.http.post<MeasurementDto>(this.urls[kind], body, { context: silentRequest() }).pipe(tap(() => this.weather.forgetRecent()));
  }

  update(kind: MeasurementKind, id: string, body: object): Observable<MeasurementDto> {
    return this.http
      .put<MeasurementDto>(`${this.urls[kind]}/${encodeURIComponent(id)}`, body, { context: silentRequest() })
      .pipe(tap(() => this.weather.forgetRecent()));
  }

  delete(kind: MeasurementKind, id: string): Observable<void> {
    return this.http
      .delete<void>(`${this.urls[kind]}/${encodeURIComponent(id)}`)
      .pipe(tap(() => this.weather.forgetRecent()));
  }
}
