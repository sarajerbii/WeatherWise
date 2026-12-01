import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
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
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.insights}`;

  /** POST /api/insights/comfort */
  calculateComfortIndex(metrics: WeatherMetricsInput): Observable<ComfortIndexResponse> {
    return this.http.post<ComfortIndexResponse>(`${this.baseUrl}/comfort`, metrics);
  }

  /** POST /api/insights/risk */
  assessRiskLevel(metrics: WeatherMetricsInput): Observable<RiskAssessmentResponse> {
    return this.http.post<RiskAssessmentResponse>(`${this.baseUrl}/risk`, metrics);
  }

  /** GET /api/insights/recommendations?city= */
  getRecommendationsForCity(city: string): Observable<Recommendation[]> {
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
