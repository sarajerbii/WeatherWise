import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RotateCcw, Save, Settings } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { Language, NotificationChannel, TemperatureUnit, WindSpeedUnit } from '../../models/enums';
import { UserPreferencesService } from '../../services/user-preferences.service';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';

@Component({
  selector: 'ww-preferences',
  standalone: true,
  imports: [ReactiveFormsModule, LucideAngularModule, LoadingSkeletonComponent, ErrorStateComponent],
  template: `
    <div class="mx-auto max-w-3xl space-y-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-sky-300">Personnalisation</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">Préférences utilisateur</h1>
        <p class="mt-1 text-sm text-sky-100/80">
          Unités, langue et canal de notification (<code class="font-mono text-xs text-sky-200">/api/preferences/me</code>)
        </p>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadPreferences()"></ww-error-state>
      } @else {
        <form [formGroup]="form" (ngSubmit)="save()" class="ww-glass-panel rounded-3xl p-7 space-y-6">
          <div class="grid gap-5 sm:grid-cols-2">
            <div>
              <label class="block text-xs font-semibold text-sky-200">Unité de température</label>
              <select formControlName="temperatureUnit" class="ww-glass-input mt-1.5 w-full rounded-xl px-3.5 py-2.5 text-sm">
                <option [value]="TemperatureUnit.CELSIUS">Celsius (°C)</option>
                <option [value]="TemperatureUnit.FAHRENHEIT">Fahrenheit (°F)</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-semibold text-sky-200">Unité de vitesse du vent</label>
              <select formControlName="windSpeedUnit" class="ww-glass-input mt-1.5 w-full rounded-xl px-3.5 py-2.5 text-sm">
                <option [value]="WindSpeedUnit.KM_H">Kilomètres par heure (km/h)</option>
                <option [value]="WindSpeedUnit.M_S">Mètres par seconde (m/s)</option>
                <option [value]="WindSpeedUnit.MPH">Miles par heure (mph)</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-semibold text-sky-200">Langue de l’interface</label>
              <select formControlName="language" class="ww-glass-input mt-1.5 w-full rounded-xl px-3.5 py-2.5 text-sm">
                <option [value]="Language.FR">Français (FR)</option>
                <option [value]="Language.EN">English (EN)</option>
                <option [value]="Language.AR">العربية (AR)</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-semibold text-sky-200">Canal de notification</label>
              <select formControlName="notificationChannel" class="ww-glass-input mt-1.5 w-full rounded-xl px-3.5 py-2.5 text-sm">
                <option [value]="NotificationChannel.EMAIL">E-mail (SMTP actif)</option>
                <option [value]="NotificationChannel.SMS">SMS (extensible)</option>
                <option [value]="NotificationChannel.PUSH">Notification Push (extensible)</option>
              </select>
            </div>
          </div>

          <div class="flex items-center justify-between rounded-2xl border border-white/15 bg-white/5 px-5 py-4">
            <div>
              <p class="text-sm font-bold text-white">Activation des notifications d’alerte</p>
              <p class="text-xs text-sky-100/75">Utilise PATCH /api/preferences/me/notifications en mise à jour instantanée</p>
            </div>
            <input
              type="checkbox"
              formControlName="notificationsEnabled"
              (change)="quickToggleNotifications()"
              class="h-5 w-5 rounded border-white/30 bg-white/10 text-sky-400"
            />
          </div>

          <div class="flex flex-wrap items-center justify-between gap-3 border-t border-white/15 pt-4">
            <button
              type="button"
              (click)="resetProfile()"
              class="inline-flex items-center gap-2 rounded-xl border border-rose-400/35 bg-rose-500/20 px-4 py-2 text-xs font-semibold text-rose-100 transition-colors hover:bg-rose-500/35"
            >
              <lucide-icon [img]="ResetIcon" class="h-3.5 w-3.5"></lucide-icon>
              Réinitialiser mon profil
            </button>

            <button
              type="submit"
              [disabled]="saving() || form.invalid"
              class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-5 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="SaveIcon" class="h-4 w-4"></lucide-icon>
              {{ saving() ? 'Enregistrement...' : 'Enregistrer les préférences' }}
            </button>
          </div>
        </form>
      }
    </div>
  `,
})
export class PreferencesComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly prefsService = inject(UserPreferencesService);
  private readonly toast = inject(NotificationToastService);

  readonly TemperatureUnit = TemperatureUnit;
  readonly WindSpeedUnit = WindSpeedUnit;
  readonly Language = Language;
  readonly NotificationChannel = NotificationChannel;

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly SettingsIcon = Settings;
  readonly SaveIcon = Save;
  readonly ResetIcon = RotateCcw;

  readonly form = this.fb.nonNullable.group({
    temperatureUnit: [TemperatureUnit.CELSIUS, Validators.required],
    windSpeedUnit: [WindSpeedUnit.KM_H, Validators.required],
    language: [Language.FR, Validators.required],
    notificationChannel: [NotificationChannel.EMAIL, Validators.required],
    notificationsEnabled: [true],
  });

  ngOnInit(): void {
    this.loadPreferences();
  }

  loadPreferences(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.prefsService.getMyPreferences().subscribe({
      next: (prefs) => {
        this.form.patchValue(prefs);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || 'Impossible de récupérer vos préférences utilisateur.');
        this.loading.set(false);
      },
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving.set(true);
    this.prefsService.updateMyPreferences(this.form.getRawValue()).subscribe({
      next: () => {
        this.saving.set(false);
        this.toast.success('Préférences enregistrées', 'Vos unités et paramètres de notification ont été mis à jour.');
      },
      error: () => this.saving.set(false),
    });
  }

  quickToggleNotifications(): void {
    const enabled = this.form.getRawValue().notificationsEnabled;
    this.prefsService.toggleNotifications(enabled).subscribe({
      next: () => {
        this.toast.info(enabled ? 'Notifications activées' : 'Notifications suspendues');
      },
    });
  }

  resetProfile(): void {
    this.prefsService.resetMyPreferences().subscribe({
      next: () => {
        this.loadPreferences();
        this.toast.success('Profil réinitialisé');
      },
    });
  }
}
