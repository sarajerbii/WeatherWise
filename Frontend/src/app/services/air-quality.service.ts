import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AirQualityObservationDto } from '../core/api/api-dto';
import { mapAirQuality, toInstantParam } from '../core/api/mappers';
import { CityResolverService } from '../core/services/city-resolver.service';
import { City } from '../models/city.model';
import { AirQualityObservation } from '../models/air-quality.model';
import { RefreshResponse } from '../models/weather.model';

/**
 * Air-Quality-Service (port 8087, routes /api/air-quality/**).
 * ✅ Vérifié : GET /api/air-quality/city/{cityId}/current (contrat consommé par Weather-Alert-Service).
 * ⚠ À confirmer avec le responsable du service : history et refresh (voir INTEGRATION.md).
 */
@Injectable({
  providedIn: 'root',
})
export class AirQualityService {
  private readonly http = inject(HttpClient);
  private readonly cities = inject(CityResolverService);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.airQuality}`;

  getCurrentByCity(city: string): Observable<AirQualityObservation> {
    return this.cities.resolveByName(city).pipe(switchMap((c) => this.currentFor(c)));
  }

  getCurrentByCoords(lat: number, lon: number): Observable<AirQualityObservation> {
    return this.cities.resolveByCoords(lat, lon).pipe(switchMap((c) => this.currentFor(c)));
  }

  /** ⚠ GET /api/air-quality/city/{cityId}/history?from=&to= */
  getHistory(city: string, from: string, to: string): Observable<AirQualityObservation[]> {
    return this.cities.resolveByName(city).pipe(
      switchMap((c) => {
        const params = new HttpParams().set('from', toInstantParam(from)).set('to', toInstantParam(to, true));
        return this.http
          .get<AirQualityObservationDto[]>(`${this.baseUrl}/city/${c.id}/history`, { params })
          .pipe(
            map((list) =>
              list.map((dto) => mapAirQuality(dto, c)).sort((a, b) => a.observedAt.localeCompare(b.observedAt))
            )
          );
      })
    );
  }

  /** ⚠ POST /api/air-quality/city/{cityId}/refresh pour chaque ville du référentiel. */
  refreshAirQuality(city?: string): Observable<RefreshResponse> {
    const one = (c: City) => this.http.post<RefreshResponse>(`${this.baseUrl}/city/${c.id}/refresh`, {});
    if (city) {
      return this.cities.resolveByName(city).pipe(switchMap(one));
    }
    return this.cities.listAll().pipe(
      switchMap((list) =>
        list.length === 0
          ? of({ status: 'EMPTY', message: 'Aucune ville dans le référentiel.' } as RefreshResponse)
          : forkJoin(list.map(one)).pipe(
              map(() => ({ status: 'OK', message: `${list.length} ville(s) actualisée(s)` }) as RefreshResponse)
            )
      )
    );
  }

  private currentFor(city: City): Observable<AirQualityObservation> {
    return this.http
      .get<AirQualityObservationDto>(`${this.baseUrl}/city/${city.id}/current`)
      .pipe(map((dto) => mapAirQuality(dto, city)));
  }
}
