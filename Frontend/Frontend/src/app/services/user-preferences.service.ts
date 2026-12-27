import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, of, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { silentRequest } from '../core/interceptors/silent-request';
import { Language, TemperatureUnit, WindSpeedUnit } from '../models/enums';
import { UpdateNotificationsRequest, UserPreference } from '../models/preferences.model';

const LANGUAGE_KEY = 'ww_language';

/** Dernière langue choisie : appliquée dès l'ouverture, avant la réponse de User-Preferences-Service. */
function savedLanguage(): Language {
  const saved = localStorage.getItem(LANGUAGE_KEY) as Language | null;
  return saved && Object.values(Language).includes(saved) ? saved : Language.FR;
}

@Injectable({
  providedIn: 'root',
})
export class UserPreferencesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.preferences}`;

  private readonly _preferences = signal<UserPreference>({
    temperatureUnit: TemperatureUnit.CELSIUS,
    windSpeedUnit: WindSpeedUnit.KM_H,
    language: savedLanguage(),
    notificationsEnabled: true,
  });

  readonly preferences = this._preferences.asReadonly();

  /** GET /api/preferences/me */
  getMyPreferences(): Observable<UserPreference> {
    return this.http
      .get<UserPreference>(`${this.baseUrl}/me`)
      .pipe(tap((prefs) => this.apply(prefs)));
  }

  /** Au démarrage d'un espace : applique langue et unités ; sans profil accessible, les valeurs actuelles restent. */
  loadForSession(): Observable<UserPreference | null> {
    return this.http.get<UserPreference>(`${this.baseUrl}/me`, { context: silentRequest() }).pipe(
      tap((prefs) => this.apply(prefs)),
      catchError(() => of(null))
    );
  }

  private apply(prefs: UserPreference): void {
    this._preferences.set(prefs);
    localStorage.setItem(LANGUAGE_KEY, prefs.language);
  }

  /** PUT /api/preferences/me */
  updateMyPreferences(prefs: UserPreference): Observable<UserPreference> {
    return this.http
      .put<UserPreference>(`${this.baseUrl}/me`, prefs)
      .pipe(tap((updated) => this.apply(updated)));
  }

  /** PATCH /api/preferences/me/notifications */
  toggleNotifications(notificationsEnabled: boolean): Observable<UserPreference> {
    const body: UpdateNotificationsRequest = { notificationsEnabled };
    return this.http
      .patch<UserPreference>(`${this.baseUrl}/me/notifications`, body)
      .pipe(tap((updated) => this.apply(updated)));
  }

  /** GET /api/preferences/{userId} (ADMIN) */
  getUserPreferencesById(userId: string): Observable<UserPreference> {
    return this.http.get<UserPreference>(`${this.baseUrl}/${encodeURIComponent(userId)}`);
  }

  /** DELETE /api/preferences/me */
  resetMyPreferences(): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/me`).pipe(
      tap(() => {
        this.apply({
          temperatureUnit: TemperatureUnit.CELSIUS,
          windSpeedUnit: WindSpeedUnit.KM_H,
          language: Language.FR,
          notificationsEnabled: true,
        });
      })
    );
  }
}
