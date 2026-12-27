import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, from, map, mergeMap, of, reduce, shareReplay, switchMap, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { PagedModelDto, WeatherObservationDto } from '../core/api/api-dto';
import { mapObservation, toInstantParam } from '../core/api/mappers';
import { silentRequest } from '../core/interceptors/silent-request';
import { CityResolverService } from '../core/services/city-resolver.service';
import { City } from '../models/city.model';
import { RefreshResponse, WeatherObservation } from '../models/weather.model';

/** Au-delà, une observation est trop ancienne : on demande une actualisation avant de l'afficher. */
const MAX_AGE_MS = 60 * 60 * 1000;
/** Plusieurs widgets demandent la même ville en même temps : ils partagent le même appel. */
const SHARE_MS = 60 * 1000;

/** Weather-Data-Service (/api/weather/**) : le service identifie les villes par `cityId`. */
@Injectable({ providedIn: 'root' })
export class WeatherDataService {
  private readonly http = inject(HttpClient);
  private readonly cities = inject(CityResolverService);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.weather}`;
  private readonly recent = new Map<number, { at: number; observation$: Observable<WeatherObservation> }>();

  /** Après une saisie manuelle : la prochaine lecture redemande la mesure au service. */
  forgetRecent(): void {
    this.recent.clear();
  }

  getCurrentByCity(city: string): Observable<WeatherObservation> {
    return this.cities.resolveByName(city).pipe(switchMap((c) => this.currentFor(c)));
  }

  getCurrentByCoords(lat: number, lon: number): Observable<WeatherObservation> {
    return this.cities.resolveByCoords(lat, lon).pipe(switchMap((c) => this.currentFor(c)));
  }

  /** Dernière observation ; si elle est absente ou ancienne, Weather-Data va la chercher sur Open-Meteo. */
  currentFor(city: City): Observable<WeatherObservation> {
    const known = this.recent.get(city.id);
    if (known && Date.now() - known.at < SHARE_MS) return known.observation$;

    const observation$ = this.latest(city).pipe(
      switchMap((dto) =>
        Date.now() - Date.parse(dto.observedAt) > MAX_AGE_MS
          ? this.refreshCity(city, true).pipe(
              switchMap(() => this.latest(city)),
              catchError(() => of(dto)) // actualisation impossible : on garde l'ancienne mesure
            )
          : of(dto)
      ),
      catchError((err: HttpErrorResponse) =>
        err.status === 404
          ? this.refreshCity(city, true).pipe(switchMap(() => this.latest(city)))
          : throwError(() => err)
      ),
      map((dto) => mapObservation(dto, city)),
      catchError((err) => {
        this.recent.delete(city.id);
        return throwError(() => err);
      }),
      shareReplay(1)
    );
    this.recent.set(city.id, { at: Date.now(), observation$ });
    return observation$;
  }

  /** GET /api/weather/observations?cityId=&from=&to= */
  getHistory(city: string, from: string, to: string): Observable<WeatherObservation[]> {
    return this.cities.resolveByName(city).pipe(
      switchMap((c) => {
        const params = new HttpParams()
          .set('cityId', c.id)
          .set('from', toInstantParam(from))
          .set('to', toInstantParam(to, true))
          .set('size', 500);
        return this.http.get<PagedModelDto<WeatherObservationDto>>(`${this.baseUrl}/observations`, { params }).pipe(
          map((page) =>
            page.content
              .map((dto) => mapObservation(dto, c))
              .sort((a, b) => Date.parse(a.observedAt) - Date.parse(b.observedAt))
          )
        );
      })
    );
  }

  /** POST /api/weather/refresh : observation ET prévisions d'une ville, ou de tout le référentiel sans argument. */
  refreshObservations(city?: string): Observable<RefreshResponse> {
    if (city) {
      return this.cities.resolveByName(city).pipe(switchMap((c) => this.refreshCity(c)));
    }
    return this.cities.listAll().pipe(
      switchMap((list) =>
        from(list).pipe(
          mergeMap((c) => this.refreshCity(c, true).pipe(map(() => 1), catchError(() => of(0))), 3),
          reduce((done, n) => done + n, 0),
          map((done) => ({
            status: done === list.length ? 'OK' : 'PARTIAL',
            message: done === list.length ? 'Toutes les villes ont été actualisées.' : 'Certaines villes n’ont pas pu être actualisées.',
          }))
        )
      )
    );
  }

  private refreshCity(city: City, silent = false): Observable<RefreshResponse> {
    const context = silent ? silentRequest() : undefined;
    return this.http.post<RefreshResponse>(`${this.baseUrl}/refresh`, { cityId: city.id }, { context }).pipe(
      map((res) => {
        if (!silent) this.recent.delete(city.id);
        return res;
      })
    );
  }

  private latest(city: City): Observable<WeatherObservationDto> {
    const params = new HttpParams().set('cityId', city.id);
    return this.http.get<WeatherObservationDto>(`${this.baseUrl}/observations/latest`, { params, context: silentRequest() });
  }
}
