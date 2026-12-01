import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Forecast, ForecastComparison } from '../models/forecast.model';
import { RefreshResponse } from '../models/weather.model';

@Injectable({
  providedIn: 'root',
})
export class ForecastService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.forecast}`;

  /** GET /api/forecast/hourly?city=&from=&to= */
  getHourlyForecast(city: string, from?: string, to?: string): Observable<Forecast[]> {
    let params = new HttpParams().set('city', city.trim());
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<Forecast[]>(`${this.baseUrl}/hourly`, { params });
  }

  /** GET /api/forecast/daily?city=&days=7 */
  getDailyForecast(city: string, days = 7): Observable<Forecast[]> {
    const params = new HttpParams().set('city', city.trim()).set('days', days.toString());
    return this.http.get<Forecast[]>(`${this.baseUrl}/daily`, { params });
  }

  /** GET /api/forecast/compare?city=&a=&b= */
  comparePeriods(city: string, periodA: string, periodB: string): Observable<ForecastComparison> {
    const params = new HttpParams()
      .set('city', city.trim())
      .set('a', periodA)
      .set('b', periodB);
    return this.http.get<ForecastComparison>(`${this.baseUrl}/compare`, { params });
  }

  /** POST /api/forecast/refresh (ADMIN) */
  refreshForecasts(): Observable<RefreshResponse> {
    return this.http.post<RefreshResponse>(`${this.baseUrl}/refresh`, {});
  }
}
