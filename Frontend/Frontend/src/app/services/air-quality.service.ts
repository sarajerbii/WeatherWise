import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AirQualityObservationDto } from '../core/api/api-dto';
import { mapAirQuality, toInstantParam } from '../core/api/mappers';
import { CityResolverService } from '../core/services/city-resolver.service';
import { City } from '../models/city.model';
import { AirQualityObservation } from '../models/air-quality.model';
import { RefreshResponse } from '../models/weather.model';

/**
 * Air-Quality-Service (port 8087, routes /api/air-quality/**).
 * L'actualisation (refresh-auto) est réservée au rôle ADMIN ; sinon le service se met à jour toutes les 30 minutes.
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

  /** GET /api/air-quality/city/{cityId}/history?from=&to= */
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

  /** GET /api/air-quality/history?from=&to= : toutes les villes suivies, la plus récente en premier. */
  getHistoryOfAllCities(from: string, to: string): Observable<AirQualityObservation[]> {
    const params = new HttpParams().set('from', toInstantParam(from)).set('to', toInstantParam(to, true));
    return forkJoin({
      list: this.http.get<AirQualityObservationDto[]>(`${this.baseUrl}/history`, { params }),
      cities: this.cities.listAll().pipe(catchError(() => of([] as City[]))),
    }).pipe(
      map(({ list, cities }) => {
        const byId = new Map(cities.map((c) => [c.id, c]));
        // Open-Meteo donne une valeur par heure : deux relevés de la même heure sont identiques
        const seen = new Set<string>();
        return list
          .map((dto) => mapAirQuality(dto, byId.get(dto.cityId)))
          .filter((o) => {
            const key = `${o.cityId}|${o.observedAt}`;
            return seen.has(key) ? false : !!seen.add(key);
          });
      })
    );
  }

  /** POST /api/air-quality/city/{cityId}/refresh-auto (ADMIN) pour chaque ville du référentiel. */
  refreshAirQuality(city?: string): Observable<RefreshResponse> {
    const one = (c: City) => this.http.post<AirQualityObservationDto>(`${this.baseUrl}/city/${c.id}/refresh-auto`, {});
    if (city) {
      return this.cities.resolveByName(city).pipe(
        switchMap(one),
        map(() => ({ status: 'OK', message: 'Qualité de l’air actualisée' }) as RefreshResponse)
      );
    }
    return this.cities.listAll().pipe(
      switchMap((list) =>
        list.length === 0
          ? of({ status: 'EMPTY', message: 'Aucune ville enregistrée.' } as RefreshResponse)
          : forkJoin(list.map(one)).pipe(
              map(() => ({ status: 'OK', message: 'Toutes les villes ont été actualisées.' }) as RefreshResponse)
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
