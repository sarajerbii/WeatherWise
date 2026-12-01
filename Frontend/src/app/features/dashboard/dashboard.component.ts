import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  AlertTriangle,
  Bell,
  Clock,
  CloudRain,
  CloudSun,
  Compass,
  Droplets,
  Gauge,
  Info,
  Lightbulb,
  MapPin,
  RefreshCw,
  Search,
  ShieldAlert,
  Star,
  Thermometer,
  Wind,
} from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { WeatherAlert } from '../../models/alert.model';
import { FavoriteCity } from '../../models/city.model';
import { Forecast } from '../../models/forecast.model';
import { Recommendation } from '../../models/insights.model';
import { WeatherObservation } from '../../models/weather.model';
import { CityFavoritesService } from '../../services/city-favorites.service';
import { ForecastService } from '../../services/forecast.service';
import { UserPreferencesService } from '../../services/user-preferences.service';
import { WeatherAlertService } from '../../services/weather-alert.service';
import { WeatherDataService } from '../../services/weather-data.service';
import { WeatherInsightsService } from '../../services/weather-insights.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { RiskLabelComponent } from '../../shared/components/risk-label.component';
import { WeatherChartComponent, WeatherChartDataset } from '../../shared/components/weather-chart.component';
import {
  WeatherMapComponent,
  WeatherMapMarker,
  cityToMapMarker,
} from '../../shared/components/weather-map.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { formatCityLocalTime, resolveWeatherTheme } from '../../shared/utils/weather-theme';

@Component({
  selector: 'ww-dashboard',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    RouterLink,
    LucideAngularModule,
    UnitTempPipe,
    UnitWindPipe,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
    RiskLabelComponent,
    WeatherChartComponent,
    WeatherSceneComponent,
    WeatherMapComponent,
  ],
  template: `
    <div class="space-y-6">
      <!-- Page Header + City Switcher -->
      <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wider text-sky-300">
            Immersive Weather Dashboard · Spring Cloud Gateway
          </p>
          <h1 class="mt-1 font-display text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
            Météo en direct · <span [class]="weatherTheme().accentText">{{ selectedCity() }}</span>
          </h1>
          <p class="mt-1 text-sm text-sky-100/80">
            Conditions atmosphériques, carte interactive, prévisions et alertes en temps réel
          </p>
        </div>

        <form (ngSubmit)="onCitySubmit()" class="flex flex-wrap items-center gap-2">
          <div class="relative">
            <lucide-icon [img]="SearchIcon" class="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-sky-300"></lucide-icon>
            <input
              type="text"
              [formControl]="cityControl"
              placeholder="Changer de ville (ex: Tunis)"
              class="ww-glass-input w-56 rounded-xl py-2.5 pl-9 pr-3 text-sm"
            />
          </div>
          <button
            type="submit"
            class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 whitespace-nowrap"
          >
            Actualiser
          </button>
          <button
            type="button"
            (click)="loadDashboard()"
            class="ww-glass-panel rounded-xl p-2.5 text-sky-100 transition-all duration-200 hover:-translate-y-0.5 hover:bg-white/15"
            title="Recharger"
            aria-label="Recharger le tableau de bord"
          >
            <lucide-icon [img]="RefreshIcon" class="h-4 w-4"></lucide-icon>
          </button>
        </form>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state
          [title]="'Impossible de charger les données pour ' + selectedCity()"
          [message]="errorMessage()!"
          (retry)="loadDashboard()"
        ></ww-error-state>
      } @else if (observation()) {
        <!-- Top Row: Current Weather Glass Hero + Interactive Weather Map -->
        <div class="grid gap-6 lg:grid-cols-12">
          <!-- Main Current Weather Panel -->
          <div
            class="ww-glass-panel-strong relative flex flex-col justify-between overflow-hidden rounded-3xl bg-gradient-to-br p-6 text-white sm:p-7 lg:col-span-6"
            [class]="weatherTheme().heroGradient"
          >
            <div class="pointer-events-none absolute -right-12 -top-12 h-48 w-48 rounded-full bg-white/10 blur-2xl"></div>

            <div class="relative flex flex-wrap items-start justify-between gap-4">
              <div>
                <p class="inline-flex items-center gap-1.5 text-xs font-semibold tracking-wide text-sky-100">
                  <lucide-icon [img]="PinIcon" class="h-3.5 w-3.5" [class]="weatherTheme().accentText"></lucide-icon>
                  {{ observation()!.city?.name || selectedCity() }}
                  @if (observation()!.city?.country) {
                    · {{ observation()!.city?.country }}
                  }
                </p>

                <p class="mt-1.5 flex items-center gap-1.5 font-mono-tabular text-xs text-sky-100/80">
                  <lucide-icon [img]="ClockIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
                  Heure locale : {{ localTimeLabel() }}
                </p>

                <div class="mt-4 flex items-baseline gap-4">
                  <p class="font-display text-5xl font-extrabold tracking-tight tabular-nums sm:text-6xl">
                    {{ observation()!.temperature | unitTemp }}
                  </p>
                  <div>
                    <p class="text-base font-bold text-white">
                      {{ observation()!.description }}
                    </p>
                    <p class="text-xs font-medium" [class]="weatherTheme().accentText">
                      Ambiance : {{ weatherTheme().label }}
                    </p>
                  </div>
                </div>
              </div>

              <div class="flex h-24 w-24 shrink-0 items-center justify-center rounded-3xl border border-white/20 bg-white/10 p-2 backdrop-blur-md shadow-inner">
                <ww-weather-scene [kind]="weatherTheme().kind" [size]="84"></ww-weather-scene>
              </div>
            </div>

            <!-- 4 Glass Sub-Metrics Grid inside Hero -->
            <div class="relative mt-7 grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-3.5">
                <p class="flex items-center gap-1.5 text-[11px] font-semibold text-sky-200/85">
                  <lucide-icon [img]="ThermometerIcon" class="h-3.5 w-3.5 text-amber-300"></lucide-icon>
                  Ressenti
                </p>
                <p class="mt-1.5 font-mono-tabular text-lg font-extrabold text-white">
                  @if (comfortIndex() !== null) {
                    {{ comfortIndex()! | unitTemp }}
                  } @else if (observation()!.feelsLike !== undefined) {
                    {{ observation()!.feelsLike! | unitTemp }}
                  } @else {
                    —
                  }
                </p>
              </div>

              <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-3.5">
                <p class="flex items-center gap-1.5 text-[11px] font-semibold text-sky-200/85">
                  <lucide-icon [img]="DropletsIcon" class="h-3.5 w-3.5 text-cyan-300"></lucide-icon>
                  Humidité
                </p>
                <p class="mt-1.5 font-mono-tabular text-lg font-extrabold text-white">
                  {{ observation()!.humidity | number: '1.0-0' }} %
                </p>
              </div>

              <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-3.5">
                <p class="flex items-center gap-1.5 text-[11px] font-semibold text-sky-200/85">
                  <lucide-icon [img]="WindIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
                  Vent ({{ windCardinal(observation()!.windDirection) }})
                </p>
                <p class="mt-1.5 font-mono-tabular text-lg font-extrabold text-white">
                  {{ observation()!.windSpeed | unitWind }}
                </p>
              </div>

              <div class="rounded-2xl border border-white/15 bg-slate-950/35 p-3.5">
                <p class="flex items-center gap-1.5 text-[11px] font-semibold text-sky-200/85">
                  <lucide-icon [img]="GaugeIcon" class="h-3.5 w-3.5 text-violet-300"></lucide-icon>
                  Pression
                </p>
                <p class="mt-1.5 font-mono-tabular text-lg font-extrabold text-white">
                  {{ observation()!.pressure | number: '1.0-0' }} hPa
                </p>
              </div>
            </div>

            <div class="relative mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-white/15 pt-3 text-xs text-sky-100/80">
              <span class="inline-flex items-center gap-1.5">
                <lucide-icon [img]="RainIcon" class="h-3.5 w-3.5 text-cyan-300"></lucide-icon>
                Risque pluie proche : <strong class="font-mono-tabular text-white">{{ nextPrecipProbability() | number: '1.0-0' }}%</strong>
                ({{ nextPrecipAmount() | number: '1.1-1' }} mm)
              </span>
              <span class="font-mono-tabular">
                Relevé : {{ observation()!.observedAt | date: 'dd/MM · HH:mm' }}
              </span>
            </div>
          </div>

          <!-- Interactive Atmospheric Weather Map -->
          <div class="lg:col-span-6">
            <ww-weather-map
              [markers]="mapMarkers()"
              [activeLatitude]="observation()!.city?.latitude"
              [activeLongitude]="observation()!.city?.longitude"
              (citySelected)="selectCity($event.name)"
              (coordsSelected)="loadByCoordinates($event)"
            ></ww-weather-map>
          </div>
        </div>

        <!-- Favorite Cities Floating Weather Strip -->
        @if (favorites().length > 0) {
          <div class="ww-glass-panel rounded-3xl p-5 sm:p-6">
            <div class="mb-4 flex items-center justify-between">
              <div>
                <h2 class="font-display text-base font-bold text-white">Villes favorites en direct</h2>
                <p class="text-xs text-sky-100/75">Sélectionnez une ville pour basculer l’atmosphère et les prévisions</p>
              </div>
              <a routerLink="/favorites" class="text-xs font-semibold text-sky-300 hover:text-white hover:underline">
                Gérer les favoris →
              </a>
            </div>

            <div class="grid gap-3.5 sm:grid-cols-2 lg:grid-cols-3">
              @for (fav of favorites(); track fav.id) {
                @let favObs = favoriteWeatherMap()[fav.city.name];
                @let favTheme = themeFor(favObs?.description, favObs?.temperature, fav.city.timezone, favObs?.observedAt);
                @let isSelected = selectedCity().toLowerCase() === fav.city.name.toLowerCase();
                <button
                  type="button"
                  (click)="selectCity(fav.city.name)"
                  class="ww-glass-card-interactive flex items-center justify-between gap-4 rounded-2xl p-4 text-left text-white"
                  [class]="isSelected ? 'ring-2 ring-amber-300/80 bg-white/15' : ''"
                >
                  <div class="min-w-0">
                    <p class="flex items-center gap-1.5 text-[11px] font-semibold text-sky-200">
                      <lucide-icon [img]="StarIcon" class="h-3.5 w-3.5 text-amber-300"></lucide-icon>
                      {{ fav.city.country }}
                    </p>
                    <h3 class="mt-0.5 truncate font-display text-base font-bold text-white">{{ fav.alias || fav.city.name }}</h3>
                    @if (favObs) {
                      <p class="mt-0.5 truncate text-xs text-sky-100/85">{{ favObs.description }}</p>
                      <p class="mt-1.5 font-mono-tabular text-[11px] text-sky-200/80">
                        Hum. {{ favObs.humidity }}% · Vent {{ favObs.windSpeed | unitWind }}
                      </p>
                    } @else {
                      <p class="mt-1.5 text-xs text-sky-200/70">Cliquer pour inspecter</p>
                    }
                  </div>

                  <div class="flex shrink-0 flex-col items-end">
                    <ww-weather-scene [kind]="favTheme.kind" [size]="44"></ww-weather-scene>
                    @if (favObs) {
                      <span class="mt-1 font-display text-2xl font-extrabold tabular-nums text-white">
                        {{ favObs.temperature | unitTemp }}
                      </span>
                    }
                  </div>
                </button>
              }
            </div>
          </div>
        }

        <!-- Forecast Section with Hourly / 7-Day Toggle + Weather Summary Chart -->
        <div class="ww-glass-panel rounded-3xl p-5 sm:p-6">
          <div class="mb-5 flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 class="font-display text-lg font-bold text-white">
                Prévisions & Synthèse météorologique
              </h2>
              <p class="text-xs text-sky-100/75">
                Données issues de Forecast-Service (<code class="font-mono text-sky-200">/api/forecast</code>)
              </p>
            </div>

            <div class="flex flex-wrap items-center gap-2.5">
              <div class="flex items-center gap-1 rounded-xl border border-white/15 bg-slate-950/45 p-1">
                <button
                  type="button"
                  (click)="forecastMode.set('hourly')"
                  class="rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors"
                  [class]="forecastMode() === 'hourly' ? 'bg-sky-500 text-white' : 'text-sky-100/75 hover:text-white'"
                >
                  Horaires
                </button>
                <button
                  type="button"
                  (click)="forecastMode.set('daily')"
                  class="rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors"
                  [class]="forecastMode() === 'daily' ? 'bg-sky-500 text-white' : 'text-sky-100/75 hover:text-white'"
                >
                  7 Jours
                </button>
              </div>

              <a
                routerLink="/forecasts"
                class="rounded-xl border border-white/20 bg-white/10 px-3.5 py-1.5 text-xs font-semibold text-sky-100 transition-colors hover:bg-white/20 hover:text-white"
              >
                Comparaison complète →
              </a>
            </div>
          </div>

          @if (forecastMode() === 'hourly') {
            @if (hourlyForecasts().length > 0) {
              <div class="ww-scroll-thin flex gap-3 overflow-x-auto pb-2">
                @for (item of hourlyForecasts().slice(0, 12); track item.id) {
                  <div class="ww-glass-card-interactive flex w-28 shrink-0 flex-col items-center justify-between rounded-2xl p-3.5 text-center">
                    <span class="font-mono-tabular text-xs font-semibold text-sky-200">
                      {{ item.period.startTime | date: 'HH:mm' }}
                    </span>
                    <div class="my-2">
                      <ww-weather-scene [kind]="themeFor(item.condition, item.temperatureMax).kind" [size]="40"></ww-weather-scene>
                    </div>
                    <span class="font-mono-tabular text-base font-extrabold text-white">
                      {{ item.temperatureMax | unitTemp }}
                    </span>
                    <span class="mt-1 font-mono-tabular text-[11px] font-semibold text-cyan-300">
                      {{ item.precipitationProbability | number: '1.0-0' }}% pluie
                    </span>
                  </div>
                }
              </div>

              <div class="mt-6 border-t border-white/10 pt-5">
                <ww-weather-chart
                  [labels]="hourlyLabels()"
                  [datasets]="hourlyDatasets()"
                  chartType="line"
                  yAxisSuffix="°"
                  theme="glass"
                  [height]="240"
                ></ww-weather-chart>
              </div>
            } @else {
              <ww-empty-state
                title="Aucune prévision horaire disponible"
                description="Forecast-Service n’a renvoyé aucune période horaire pour cette ville."
              ></ww-empty-state>
            }
          } @else {
            @if (dailyForecasts().length > 0) {
              <div class="grid gap-3.5 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-7">
                @for (day of dailyForecasts().slice(0, 7); track day.id) {
                  <div class="ww-glass-card-interactive flex flex-col justify-between rounded-2xl p-4">
                    <div class="flex items-center justify-between">
                      <span class="font-mono-tabular text-xs font-bold text-sky-200">
                        {{ day.period.startTime | date: 'EEE dd' }}
                      </span>
                      <ww-weather-scene [kind]="themeFor(day.condition, day.temperatureMax).kind" [size]="34"></ww-weather-scene>
                    </div>
                    <p class="mt-2 truncate text-xs font-semibold text-white">{{ day.condition }}</p>
                    <div class="mt-3 flex items-baseline justify-between font-mono-tabular">
                      <span class="text-lg font-extrabold text-amber-300">{{ day.temperatureMax | unitTemp }}</span>
                      <span class="text-xs font-medium text-sky-200/80">{{ day.temperatureMin | unitTemp }}</span>
                    </div>
                    <p class="mt-1.5 font-mono-tabular text-[11px] font-medium text-cyan-300">
                      Pluie : {{ day.precipitationProbability | number: '1.0-0' }}%
                    </p>
                  </div>
                }
              </div>

              <div class="mt-6 border-t border-white/10 pt-5">
                <ww-weather-chart
                  [labels]="dailyLabels()"
                  [datasets]="dailyDatasets()"
                  chartType="bar"
                  yAxisSuffix="°"
                  theme="glass"
                  [height]="240"
                ></ww-weather-chart>
              </div>
            } @else {
              <ww-empty-state
                title="Aucune prévision journalière disponible"
                description="Forecast-Service n’a renvoyé aucune période journalière pour cette ville."
              ></ww-empty-state>
            }
          }
        </div>

        <!-- Bottom 2-Column Insights & Severity-Differentiated Alerts -->
        <div class="grid gap-6 lg:grid-cols-2">
          <!-- Weather Insights & Comfort Index -->
          <div class="ww-glass-panel rounded-3xl p-6">
            <div class="mb-4 flex items-center justify-between">
              <div class="flex items-center gap-2.5">
                <span class="flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-violet-500 to-purple-600 text-white shadow-sm">
                  <lucide-icon [img]="LightbulbIcon" class="h-4 w-4"></lucide-icon>
                </span>
                <h2 class="font-display text-base font-bold text-white">Confort & Recommandations</h2>
              </div>
              <a routerLink="/insights" class="text-xs font-semibold text-violet-300 hover:text-white hover:underline">
                Simulateur →
              </a>
            </div>

            <div class="mb-4 flex items-center justify-between rounded-2xl border border-violet-300/25 bg-gradient-to-r from-violet-600/35 via-indigo-600/30 to-sky-600/30 p-4 text-white">
              <div>
                <p class="text-xs font-medium text-violet-200">Indice de confort calculé</p>
                <p class="mt-0.5 font-display text-2xl font-extrabold tabular-nums">
                  @if (comfortIndex() !== null) {
                    {{ comfortIndex()! | unitTemp }}
                  } @else {
                    {{ observation()!.temperature | unitTemp }}
                  }
                </p>
              </div>
              <div class="text-right text-xs text-sky-100">
                <p>Weather-Insights-Service</p>
                <p class="mt-0.5 font-semibold text-amber-200">{{ weatherTheme().label }}</p>
              </div>
            </div>

            @if (recommendations().length > 0) {
              <div class="space-y-3">
                @for (rec of recommendations().slice(0, 3); track $index) {
                  <div class="rounded-2xl border border-white/15 bg-white/5 p-3.5 transition-colors hover:bg-white/10">
                    <div class="flex items-center justify-between gap-2 text-xs text-sky-200">
                      <span class="font-bold text-violet-300">{{ rec.category }}</span>
                      <span>Risque : <ww-risk-label [level]="rec.riskLevel"></ww-risk-label></span>
                    </div>
                    <p class="mt-1 text-sm text-white/95">{{ rec.message }}</p>
                  </div>
                }
              </div>
            } @else {
              <p class="text-sm text-sky-100/70">Aucune recommandation générée pour cette ville.</p>
            }
          </div>

          <!-- Active Alerts -->
          <div class="ww-glass-panel rounded-3xl p-6">
            <div class="mb-4 flex items-center justify-between">
              <div class="flex items-center gap-2.5">
                <span class="flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-rose-500 to-orange-500 text-white shadow-sm">
                  <lucide-icon [img]="BellIcon" class="h-4 w-4"></lucide-icon>
                </span>
                <h2 class="font-display text-base font-bold text-white">Alertes météorologiques</h2>
              </div>
              <a routerLink="/alerts" class="text-xs font-semibold text-rose-300 hover:text-white hover:underline">
                Gérer les règles →
              </a>
            </div>

            @if (alerts().length > 0) {
              <div class="space-y-3">
                @for (alert of alerts().slice(0, 4); track alert.id) {
                  <div
                    class="rounded-2xl border p-4 transition-all duration-200 hover:-translate-y-0.5"
                    [class]="alert.severity === 'CRITICAL' ? 'border-rose-400/40 bg-rose-500/15' : alert.severity === 'WARNING' ? 'border-amber-400/40 bg-amber-500/15' : 'border-sky-400/35 bg-sky-500/15'"
                  >
                    <div class="flex items-center justify-between gap-2 text-xs">
                      <span
                        class="inline-flex items-center gap-1.5 font-bold"
                        [class.text-rose-200]="alert.severity === 'CRITICAL'"
                        [class.text-amber-200]="alert.severity === 'WARNING'"
                        [class.text-sky-200]="alert.severity === 'INFO'"
                      >
                        @if (alert.severity === 'CRITICAL') {
                          <lucide-icon [img]="CriticalIcon" class="h-4 w-4 text-rose-300"></lucide-icon>
                        } @else if (alert.severity === 'WARNING') {
                          <lucide-icon [img]="WarnIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                        } @else {
                          <lucide-icon [img]="InfoIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
                        }
                        {{ alert.severity }} · {{ alert.status }}
                      </span>
                      <span class="font-mono-tabular text-sky-100/80">{{ alert.triggeredAt | date: 'dd/MM HH:mm' }}</span>
                    </div>
                    <p class="mt-1.5 text-sm font-medium text-white">{{ alert.message }}</p>
                  </div>
                }
              </div>
            } @else {
              <p class="text-sm text-sky-100/70">Aucune alerte météorologique déclenchée.</p>
            }
          </div>
        </div>
      }
    </div>
  `,
})
export class DashboardComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly weatherService = inject(WeatherDataService);
  private readonly forecastService = inject(ForecastService);
  private readonly cityService = inject(CityFavoritesService);
  private readonly alertService = inject(WeatherAlertService);
  private readonly insightsService = inject(WeatherInsightsService);
  private readonly prefsService = inject(UserPreferencesService);
  private readonly weatherThemeService = inject(WeatherThemeService);

  readonly cityControl = new FormControl('Tunis', { nonNullable: true, validators: [Validators.required] });

  readonly selectedCity = signal('Tunis');
  readonly forecastMode = signal<'hourly' | 'daily'>('hourly');
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly observation = signal<WeatherObservation | null>(null);
  readonly hourlyForecasts = signal<Forecast[]>([]);
  readonly dailyForecasts = signal<Forecast[]>([]);
  readonly favorites = signal<FavoriteCity[]>([]);
  readonly favoriteWeatherMap = signal<Record<string, WeatherObservation>>({});
  readonly alerts = signal<WeatherAlert[]>([]);
  readonly recommendations = signal<Recommendation[]>([]);
  readonly comfortIndex = signal<number | null>(null);

  readonly SearchIcon = Search;
  readonly RefreshIcon = RefreshCw;
  readonly CloudSunIcon = CloudSun;
  readonly DropletsIcon = Droplets;
  readonly GaugeIcon = Gauge;
  readonly WindIcon = Wind;
  readonly CompassIcon = Compass;
  readonly RainIcon = CloudRain;
  readonly StarIcon = Star;
  readonly LightbulbIcon = Lightbulb;
  readonly BellIcon = Bell;
  readonly PinIcon = MapPin;
  readonly CriticalIcon = ShieldAlert;
  readonly WarnIcon = AlertTriangle;
  readonly InfoIcon = Info;
  readonly ClockIcon = Clock;
  readonly ThermometerIcon = Thermometer;

  readonly weatherTheme = computed(() => {
    const obs = this.observation();
    return resolveWeatherTheme(obs?.description, obs?.temperature, {
      timezone: obs?.city?.timezone,
      observedAt: obs?.observedAt,
    });
  });

  readonly localTimeLabel = computed(() => {
    const obs = this.observation();
    return formatCityLocalTime(obs?.city?.timezone, obs?.observedAt);
  });

  readonly mapMarkers = computed<WeatherMapMarker[]>(() => {
    const active = this.observation();
    const favMap = this.favoriteWeatherMap();
    const markers = this.favorites().map((fav) =>
      cityToMapMarker(fav.city, {
        isFavorite: true,
        isActive: this.selectedCity().toLowerCase() === fav.city.name.toLowerCase(),
        observation: favMap[fav.city.name],
      })
    );

    if (active?.city && !markers.some((m) => m.name.toLowerCase() === active.city!.name.toLowerCase())) {
      markers.unshift(
        cityToMapMarker(active.city, {
          isFavorite: false,
          isActive: true,
          observation: active,
        })
      );
    }
    return markers;
  });

  readonly nextPrecipProbability = computed(() => this.hourlyForecasts()[0]?.precipitationProbability ?? 0);
  readonly nextPrecipAmount = computed(() => this.hourlyForecasts()[0]?.precipitationAmount ?? 0);

  readonly hourlyLabels = computed(() =>
    this.hourlyForecasts().map((f) => {
      const d = new Date(f.period.startTime);
      return `${d.getHours().toString().padStart(2, '0')}h`;
    })
  );

  readonly hourlyDatasets = computed<WeatherChartDataset[]>(() => {
    const list = this.hourlyForecasts();
    if (list.length === 0) return [];
    return [
      {
        label: 'Température max (°C)',
        data: list.map((f) => f.temperatureMax),
        borderColor: '#38bdf8',
        backgroundColor: 'rgba(56, 189, 248, 0.20)',
        fill: true,
      },
      {
        label: 'Probabilité pluie (%)',
        data: list.map((f) => f.precipitationProbability),
        borderColor: '#fbbf24',
        backgroundColor: 'rgba(251, 191, 36, 0.10)',
        fill: false,
      },
    ];
  });

  readonly dailyLabels = computed(() =>
    this.dailyForecasts().map((f) =>
      new Date(f.period.startTime).toLocaleDateString('fr-FR', { weekday: 'short', day: '2-digit' })
    )
  );

  readonly dailyDatasets = computed<WeatherChartDataset[]>(() => [
    {
      label: 'Max (°C)',
      data: this.dailyForecasts().map((f) => f.temperatureMax),
      borderColor: '#fbbf24',
      backgroundColor: 'rgba(251, 191, 36, 0.72)',
    },
    {
      label: 'Min (°C)',
      data: this.dailyForecasts().map((f) => f.temperatureMin),
      borderColor: '#38bdf8',
      backgroundColor: 'rgba(56, 189, 248, 0.65)',
    },
  ]);

  ngOnInit(): void {
    this.weatherThemeService.clearOverride();
    this.prefsService.getMyPreferences().pipe(catchError(() => of(null))).subscribe();

    this.route.queryParamMap.subscribe((params) => {
      const queryCity = params.get('city')?.trim();
      if (queryCity && queryCity.toLowerCase() !== this.selectedCity().toLowerCase()) {
        this.cityControl.setValue(queryCity);
        this.selectedCity.set(queryCity);
        this.loadDashboard();
      }
    });

    this.loadDashboard();
  }

  onCitySubmit(): void {
    if (this.cityControl.invalid) return;
    this.selectedCity.set(this.cityControl.value.trim());
    this.loadDashboard();
  }

  selectCity(cityName: string): void {
    this.cityControl.setValue(cityName);
    this.selectedCity.set(cityName);
    this.loadDashboard();
  }

  loadByCoordinates(coords: { lat: number; lon: number }): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.weatherService
      .getCurrentByCoords(coords.lat, coords.lon)
      .pipe(catchError((err) => of({ __error: err })))
      .subscribe((weather) => {
        if ('__error' in weather) {
          this.errorMessage.set(
            weather.__error?.error?.message ||
              `Aucune station météo trouvée près de (${coords.lat.toFixed(2)}, ${coords.lon.toFixed(2)}).`
          );
          this.loading.set(false);
          return;
        }
        const resolvedName = weather.city?.name || weather.cityName;
        if (resolvedName) {
          this.cityControl.setValue(resolvedName);
          this.selectedCity.set(resolvedName);
        }
        this.observation.set(weather);
        this.weatherThemeService.applyObservation(weather);
        if (resolvedName) {
          this.loadDashboard();
        } else {
          this.loading.set(false);
        }
      });
  }

  themeFor(description?: string, temp?: number, timezone?: string, observedAt?: string) {
    return resolveWeatherTheme(description, temp, { timezone, observedAt });
  }

  loadDashboard(): void {
    const city = this.selectedCity();
    this.weatherThemeService.setActiveCity(city);
    this.loading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      weather: this.weatherService.getCurrentByCity(city).pipe(catchError((err) => of({ __error: err }))),
      hourly: this.forecastService.getHourlyForecast(city).pipe(catchError(() => of([] as Forecast[]))),
      daily: this.forecastService.getDailyForecast(city, 7).pipe(catchError(() => of([] as Forecast[]))),
      favorites: this.cityService.getFavorites().pipe(catchError(() => of([] as FavoriteCity[]))),
      alerts: this.alertService.getMyAlerts().pipe(catchError(() => of([] as WeatherAlert[]))),
      insights: this.insightsService.getRecommendationsForCity(city).pipe(catchError(() => of([] as Recommendation[]))),
    }).subscribe(({ weather, hourly, daily, favorites, alerts, insights }) => {
      if ('__error' in weather) {
        this.errorMessage.set(
          weather.__error?.error?.message ||
            'La passerelle Spring Cloud Gateway ou Weather-Data-Service est injoignable.'
        );
        this.observation.set(null);
      } else {
        this.observation.set(weather);
        this.weatherThemeService.applyObservation(weather);
        if (weather.feelsLike !== undefined) {
          this.comfortIndex.set(weather.feelsLike);
        } else {
          this.insightsService
            .calculateComfortIndex({
              temperature: weather.temperature,
              humidity: weather.humidity,
              windSpeed: weather.windSpeed,
            })
            .pipe(catchError(() => of(null)))
            .subscribe((res) => {
              this.comfortIndex.set(res ? res.comfortIndex : null);
            });
        }
      }

      this.hourlyForecasts.set(hourly);
      this.dailyForecasts.set(daily);
      this.favorites.set(favorites);
      this.alerts.set(alerts);
      this.recommendations.set(insights);
      this.loading.set(false);

      favorites.slice(0, 6).forEach((fav) => {
        this.weatherService
          .getCurrentByCity(fav.city.name)
          .pipe(catchError(() => of(null)))
          .subscribe((obs) => {
            if (obs) {
              this.favoriteWeatherMap.update((m) => ({ ...m, [fav.city.name]: obs }));
            }
          });
      });
    });
  }

  windCardinal(deg: number): string {
    const dirs = ['N', 'NE', 'E', 'SE', 'S', 'SO', 'O', 'NO'];
    return dirs[Math.round(deg / 45) % 8];
  }
}
