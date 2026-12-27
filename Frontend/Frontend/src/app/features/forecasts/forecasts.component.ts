import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CloudRain, RefreshCw, Search } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { Forecast, ForecastComparison } from '../../models/forecast.model';
import { ForecastService } from '../../services/forecast.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { WeatherChartComponent, WeatherChartDataset } from '../../shared/components/weather-chart.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { resolveWeatherTheme } from '../../shared/utils/weather-theme';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

@Component({
  selector: 'ww-forecasts',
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
          <p class="text-xs font-semibold uppercase tracking-wider text-cyan-300">{{ 'Modèles & Tendances' | t }}</p>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Prévisions météorologiques' | t }}</h1>
          <p class="mt-1 text-sm text-sky-100/80">
            {{ 'Prévisions horaires, journalières et comparaison de périodes' | t }}
          </p>
        </div>

        @if (authService.isAdmin()) {
          <button
            type="button"
            (click)="refreshForecasts()"
            [disabled]="refreshing()"
            class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-xs font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
          >
            <lucide-icon [img]="RefreshIcon" class="h-3.5 w-3.5"></lucide-icon>
            {{ refreshing() ? ('Mise à jour...' | t) : ('Actualiser les prévisions' | t) }}
          </button>
        }
      </div>

      <!-- Search & Tab Controls -->
      <div class="ww-glass-panel flex flex-col gap-4 rounded-3xl p-5 sm:flex-row sm:items-center sm:justify-between">
        <form [formGroup]="searchForm" (ngSubmit)="loadForecasts()" class="flex flex-1 gap-2 max-w-md">
          <input
            type="text"
            formControlName="city"
            [placeholder]="'Ville (ex: Tunis)' | t"
            class="ww-glass-input flex-1 rounded-xl px-3.5 py-2.5 text-sm"
          />
          <button
            type="submit"
            class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110"
          >
            <lucide-icon [img]="SearchIcon" class="h-4 w-4"></lucide-icon>
            {{ 'Charger' | t }}
          </button>
        </form>

        <div class="flex items-center gap-1 rounded-2xl border border-white/15 bg-slate-950/45 p-1.5">
          <button
            type="button"
            (click)="activeTab.set('hourly')"
            class="rounded-xl px-4 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'hourly' ? 'bg-gradient-to-r from-sky-400 to-blue-600 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            {{ 'Horaires' | t }}
          </button>
          <button
            type="button"
            (click)="activeTab.set('daily')"
            class="rounded-xl px-4 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'daily' ? 'bg-gradient-to-r from-sky-400 to-blue-600 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            {{ '7 Jours' | t }}
          </button>
          <button
            type="button"
            (click)="activeTab.set('compare')"
            class="rounded-xl px-4 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'compare' ? 'bg-gradient-to-r from-violet-500 to-indigo-600 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            {{ 'Comparer' | t }}
          </button>
        </div>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadForecasts()"></ww-error-state>
      } @else {
        @if (activeTab() === 'hourly') {
          <div class="space-y-6">
            @if (hourly().length > 0) {
              <!-- Horizontal Cards Strip -->
              <div class="ww-glass-panel rounded-3xl p-6">
                <h2 class="mb-4 font-display text-base font-bold text-white">{{ 'Évolution heure par heure' | t }}</h2>
                <div class="ww-scroll-thin flex gap-3 overflow-x-auto pb-2">
                  @for (f of hourly(); track f.id) {
                    <div class="ww-glass-card-interactive flex w-28 shrink-0 flex-col items-center rounded-2xl p-3.5 text-center">
                      <span class="font-mono-tabular text-xs font-semibold text-sky-200">{{ f.period.startTime | date: 'HH:mm' }}</span>
                      <div class="my-2">
                        <ww-weather-scene [kind]="themeFor(f.condition, f.temperatureMax).kind" [size]="38"></ww-weather-scene>
                      </div>
                      <span class="font-mono-tabular text-base font-extrabold text-white">{{ f.temperatureMax | unitTemp }}</span>
                      <span class="mt-1 font-mono-tabular text-[11px] font-semibold text-cyan-300">{{ f.precipitationProbability | number: '1.0-0' }}% {{ 'pluie' | t }}</span>
                    </div>
                  }
                </div>
              </div>

              <div class="ww-glass-panel rounded-3xl p-6">
                <h2 class="mb-4 font-display text-base font-bold text-white">{{ 'Courbe températures & probabilité de pluie' | t }}</h2>
                <ww-weather-chart
                  [labels]="hourlyLabels()"
                  [datasets]="hourlyDatasets()"
                  chartType="line"
                  yAxisSuffix="°"
                  theme="glass"
                  [height]="260"
                ></ww-weather-chart>
              </div>

              <div class="ww-glass-panel overflow-x-auto rounded-3xl">
                <table class="w-full text-start text-sm">
                  <thead class="border-b border-white/15 bg-slate-950/35 text-xs font-semibold text-sky-200">
                    <tr>
                      <th class="px-4 py-3">{{ 'Créneau' | t }}</th>
                      <th class="px-4 py-3">{{ 'Condition' | t }}</th>
                      <th class="px-4 py-3 text-end">{{ 'Min / Max' | t }}</th>
                      <th class="px-4 py-3 text-end">{{ 'Pluie (%)' | t }}</th>
                      <th class="px-4 py-3 text-end">{{ 'Quantité' | t }}</th>
                      <th class="px-4 py-3 text-end">{{ 'Vent' | t }}</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-white/10">
                    @for (f of hourly(); track f.id) {
                      <tr class="hover:bg-white/5">
                        <td class="px-4 py-3 font-mono-tabular text-xs text-sky-200">{{ f.period.startTime | date: 'dd/MM HH:mm' }}</td>
                        <td class="px-4 py-3 font-medium text-white">{{ f.condition | t }}</td>
                        <td class="px-4 py-3 text-end font-mono-tabular text-white">{{ f.temperatureMin | unitTemp: false }} / {{ f.temperatureMax | unitTemp }}</td>
                        <td class="px-4 py-3 text-end font-mono-tabular font-semibold text-cyan-300">{{ f.precipitationProbability | number: '1.0-0' }} %</td>
                        <td class="px-4 py-3 text-end font-mono-tabular text-sky-100">{{ f.precipitationAmount | number: '1.1-1' }} mm</td>
                        <td class="px-4 py-3 text-end font-mono-tabular text-sky-100">{{ f.windSpeed | unitWind }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            } @else {
              <ww-empty-state title="Aucune prévision horaire" description="Vérifiez le nom de la ville ou réessayez plus tard."></ww-empty-state>
            }
          </div>
        }

        @if (activeTab() === 'daily') {
          <div class="space-y-6">
            @if (daily().length > 0) {
              <div class="ww-glass-panel rounded-3xl p-6">
                <h2 class="mb-4 font-display text-base font-bold text-white">{{ 'Prévisions journalières (7 jours)' | t }}</h2>
                <ww-weather-chart
                  [labels]="dailyLabels()"
                  [datasets]="dailyDatasets()"
                  chartType="bar"
                  yAxisSuffix="°"
                  theme="glass"
                  [height]="260"
                ></ww-weather-chart>
              </div>

              <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                @for (day of daily(); track day.id) {
                  @let dayTheme = themeFor(day.condition, day.temperatureMax);
                  <div class="ww-glass-card-interactive rounded-3xl p-5">
                    <div class="flex items-center justify-between">
                      <p class="font-mono-tabular text-xs font-bold text-sky-200">
                        {{ day.period.startTime | date: 'EEE dd/MM' : undefined : i18n.localeTag() }}
                      </p>
                      <ww-weather-scene [kind]="dayTheme.kind" [size]="42"></ww-weather-scene>
                    </div>
                    <p class="mt-2 font-display text-base font-bold text-white">{{ day.condition | t }}</p>
                    <div class="mt-3 flex items-baseline justify-between font-mono-tabular">
                      <span class="text-xl font-extrabold text-amber-300">{{ day.temperatureMax | unitTemp }}</span>
                      <span class="text-xs font-semibold text-sky-200/80">{{ 'Min' | t }} {{ day.temperatureMin | unitTemp }}</span>
                    </div>
                    <div class="mt-3 flex items-center justify-between border-t border-white/15 pt-3 text-xs text-sky-100">
                      <span class="inline-flex items-center gap-1 font-medium text-cyan-300">
                        <lucide-icon [img]="RainIcon" class="h-3.5 w-3.5 text-cyan-300"></lucide-icon>
                        {{ day.precipitationProbability }}% ({{ day.precipitationAmount }} mm)
                      </span>
                      <span class="font-mono-tabular font-semibold text-white">{{ day.windSpeed | unitWind }}</span>
                    </div>
                  </div>
                }
              </div>
            } @else {
              <ww-empty-state title="Aucune prévision journalière" description="Vérifiez le nom de la ville ou réessayez plus tard."></ww-empty-state>
            }
          </div>
        }

        @if (activeTab() === 'compare') {
          <div class="ww-glass-panel rounded-3xl p-6">
            <h2 class="font-display text-base font-bold text-white">{{ 'Comparer deux périodes' | t }}</h2>
            <p class="mt-1 text-xs text-sky-100/75">{{ 'Deux jours parmi les 7 prévus, écart calculé du premier vers le second' | t }}</p>

            <form [formGroup]="compareForm" (ngSubmit)="runComparison()" class="mt-4 flex flex-wrap items-end gap-3">
              <div>
                <label class="block text-xs font-semibold text-sky-200">{{ 'Période A' | t }}</label>
                <input type="date" formControlName="a" class="ww-glass-input mt-1 rounded-xl px-3 py-2 text-sm font-mono-tabular" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-sky-200">{{ 'Période B' | t }}</label>
                <input type="date" formControlName="b" class="ww-glass-input mt-1 rounded-xl px-3 py-2 text-sm font-mono-tabular" />
              </div>
              <button
                type="submit"
                class="rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-5 py-2 text-sm font-semibold text-white shadow-md hover:brightness-110"
              >
                {{ 'Comparer' | t }}
              </button>
            </form>

            @if (comparison()) {
              <div class="mt-6 grid gap-4 sm:grid-cols-3">
                <div class="rounded-2xl border border-sky-300/30 bg-sky-500/20 p-5 text-white">
                  <p class="text-xs font-medium text-sky-200">{{ 'Écart température moyenne' | t }}</p>
                  <p class="mt-1.5 font-mono-tabular text-2xl font-extrabold">
                    {{ comparison()!.averageTempDiff ?? 0 | number: '1.1-1' }} °C
                  </p>
                </div>
                <div class="rounded-2xl border border-amber-300/30 bg-amber-500/20 p-5 text-white">
                  <p class="text-xs font-medium text-amber-200">{{ 'Écart température maximale' | t }}</p>
                  <p class="mt-1.5 font-mono-tabular text-2xl font-extrabold">
                    {{ comparison()!.maxTempDiff ?? 0 | number: '1.1-1' }} °C
                  </p>
                </div>
                <div class="rounded-2xl border border-cyan-300/30 bg-cyan-500/20 p-5 text-white">
                  <p class="text-xs font-medium text-cyan-200">{{ 'Différence précipitations' | t }}</p>
                  <p class="mt-1.5 font-mono-tabular text-2xl font-extrabold">
                    {{ comparison()!.precipitationDiff ?? 0 | number: '1.1-1' }} mm
                  </p>
                </div>
              </div>
            }
          </div>
        }
      }
    </div>
  `,
})
export class ForecastsComponent implements OnInit {
  readonly i18n = inject(TranslationService);
  private readonly fb = inject(FormBuilder);
  private readonly forecastService = inject(ForecastService);
  private readonly toast = inject(NotificationToastService);
  private readonly weatherThemeService = inject(WeatherThemeService);
  readonly authService = inject(AuthService);

  readonly activeTab = signal<'hourly' | 'daily' | 'compare'>('hourly');
  readonly loading = signal(false);
  readonly refreshing = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly hourly = signal<Forecast[]>([]);
  readonly daily = signal<Forecast[]>([]);
  readonly comparison = signal<ForecastComparison | null>(null);

  readonly SearchIcon = Search;
  readonly RefreshIcon = RefreshCw;
  readonly RainIcon = CloudRain;

  readonly searchForm = this.fb.nonNullable.group({
    city: ['Tunis', Validators.required],
  });

  readonly compareForm = this.fb.nonNullable.group({
    a: [new Date().toISOString().slice(0, 10), Validators.required],
    b: [new Date(Date.now() + 6 * 86400000).toISOString().slice(0, 10), Validators.required],
  });

  readonly hourlyLabels = computed(() =>
    this.hourly().map((f) => `${new Date(f.period.startTime).getHours().toString().padStart(2, '0')}h`)
  );

  readonly hourlyDatasets = computed<WeatherChartDataset[]>(() => [
    {
      label: this.i18n.t('Température max (°C)'),
      data: this.hourly().map((f) => f.temperatureMax),
      borderColor: '#38bdf8',
      backgroundColor: 'rgba(56, 189, 248, 0.22)',
      fill: true,
    },
    {
      label: this.i18n.t('Probabilité pluie (%)'),
      data: this.hourly().map((f) => f.precipitationProbability),
      borderColor: '#fbbf24',
      backgroundColor: 'rgba(251, 191, 36, 0.12)',
      fill: false,
    },
  ]);

  readonly dailyLabels = computed(() =>
    this.daily().map((f) => new Date(f.period.startTime).toLocaleDateString(this.i18n.localeTag(), { weekday: 'short', day: '2-digit' }))
  );

  readonly dailyDatasets = computed<WeatherChartDataset[]>(() => [
    {
      label: this.i18n.t('Température max (°C)'),
      data: this.daily().map((f) => f.temperatureMax),
      borderColor: '#38bdf8',
      backgroundColor: 'rgba(56, 189, 248, 0.72)',
    },
    {
      label: this.i18n.t('Température min (°C)'),
      data: this.daily().map((f) => f.temperatureMin),
      borderColor: '#a78bfa',
      backgroundColor: 'rgba(167, 139, 250, 0.72)',
    },
  ]);

  themeFor(condition?: string, temp?: number) {
    return resolveWeatherTheme(condition, temp);
  }

  ngOnInit(): void {
    this.loadForecasts();
  }

  loadForecasts(): void {
    if (this.searchForm.invalid) return;
    const city = this.searchForm.getRawValue().city;
    this.weatherThemeService.setActiveCity(city);
    this.loading.set(true);
    this.errorMessage.set(null);

    this.forecastService.getHourlyForecast(city).subscribe({
      next: (h) => {
        this.hourly.set(h);
        this.forecastService.getDailyForecast(city, 7).subscribe({
          next: (d) => {
            this.daily.set(d);
            this.loading.set(false);
          },
          error: (err) => {
            this.errorMessage.set(err.error?.message || 'Erreur lors du chargement des prévisions journalières.');
            this.loading.set(false);
          },
        });
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || 'Erreur lors du chargement des prévisions horaires.');
        this.loading.set(false);
      },
    });
  }

  runComparison(): void {
    if (this.compareForm.invalid) return;
    const city = this.searchForm.getRawValue().city;
    const { a, b } = this.compareForm.getRawValue();
    this.forecastService.comparePeriods(city, a, b).subscribe({
      next: (res) => {
        const missing = [res.forecastsA.length ? '' : a, res.forecastsB.length ? '' : b].filter(Boolean);
        this.comparison.set(missing.length ? null : res);
        if (missing.length) {
          this.toast.warning('Comparaison impossible', this.i18n.t('Aucune prévision pour : {{days}} (7 jours disponibles).', { days: missing.join(', ') }));
        }
      },
      error: () => this.toast.error('Comparaison impossible', 'Vérifiez les dates choisies ou réessayez plus tard.'),
    });
  }

  refreshForecasts(): void {
    this.refreshing.set(true);
    this.forecastService.refreshForecasts(this.searchForm.getRawValue().city).subscribe({
      next: (res) => {
        this.refreshing.set(false);
        this.toast.success('Prévisions actualisées', res.message || 'Prévisions rafraîchies.');
        this.loadForecasts();
      },
      error: () => this.refreshing.set(false),
    });
  }
}
