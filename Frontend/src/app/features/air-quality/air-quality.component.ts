import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Activity, Flower2, HeartPulse, RefreshCw, Search, ShieldCheck, Wind } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { TranslationService } from '../../core/services/translation.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { AirQualityObservation } from '../../models/air-quality.model';
import { AirQualityService } from '../../services/air-quality.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { WeatherChartComponent, WeatherChartDataset } from '../../shared/components/weather-chart.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { formatPollutantLabel, resolveAqiDescription } from '../../shared/utils/label-formatters';

@Component({
  selector: 'ww-air-quality',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    LucideAngularModule,
    TranslatePipe,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
    WeatherChartComponent,
  ],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wider text-emerald-300">{{ 'air.kicker' | t }}</p>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'air.title' | t }}</h1>
          <p class="mt-1 text-sm text-sky-100/80">
            {{ 'air.subtitle' | t }}
          </p>
        </div>

        @if (authService.isAdmin()) {
          <button
            type="button"
            (click)="refreshAirQuality()"
            [disabled]="refreshing()"
            class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-emerald-500 to-teal-600 px-4 py-2.5 text-xs font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
          >
            <lucide-icon [img]="RefreshIcon" class="h-3.5 w-3.5"></lucide-icon>
            {{ (refreshing() ? 'weather.refreshing' : 'air.refresh_btn') | t }}
          </button>
        }
      </div>

      <!-- Search Modes -->
      <div class="grid gap-5 lg:grid-cols-2">
        <form [formGroup]="cityForm" (ngSubmit)="loadByCity()" class="ww-glass-panel rounded-3xl p-5">
          <h2 class="font-display text-sm font-bold text-white">{{ 'air.consult_city' | t }}</h2>
          <div class="mt-3 flex gap-2">
            <input
              type="text"
              formControlName="city"
              placeholder="Tunis, Paris, Lyon"
              class="ww-glass-input flex-1 rounded-xl px-3.5 py-2.5 text-sm"
            />
            <button
              type="submit"
              [disabled]="cityForm.invalid"
              class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-emerald-400 to-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="SearchIcon" class="h-4 w-4"></lucide-icon>
              {{ 'common.consult' | t }}
            </button>
          </div>
        </form>

        <form [formGroup]="historyForm" (ngSubmit)="loadHistory()" class="ww-glass-panel rounded-3xl p-5">
          <h2 class="font-display text-sm font-bold text-white">{{ 'air.period_title' | t }}</h2>
          <div class="mt-3 flex flex-wrap gap-2">
            <input type="datetime-local" formControlName="from" class="ww-glass-input flex-1 rounded-xl px-3 py-2 text-xs font-mono-tabular" />
            <input type="datetime-local" formControlName="to" class="ww-glass-input flex-1 rounded-xl px-3 py-2 text-xs font-mono-tabular" />
            <button
              type="submit"
              class="rounded-xl border border-white/20 bg-white/10 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-white/20"
            >
              {{ 'common.filter' | t }}
            </button>
          </div>
        </form>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadByCity()"></ww-error-state>
      } @else {
        @if (current(); as aq) {
        <div class="grid gap-6 lg:grid-cols-12">
          <div class="ww-glass-panel-strong rounded-3xl p-6 lg:col-span-5">
            <div class="flex items-start justify-between gap-4">
              <div>
                <p class="text-xs font-semibold uppercase tracking-wider text-emerald-300">
                  {{ aq.city?.name || cityForm.value.city }}
                  @if (aq.city?.country) {
                    · {{ aq.city?.country }}
                  }
                </p>
                <div class="mt-3 flex items-baseline gap-3">
                  <span class="font-display text-5xl font-extrabold text-white tabular-nums">{{ aq.aqi }}</span>
                  <span class="text-sm font-bold" [class]="aqiBadgeClass()">
                    {{ 'air.quality_prefix' | t }} {{ aqiSummary().label }}
                  </span>
                </div>
                <p class="mt-1 font-mono-tabular text-xs text-sky-100/75">
                  {{ 'air.measured_at' | t }} {{ aq.observedAt | date: 'dd/MM/yyyy HH:mm' }}
                </p>
              </div>
              <span class="flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-500/20 text-emerald-300 ring-1 ring-emerald-300/30">
                <lucide-icon [img]="WindIcon" class="h-6 w-6"></lucide-icon>
              </span>
            </div>

            <div class="mt-5 rounded-2xl border border-white/15 bg-white/5 p-4">
              <p class="flex items-center gap-2 text-xs font-semibold text-emerald-200">
                <lucide-icon [img]="HeartIcon" class="h-4 w-4 text-emerald-300"></lucide-icon>
                {{ 'air.health_advice' | t }}
              </p>
              <p class="mt-1.5 text-sm leading-relaxed text-white/95">{{ aq.healthAdvice }}</p>
            </div>

            @if (aq.pollen) {
              <div class="mt-4 rounded-2xl border border-amber-300/25 bg-amber-500/10 p-4">
                <div class="flex items-center justify-between text-xs font-semibold text-amber-200">
                  <span class="inline-flex items-center gap-1.5">
                    <lucide-icon [img]="FlowerIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                    {{ 'air.pollen_title' | t }}
                  </span>
                  <span class="text-white">{{ 'air.pollen_level' | t }} {{ aq.pollen.overallLevel }}</span>
                </div>
                <div class="mt-3 grid grid-cols-3 gap-2 text-center text-xs">
                  <div class="rounded-xl bg-slate-950/35 p-2">
                    <p class="text-sky-200/80">{{ 'air.pollen.grass' | t }}</p>
                    <p class="mt-0.5 font-mono-tabular font-bold text-white">{{ aq.pollen.grass }}</p>
                  </div>
                  <div class="rounded-xl bg-slate-950/35 p-2">
                    <p class="text-sky-200/80">{{ 'air.pollen.birch' | t }}</p>
                    <p class="mt-0.5 font-mono-tabular font-bold text-white">{{ aq.pollen.birch }}</p>
                  </div>
                  <div class="rounded-xl bg-slate-950/35 p-2">
                    <p class="text-sky-200/80">{{ 'air.pollen.olive' | t }}</p>
                    <p class="mt-0.5 font-mono-tabular font-bold text-white">{{ aq.pollen.olive }}</p>
                  </div>
                </div>
              </div>
            } @else if (aq.pollenLevel != null) {
              <div class="mt-4 rounded-2xl border border-amber-300/25 bg-amber-500/10 p-4">
                <div class="flex items-center justify-between text-xs font-semibold text-amber-200">
                  <span class="inline-flex items-center gap-1.5">
                    <lucide-icon [img]="FlowerIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                    {{ 'air.pollen_title' | t }}
                  </span>
                  <span class="font-mono-tabular text-white">{{ 'air.pollen_level' | t }} {{ aq.pollenLevel | number: '1.0-1' }}</span>
                </div>
              </div>
            }
          </div>

          <div class="ww-glass-panel rounded-3xl p-6 lg:col-span-7">
            <div class="flex items-center justify-between">
              <h2 class="font-display text-base font-bold text-white">{{ 'air.pollutants_title' | t }}</h2>
              <span class="inline-flex items-center gap-1.5 text-xs text-sky-200/80">
                <lucide-icon [img]="ShieldIcon" class="h-4 w-4 text-emerald-300"></lucide-icon>
                {{ 'air.realtime' | t }}
              </span>
            </div>

            <div class="mt-4 grid gap-3.5 sm:grid-cols-2 lg:grid-cols-3">
              @for (p of aq.pollutants; track p.type) {
                <div class="ww-glass-card-interactive rounded-2xl p-4">
                  <p class="text-xs font-semibold text-sky-200">{{ pollutantName(p.type) }}</p>
                  <p class="mt-2 font-mono-tabular text-2xl font-extrabold text-white">
                    {{ p.value | number: '1.0-1' }}
                    <span class="text-xs font-medium text-sky-200/80">{{ p.unit }}</span>
                  </p>
                </div>
              }
            </div>
          </div>
        </div>

        <div class="ww-glass-panel rounded-3xl p-6">
          <div class="flex items-center gap-2">
            <lucide-icon [img]="ActivityIcon" class="h-4 w-4 text-emerald-300"></lucide-icon>
            <h2 class="font-display text-base font-bold text-white">{{ 'air.history_title' | t }}</h2>
          </div>

          <div class="mt-5">
            @if (history().length > 0) {
              <ww-weather-chart
                [labels]="historyLabels()"
                [datasets]="historyDatasets()"
                chartType="line"
                yAxisSuffix=""
                theme="glass"
                [height]="240"
              ></ww-weather-chart>
            } @else {
              <ww-empty-state
                [title]="'air.no_history' | t"
                [description]="'air.no_history_desc' | t"
              ></ww-empty-state>
            }
          </div>
        </div>
        }
      }
    </div>
  `,
})
export class AirQualityComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly airQualityService = inject(AirQualityService);
  private readonly toast = inject(NotificationToastService);
  private readonly weatherTheme = inject(WeatherThemeService);
  private readonly i18n = inject(TranslationService);
  readonly authService = inject(AuthService);

  readonly loading = signal(false);
  readonly refreshing = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly current = signal<AirQualityObservation | null>(null);
  readonly history = signal<AirQualityObservation[]>([]);

  readonly WindIcon = Wind;
  readonly HeartIcon = HeartPulse;
  readonly FlowerIcon = Flower2;
  readonly SearchIcon = Search;
  readonly RefreshIcon = RefreshCw;
  readonly ShieldIcon = ShieldCheck;
  readonly ActivityIcon = Activity;

  readonly cityForm = this.fb.nonNullable.group({
    city: ['Tunis', Validators.required],
  });

  readonly historyForm = this.fb.nonNullable.group({
    from: [new Date(Date.now() - 86400000).toISOString().slice(0, 16), Validators.required],
    to: [new Date().toISOString().slice(0, 16), Validators.required],
  });

  readonly aqiSummary = computed(() =>
    resolveAqiDescription(this.current()?.aqi ?? 0, this.i18n.currentLanguage())
  );

  readonly aqiBadgeClass = computed(() => {
    const tone = this.aqiSummary().tone;
    if (tone === 'emerald') return 'text-emerald-300';
    if (tone === 'sky') return 'text-sky-300';
    if (tone === 'amber') return 'text-amber-300';
    if (tone === 'orange') return 'text-orange-300';
    return 'text-rose-300';
  });

  readonly historyLabels = computed(() =>
    this.history().map((item) =>
      new Date(item.observedAt).toLocaleTimeString(this.i18n.localeTag(), { hour: '2-digit', minute: '2-digit' })
    )
  );

  readonly historyDatasets = computed<WeatherChartDataset[]>(() => [
    {
      label: this.i18n.t('air.chart_label'),
      data: this.history().map((item) => item.aqi),
      borderColor: '#34d399',
      backgroundColor: 'rgba(52, 211, 153, 0.22)',
      fill: true,
    },
  ]);

  ngOnInit(): void {
    this.loadByCity();
  }

  loadByCity(): void {
    if (this.cityForm.invalid) return;
    const city = this.cityForm.getRawValue().city;
    this.weatherTheme.setActiveCity(city);
    this.loading.set(true);
    this.errorMessage.set(null);

    this.airQualityService.getCurrentByCity(city).subscribe({
      next: (obs) => {
        this.current.set(obs);
        this.loading.set(false);
        this.loadHistory();
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || this.i18n.t('common.error_generic_msg'));
        this.loading.set(false);
      },
    });
  }

  loadHistory(): void {
    const city = this.cityForm.getRawValue().city;
    const { from, to } = this.historyForm.getRawValue();
    this.airQualityService.getHistory(city, from, to).subscribe({
      next: (list) => this.history.set(list),
      error: () => this.history.set([]),
    });
  }

  refreshAirQuality(): void {
    this.refreshing.set(true);
    this.airQualityService.refreshAirQuality(this.cityForm.getRawValue().city).subscribe({
      next: (res) => {
        this.refreshing.set(false);
        this.toast.success(this.i18n.t('air.refreshed_toast'), res.message);
        this.loadByCity();
      },
      error: () => this.refreshing.set(false),
    });
  }

  pollutantName(type: string): string {
    return formatPollutantLabel(type, this.i18n.currentLanguage());
  }
}
