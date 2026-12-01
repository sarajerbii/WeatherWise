import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { RefreshResponse, WeatherObservation } from '../models/weather.model';

@Injectable({
  providedIn: 'root',
})
export class WeatherDataService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.weather}`;

  /** GET /api/weather/current?city={name} */
  getCurrentByCity(city: string): Observable<WeatherObservation> {
    const params = new HttpParams().set('city', city.trim());
    return this.http.get<WeatherObservation>(`${this.baseUrl}/current`, { params });
  }

  /** GET /api/weather/current?lat={}&lon={} */
  getCurrentByCoords(lat: number, lon: number): Observable<WeatherObservation> {
    const params = new HttpParams().set('lat', lat.toString()).set('lon', lon.toString());
    return this.http.get<WeatherObservation>(`${this.baseUrl}/current`, { params });
  }

  /** GET /api/weather/history?city=&from=&to= */
  getHistory(city: string, from: string, to: string): Observable<WeatherObservation[]> {
    const params = new HttpParams()
      .set('city', city.trim())
      .set('from', from)
      .set('to', to);
    return this.http.get<WeatherObservation[]>(`${this.baseUrl}/history`, { params });
  }

  /** GET /api/weather/observations/{id} */
  getObservationById(id: number): Observable<WeatherObservation> {
    return this.http.get<WeatherObservation>(`${this.baseUrl}/observations/${id}`);
  }

  /** POST /api/weather/refresh (ADMIN) */
  refreshObservations(): Observable<RefreshResponse> {
    return this.http.post<RefreshResponse>(`${this.baseUrl}/refresh`, {});
  }
}
