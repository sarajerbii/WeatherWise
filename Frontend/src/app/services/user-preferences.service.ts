import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Language, NotificationChannel, TemperatureUnit, WindSpeedUnit } from '../models/enums';
import { UpdateNotificationsRequest, UserPreference } from '../models/preferences.model';

@Injectable({
  providedIn: 'root',
})
export class UserPreferencesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.preferences}`;

  private readonly _preferences = signal<UserPreference>({
    temperatureUnit: TemperatureUnit.CELSIUS,
    windSpeedUnit: WindSpeedUnit.KM_H,
    language: Language.FR,
    notificationChannel: NotificationChannel.EMAIL,
    notificationsEnabled: true,
  });

  readonly preferences = this._preferences.asReadonly();

  /** GET /api/preferences/me */
  getMyPreferences(): Observable<UserPreference> {
    return this.http
      .get<UserPreference>(`${this.baseUrl}/me`)
      .pipe(tap((prefs) => this._preferences.set(prefs)));
  }

  /** PUT /api/preferences/me */
  updateMyPreferences(prefs: UserPreference): Observable<UserPreference> {
    return this.http
      .put<UserPreference>(`${this.baseUrl}/me`, prefs)
      .pipe(tap((updated) => this._preferences.set(updated)));
  }

  /** PATCH /api/preferences/me/notifications */
  toggleNotifications(notificationsEnabled: boolean): Observable<UserPreference> {
    const body: UpdateNotificationsRequest = { notificationsEnabled };
    return this.http
      .patch<UserPreference>(`${this.baseUrl}/me/notifications`, body)
      .pipe(tap((updated) => this._preferences.set(updated)));
  }

  /** GET /api/preferences/{userId} (ADMIN) */
  getUserPreferencesById(userId: string): Observable<UserPreference> {
    return this.http.get<UserPreference>(`${this.baseUrl}/${encodeURIComponent(userId)}`);
  }

  /** DELETE /api/preferences/me */
  resetMyPreferences(): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/me`).pipe(
      tap(() => {
        this._preferences.set({
          temperatureUnit: TemperatureUnit.CELSIUS,
          windSpeedUnit: WindSpeedUnit.KM_H,
          language: Language.FR,
          notificationChannel: NotificationChannel.EMAIL,
          notificationsEnabled: true,
        });
      })
    );
  }
}
