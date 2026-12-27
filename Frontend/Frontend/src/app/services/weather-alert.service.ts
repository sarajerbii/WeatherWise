import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { silentRequest } from '../core/interceptors/silent-request';
import {
  AlertNotification,
  AlertRule,
  AlertRuleRequest,
  WeatherAlert,
} from '../models/alert.model';

@Injectable({
  providedIn: 'root',
})
export class WeatherAlertService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.alerts}`;

  /** POST /api/alerts/rules */
  createRule(rule: AlertRuleRequest): Observable<AlertRule> {
    return this.http.post<AlertRule>(`${this.baseUrl}/rules`, rule);
  }

  /** GET /api/alerts/rules */
  getMyRules(): Observable<AlertRule[]> {
    return this.http.get<AlertRule[]>(`${this.baseUrl}/rules`);
  }

  /** PUT /api/alerts/rules/{id} */
  updateRule(id: number, rule: AlertRuleRequest): Observable<AlertRule> {
    return this.http.put<AlertRule>(`${this.baseUrl}/rules/${id}`, rule);
  }

  /** DELETE /api/alerts/rules/{id} */
  deleteRule(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/rules/${id}`);
  }

  /** GET /api/alerts */
  getMyAlerts(): Observable<WeatherAlert[]> {
    return this.http.get<WeatherAlert[]>(this.baseUrl);
  }

  /** GET /api/alerts?status=ACTIVE, sans message d'erreur : appel répété en arrière-plan. */
  getActiveAlertsSilently(): Observable<WeatherAlert[]> {
    return this.http.get<WeatherAlert[]>(this.baseUrl, { params: { status: 'ACTIVE' }, context: silentRequest() });
  }

  /** GET /api/alerts/notifications */
  getNotificationHistory(): Observable<AlertNotification[]> {
    return this.http.get<AlertNotification[]>(`${this.baseUrl}/notifications`);
  }

  /** GET /api/alerts/admin/all (ADMIN) */
  getAllAlertsAdmin(): Observable<WeatherAlert[]> {
    return this.http.get<WeatherAlert[]>(`${this.baseUrl}/admin/all`);
  }
}
