import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Compass, Droplets, Gauge, MapPin, RefreshCw, Search, Wind } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { localInputValue } from '../../core/api/mappers';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { WeatherObservation } from '../../models/weather.model';
import { WeatherDataService } from '../../services/weather-data.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { WeatherChartComponent, WeatherChartDataset } from '../../shared/components/weather-chart.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { formatCityLocalTime, resolveWeatherTheme } from '../../shared/utils/weather-theme';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

@Component({
  selector: 'ww-current-weather',
  standalone: true,
  imports: [
    TranslatePipe,
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    LucideAngularModule,
    UnitTempPipe,
    UnitWindPipe,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
    WeatherChartComponent,
    WeatherSceneComponent,
  ],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wider text-sky-300">{{ 'Observation atmosphérique' | t }}</p>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Météo actuelle & Historique' | t }}</h1>
          <p class="mt-1 text-sm text-sky-100/80">
            {{ 'Conditions en temps réel et évolution récente' | t }}
          </p>
        </div>

        @if (authService.isAdmin()) {
          <button
            type="button"
            (click)="forceRefresh()"
            [disabled]="refreshing()"
            class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-xs font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
          >
            <lucide-icon [img]="RefreshIcon" class="h-3.5 w-3.5"></lucide-icon>
            {{ refreshing() ? ('Actualisation...' | t) : ('Actualiser les données' | t) }}
          </button>
        }
      </div>

      <!-- Search Modes: City or GPS Coordinates -->
      <div class="grid gap-5 lg:grid-cols-2">
        <form [formGroup]="cityForm" (ngSubmit)="searchByCity()" class="ww-glass-panel rounded-3xl p-5">
          <h2 class="font-display text-sm font-bold text-white">{{ 'Recherche par nom de ville' | t }}</h2>
          <div class="mt-3 flex gap-2">
            <input
              type="text"
              formControlName="city"
              [placeholder]="'Ex: Tunis, Paris, Sousse' | t"
              class="ww-glass-input flex-1 rounded-xl px-3.5 py-2.5 text-sm"
            />
            <button
              type="submit"
              [disabled]="cityForm.invalid"
              class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="SearchIcon" class="h-4 w-4"></lucide-icon>
              {{ 'Consulter' | t }}
            </button>
          </div>
        </form>

        <form [formGroup]="coordsForm" (ngSubmit)="searchByCoords()" class="ww-glass-panel rounded-3xl p-5">
          <h2 class="font-display text-sm font-bold text-white">{{ 'Recherche par coordonnées GPS' | t }}</h2>
          <div class="mt-3 flex flex-wrap gap-2">
            <input
              type="number"
              step="any"
              formControlName="lat"
              [placeholder]="'Latitude (36.80)' | t"
              class="ww-glass-input w-32 flex-1 rounded-xl px-3 py-2.5 text-sm font-mono-tabular"
            />
            <input
              type="number"
              step="any"
              formControlName="lon"
              [placeholder]="'Longitude (10.18)' | t"
              class="ww-glass-input w-32 flex-1 rounded-xl px-3 py-2.5 text-sm font-mono-tabular"
            />
            <button
              type="submit"
              [disabled]="coordsForm.invalid"
              class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="PinIcon" class="h-4 w-4"></lucide-icon>
              {{ 'Localiser' | t }}
            </button>
          </div>
        </form>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="searchByCity()"></ww-error-state>
      } @else if (current()) {
        <div
          class="ww-glass-panel-strong relative overflow-hidden rounded-3xl bg-gradient-to-br p-7 text-white"
          [class]="weatherTheme().heroGradient"
        >
          <div class="relative flex flex-wrap items-center justify-between gap-6 border-b border-white/15 pb-6">
            <div>
              <p class="text-xs font-semibold uppercase tracking-wider" [class]="weatherTheme().accentText">
                {{ weatherTheme().label | t }}
              </p>
              <h2 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">
                {{ current()!.city?.name || cityForm.value.city }}
                @if (current()!.city?.country) {
                  <span class="font-normal text-white/80">· {{ current()!.city?.country }}</span>
                }
              </h2>
              <p class="mt-1 text-base font-medium text-white/95">{{ current()!.description | t }}</p>
              <p class="mt-1 font-mono-tabular text-xs text-sky-100/80">
                {{ 'Heure locale' | t }} : {{ localTimeLabel() }} · {{ 'Relevé' | t }} {{ current()!.observedAt | date: 'dd/MM/yyyy HH:mm' }}
              </p>
            </div>

            <div class="flex items-center gap-4">
              <div class="flex h-20 w-20 items-center justify-center rounded-2xl border border-white/20 bg-white/10 p-2 backdrop-blur-md">
                <ww-weather-scene [kind]="weatherTheme().kind" [size]="72"></ww-weather-scene>
              </div>
              <p class="font-display text-5xl font-extrabold text-white tabular-nums">
                {{ current()!.temperature | unitTemp }}
              </p>
            </div>
          </div>

          <div class="relative mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-4">
              <div class="flex items-center gap-2 text-xs font-semibold text-cyan-200">
                <lucide-icon [img]="DropletsIcon" class="h-4 w-4 text-cyan-300"></lucide-icon>
                {{ 'Humidité' | t }}
              </div>
              <p class="mt-2 font-mono-tabular text-2xl font-extrabold text-white">{{ current()!.humidity | number: '1.0-0' }} %</p>
            </div>
            <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-4">
              <div class="flex items-center gap-2 text-xs font-semibold text-violet-200">
                <lucide-icon [img]="GaugeIcon" class="h-4 w-4 text-violet-300"></lucide-icon>
                {{ 'Pression' | t }}
              </div>
              <p class="mt-2 font-mono-tabular text-2xl font-extrabold text-white">{{ current()!.pressure | number: '1.0-0' }} hPa</p>
            </div>
            <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-4">
              <div class="flex items-center gap-2 text-xs font-semibold text-sky-200">
                <lucide-icon [img]="WindIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                {{ 'Vent' | t }}
              </div>
              <p class="mt-2 font-mono-tabular text-2xl font-extrabold text-white">{{ current()!.windSpeed | unitWind }}</p>
            </div>
            <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-4">
              <div class="flex items-center gap-2 text-xs font-semibold text-amber-200">
                <lucide-icon [img]="CompassIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                {{ 'Direction' | t }}
              </div>
              <p class="mt-2 font-mono-tabular text-2xl font-extrabold text-white">{{ current()!.windDirection | number: '1.0-0' }}°</p>
            </div>
          </div>
        </div>
      }

      <!-- History Section -->
      <div class="ww-glass-panel rounded-3xl p-6">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h2 class="font-display text-lg font-bold text-white">{{ 'Historique des observations' | t }}</h2>
            <p class="text-xs text-sky-100/75">{{ 'Choisissez la période à afficher' | t }}</p>
          </div>
          <form [formGroup]="historyForm" (ngSubmit)="loadHistory()" class="flex flex-wrap items-center gap-2">
            <input type="datetime-local" formControlName="from" class="ww-glass-input rounded-xl px-3 py-1.5 text-xs font-mono-tabular" />
            <input type="datetime-local" formControlName="to" class="ww-glass-input rounded-xl px-3 py-1.5 text-xs font-mono-tabular" />
            <button type="submit" class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-1.5 text-xs font-semibold text-white shadow-sm hover:brightness-110">
              {{ 'Filtrer' | t }}
            </button>
          </form>
        </div>

        <div class="mt-6">
          @if (history().length > 0) {
            <ww-weather-chart
              [labels]="historyLabels()"
              [datasets]="historyDatasets()"
              chartType="line"
              yAxisSuffix="°"
              theme="glass"
              [height]="240"
            ></ww-weather-chart>
          } @else {
            <ww-empty-state
              title="Aucun historique sur cette période"
              description="Essayez une période plus large."
            ></ww-empty-state>
          }
        </div>
      </div>
    </div>
  `,
})
export class CurrentWeatherComponent implements OnInit {
  readonly i18n = inject(TranslationService);
  private readonly fb = inject(FormBuilder);
  private readonly weatherService = inject(WeatherDataService);
  private readonly toast = inject(NotificationToastService);
  private readonly weatherThemeService = inject(WeatherThemeService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly refreshing = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly current = signal<WeatherObservation | null>(null);
  readonly history = signal<WeatherObservation[]>([]);

  readonly SearchIcon = Search;
  readonly PinIcon = MapPin;
  readonly RefreshIcon = RefreshCw;
  readonly DropletsIcon = Droplets;
  readonly GaugeIcon = Gauge;
  readonly WindIcon = Wind;
  readonly CompassIcon = Compass;

  readonly cityForm = this.fb.nonNullable.group({
    city: ['Tunis', Validators.required],
  });

  readonly coordsForm = this.fb.nonNullable.group({
    lat: [36.8065, [Validators.required]],
    lon: [10.1815, [Validators.required]],
  });

  readonly historyForm = this.fb.nonNullable.group({
    from: [localInputValue(-86400000), Validators.required],
    to: [localInputValue(), Validators.required],
  });

  readonly weatherTheme = computed(() => {
    const obs = this.current();
    return resolveWeatherTheme(obs?.description, obs?.temperature, {
      timezone: obs?.city?.timezone,
      observedAt: obs?.observedAt,
    });
  });

  readonly localTimeLabel = computed(() => {
    const obs = this.current();
    return formatCityLocalTime(obs?.city?.timezone, obs?.observedAt, this.i18n.localeTag());
  });

  readonly historyLabels = computed(() =>
    this.history().map((obs) => new Date(obs.observedAt).toLocaleTimeString(this.i18n.localeTag(), { hour: '2-digit', minute: '2-digit' }))
  );

  readonly historyDatasets = computed<WeatherChartDataset[]>(() => [
    {
      label: this.i18n.t('Température relevée (°C)'),
      data: this.history().map((obs) => obs.temperature),
      borderColor: '#38bdf8',
      backgroundColor: 'rgba(56, 189, 248, 0.22)',
      fill: true,
    },
  ]);

  ngOnInit(): void {
    this.searchByCity();
  }

  searchByCity(): void {
    if (this.cityForm.invalid) return;
    const city = this.cityForm.getRawValue().city;
    this.loading.set(true);
    this.errorMessage.set(null);

    this.weatherService.getCurrentByCity(city).subscribe({
      next: (obs) => {
        this.current.set(obs);
        this.weatherThemeService.applyObservation(obs);
        this.loading.set(false);
        this.loadHistory();
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || 'Impossible de charger les observations pour cette ville.');
        this.loading.set(false);
      },
    });
  }

  searchByCoords(): void {
    if (this.coordsForm.invalid) return;
    const { lat, lon } = this.coordsForm.getRawValue();
    this.loading.set(true);
    this.errorMessage.set(null);

    this.weatherService.getCurrentByCoords(lat, lon).subscribe({
      next: (obs) => {
        this.current.set(obs);
        this.weatherThemeService.applyObservation(obs);
        if (obs.city?.name) {
          this.cityForm.patchValue({ city: obs.city.name });
        }
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || 'Erreur lors de la recherche par coordonnées.');
        this.loading.set(false);
      },
    });
  }

  loadHistory(): void {
    const city = this.cityForm.getRawValue().city;
    const { from, to } = this.historyForm.getRawValue();
    this.weatherService.getHistory(city, from, to).subscribe({
      next: (list) => this.history.set(list),
      error: () => this.history.set([]),
    });
  }

  forceRefresh(): void {
    this.refreshing.set(true);
    this.weatherService.refreshObservations(this.cityForm.getRawValue().city).subscribe({
      next: (res) => {
        this.refreshing.set(false);
        this.toast.success('Météo actualisée', res.message || 'Cache météo rafraîchi.');
        this.searchByCity();
      },
      error: () => this.refreshing.set(false),
    });
  }
}
