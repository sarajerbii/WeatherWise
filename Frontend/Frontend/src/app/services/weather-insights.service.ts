import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { ForecastService } from './forecast.service';
import { WeatherDataService } from './weather-data.service';
import {
  AnalyzeResponse,
  ComfortIndexResponse,
  Recommendation,
  RecommendationRule,
  RecommendationRuleRequest,
  RiskAssessmentResponse,
  WeatherMetricsInput,
} from '../models/insights.model';

@Injectable({
  providedIn: 'root',
})
export class WeatherInsightsService {
  private readonly http = inject(HttpClient);
  private readonly weather = inject(WeatherDataService);
  private readonly forecasts = inject(ForecastService);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.insights}`;

  /** POST /api/insights/comfort */
  calculateComfortIndex(metrics: WeatherMetricsInput): Observable<ComfortIndexResponse> {
    return this.http.post<ComfortIndexResponse>(`${this.baseUrl}/comfort`, metrics);
  }

  /** POST /api/insights/risk */
  assessRiskLevel(metrics: WeatherMetricsInput): Observable<RiskAssessmentResponse> {
    return this.http.post<RiskAssessmentResponse>(`${this.baseUrl}/risk`, metrics);
  }

  /**
   * POST /api/insights/analyze avec la météo actuelle : le service applique ses règles et enregistre le résultat.
   * Si la météo ou l'analyse manque, on affiche les recommandations déjà enregistrées.
   */
  getRecommendationsForCity(city: string): Observable<Recommendation[]> {
    return forkJoin({
      now: this.weather.getCurrentByCity(city),
      today: this.forecasts.getDailyForecast(city, 1).pipe(
        map((list) => list[0]),
        catchError(() => of(undefined))
      ),
    }).pipe(
      switchMap(({ now, today }) =>
        this.http.post<AnalyzeResponse>(`${this.baseUrl}/analyze`, {
          cityId: now.cityId,
          city: now.cityName,
          temperature: now.temperature,
          humidity: now.humidity,
          windSpeed: now.windSpeed,
          precipitationProbability: today?.precipitationProbability,
          precipitationAmount: today?.precipitationAmount,
        })
      ),
      map((res) => res.recommendations),
      catchError(() => this.getSavedRecommendations(city))
    );
  }

  /** GET /api/insights/recommendations?city= */
  getSavedRecommendations(city: string): Observable<Recommendation[]> {
    const params = new HttpParams().set('city', city.trim());
    return this.http.get<Recommendation[]>(`${this.baseUrl}/recommendations`, { params });
  }

  /** GET /api/insights/rules (ADMIN) */
  getRecommendationRules(): Observable<RecommendationRule[]> {
    return this.http.get<RecommendationRule[]>(`${this.baseUrl}/rules`);
  }

  /** POST /api/insights/rules (ADMIN) */
  createRecommendationRule(rule: RecommendationRuleRequest): Observable<RecommendationRule> {
    return this.http.post<RecommendationRule>(`${this.baseUrl}/rules`, rule);
  }

  /** PUT /api/insights/rules/{id} (ADMIN) */
  updateRecommendationRule(
    id: number,
    rule: RecommendationRuleRequest
  ): Observable<RecommendationRule> {
    return this.http.put<RecommendationRule>(`${this.baseUrl}/rules/${id}`, rule);
  }

  /** DELETE /api/insights/rules/{id} (ADMIN) */
  deleteRecommendationRule(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/rules/${id}`);
  }
}
