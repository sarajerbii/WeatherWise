import { Injectable, inject } from '@angular/core';
import { EMPTY, Subscription, catchError, exhaustMap, timer } from 'rxjs';
import { WeatherAlert } from '../../models/alert.model';
import { UserPreferencesService } from '../../services/user-preferences.service';
import { WeatherAlertService } from '../../services/weather-alert.service';
import { AuthService } from '../auth/auth.service';
import { NotificationToastService } from './notification-toast.service';
import { TranslationService } from './translation.service';

const POLL_MS = 20_000;
const MAX_POPUPS = 3;

/**
 * Notifications pop-up : cherche les nouvelles alertes actives de l'utilisateur toutes les 20 secondes.
 * Chaque alerte n'est affichée qu'une fois (identifiants mémorisés par compte dans le navigateur).
 */
@Injectable({ providedIn: 'root' })
export class AlertPopupService {
  private readonly alerts = inject(WeatherAlertService);
  private readonly auth = inject(AuthService);
  private readonly prefs = inject(UserPreferencesService);
  private readonly toast = inject(NotificationToastService);
  private readonly i18n = inject(TranslationService);
  private polling?: Subscription;

  start(): void {
    this.stop();
    this.polling = timer(0, POLL_MS)
      .pipe(exhaustMap(() => this.alerts.getActiveAlertsSilently().pipe(catchError(() => EMPTY))))
      .subscribe((list) => this.notify(list));
  }

  stop(): void {
    this.polling?.unsubscribe();
    this.polling = undefined;
  }

  private notify(active: WeatherAlert[]): void {
    const key = `ww_seen_alerts_${this.auth.user()?.sub ?? ''}`;
    const seen = new Set<number>(JSON.parse(localStorage.getItem(key) ?? '[]'));
    const fresh = active.filter((a) => !seen.has(a.id));
    // Les alertes terminées sortent de la liste : elle ne grossit pas
    localStorage.setItem(key, JSON.stringify(active.map((a) => a.id)));
    if (!fresh.length || !this.prefs.preferences().notificationsEnabled) return;

    for (const alert of fresh.slice(0, MAX_POPUPS)) {
      const place = alert.cityName ?? alert.city?.name;
      this.toast.show(
        alert.severity === 'CRITICAL' ? 'error' : alert.severity === 'WARNING' ? 'warning' : 'info',
        [this.i18n.t('Alerte météo'), this.i18n.t(alert.severity), place].filter(Boolean).join(' · '),
        this.i18n.alertText(alert),
        12_000
      );
    }
    if (fresh.length > MAX_POPUPS) {
      this.toast.info(this.i18n.t('{{n}} autres alertes actives', { n: fresh.length - MAX_POPUPS }));
    }
  }
}
