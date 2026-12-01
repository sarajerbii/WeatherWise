import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { WeatherObservation } from '../../models/weather.model';
import { WeatherVisualTheme, resolveWeatherTheme } from '../../shared/utils/weather-theme';

@Injectable({ providedIn: 'root' })
export class WeatherThemeService {
  private readonly document = inject(DOCUMENT);

  private readonly _activeCity = signal<string>('Tunis');
  private readonly _activeObservation = signal<WeatherObservation | null>(null);
  private readonly _manualOverride = signal<WeatherVisualTheme | null>(null);

  readonly activeCity = this._activeCity.asReadonly();
  readonly activeObservation = this._activeObservation.asReadonly();

  readonly activeTheme = computed<WeatherVisualTheme>(() => {
    const override = this._manualOverride();
    if (override) return override;
    const obs = this._activeObservation();
    return resolveWeatherTheme(obs?.description, obs?.temperature, {
      timezone: obs?.city?.timezone,
      observedAt: obs?.observedAt,
    });
  });

  constructor() {
    effect(() => {
      const theme = this.activeTheme();
      const root = this.document?.documentElement;
      if (!root) return;
      const v = theme.cssVars;
      root.style.setProperty('--ww-sky-top', v.skyTop);
      root.style.setProperty('--ww-sky-mid', v.skyMid);
      root.style.setProperty('--ww-sky-bottom', v.skyBottom);
      root.style.setProperty('--ww-glow-a', v.glowA);
      root.style.setProperty('--ww-glow-b', v.glowB);
      root.style.setProperty('--ww-accent', v.accent);
      root.style.setProperty('--ww-glass-bg', v.glassBg);
      root.style.setProperty('--ww-glass-border', v.glassBorder);
    });
  }

  setActiveCity(city: string): void {
    const trimmed = city.trim();
    if (trimmed) {
      this._activeCity.set(trimmed);
    }
  }

  applyObservation(obs: WeatherObservation | null): void {
    this._manualOverride.set(null);
    this._activeObservation.set(obs);
    if (obs?.city?.name) {
      this._activeCity.set(obs.city.name);
    } else if (obs?.cityName) {
      this._activeCity.set(obs.cityName);
    }
  }

  setAdminBackdropTheme(): void {
    this._manualOverride.set(
      resolveWeatherTheme('Nuit claire', undefined, { forceDayOnly: false })
    );
  }

  setPreviewTheme(description: string, temperature?: number, forceDayOnly = true): void {
    this._manualOverride.set(
      resolveWeatherTheme(description, temperature, { forceDayOnly })
    );
  }

  clearOverride(): void {
    this._manualOverride.set(null);
  }
}
