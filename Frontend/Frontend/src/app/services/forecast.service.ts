import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { ForecastDto } from '../core/api/api-dto';
import { mapForecast } from '../core/api/mappers';
import { CityResolverService } from '../core/services/city-resolver.service';
import { City } from '../models/city.model';
import { Granularity } from '../models/enums';
import { Forecast, ForecastComparison } from '../models/forecast.model';
import { RefreshResponse } from '../models/weather.model';
import { WeatherDataService } from './weather-data.service';

const HOUR = 3600 * 1000;
const DAY = 24 * HOUR;

/** Prévisions : elles sont servies par Weather-Data-Service (/api/weather/forecasts). */
@Injectable({ providedIn: 'root' })
export class ForecastService {
  private readonly http = inject(HttpClient);
  private readonly cities = inject(CityResolverService);
  private readonly weather = inject(WeatherDataService);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.weather}/forecasts`;

  /** Prochaines 24 heures, à partir de l'heure en cours. */
  getHourlyForecast(city: string): Observable<Forecast[]> {
    const start = Math.floor(Date.now() / HOUR) * HOUR;
    return this.upToDate(city).pipe(switchMap((c) => this.search(c, Granularity.HOURLY, start, start + DAY)));
  }

  /** Le service fournit 7 jours, aujourd'hui compris (jours en UTC). */
  getDailyForecast(city: string, days = 7): Observable<Forecast[]> {
    const start = Math.floor(Date.now() / DAY) * DAY;
    return this.upToDate(city).pipe(switchMap((c) => this.search(c, Granularity.DAILY, start, start + days * DAY)));
  }

  /** Compare deux jours (AAAA-MM-JJ) ; les écarts sont donnés du premier vers le second. */
  comparePeriods(city: string, periodA: string, periodB: string): Observable<ForecastComparison> {
    const day = (c: City, date: string) => {
      const start = Date.parse(`${date}T00:00:00Z`);
      return this.search(c, Granularity.DAILY, start, start + DAY);
    };
    return this.upToDate(city).pipe(
      switchMap((c) => forkJoin([day(c, periodA), day(c, periodB)])),
      map(([forecastsA, forecastsB]) => {
        const result: ForecastComparison = { city, periodA, periodB, forecastsA, forecastsB };
        const [a, b] = [forecastsA[0], forecastsB[0]];
        if (!a || !b) return result;
        return {
          ...result,
          averageTempDiff: (b.temperatureMin + b.temperatureMax - a.temperatureMin - a.temperatureMax) / 2,
          maxTempDiff: b.temperatureMax - a.temperatureMax,
          precipitationDiff: b.precipitationAmount - a.precipitationAmount,
        };
      })
    );
  }

  /** POST /api/weather/refresh actualise en même temps l'observation et les prévisions. */
  refreshForecasts(city?: string): Observable<RefreshResponse> {
    return this.weather.refreshObservations(city);
  }

  /** Lire d'abord l'observation actualise la ville si besoin, donc aussi ses prévisions. */
  private upToDate(city: string): Observable<City> {
    return this.cities.resolveByName(city).pipe(
      switchMap((c) =>
        this.weather.currentFor(c).pipe(
          map(() => c),
          catchError(() => of(c))
        )
      )
    );
  }

  private search(city: City, granularity: Granularity, from: number, to: number): Observable<Forecast[]> {
    const params = new HttpParams()
      .set('cityId', city.id)
      .set('granularity', granularity)
      .set('from', new Date(from).toISOString())
      .set('to', new Date(to).toISOString());
    return this.http
      .get<ForecastDto[]>(this.baseUrl, { params })
      .pipe(map((list) => list.map((dto) => mapForecast(dto, city))));
  }
}
