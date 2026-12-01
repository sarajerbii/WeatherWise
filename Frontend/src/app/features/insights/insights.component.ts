import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Activity, Lightbulb, ShieldAlert, Thermometer } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import {
  ComfortIndexResponse,
  Recommendation,
  RiskAssessmentResponse,
} from '../../models/insights.model';
import { WeatherInsightsService } from '../../services/weather-insights.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { RiskLabelComponent } from '../../shared/components/risk-label.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';

@Component({
  selector: 'ww-insights',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    LucideAngularModule,
    UnitTempPipe,
    LoadingSkeletonComponent,
    EmptyStateComponent,
    RiskLabelComponent,
  ],
  template: `
    <div class="space-y-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-violet-300">Analyse & Bien-être</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">Recommandations & Indice de confort</h1>
        <p class="mt-1 text-sm text-sky-100/80">
          Service commun Django Weather-Insights-Service (<code class="font-mono text-xs text-violet-200">/api/insights</code>)
        </p>
      </div>

      <div class="grid gap-6 lg:grid-cols-12">
        <!-- Simulator Form for /comfort and /risk -->
        <form [formGroup]="metricsForm" (ngSubmit)="evaluateMetrics()" class="ww-glass-panel rounded-3xl p-6 lg:col-span-5">
          <h2 class="font-display text-base font-bold text-white">Calculateur confort & risque</h2>
          <p class="mt-1 text-xs text-sky-100/75">
            Interroge POST /api/insights/comfort et POST /api/insights/risk
          </p>

          <div class="mt-4 grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-sky-200">Température (°C)</label>
              <input type="number" step="0.5" formControlName="temperature" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-sky-200">Humidité (%)</label>
              <input type="number" formControlName="humidity" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-sky-200">Vent (km/h)</label>
              <input type="number" formControlName="windSpeed" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-sky-200">Pluie (%)</label>
              <input type="number" formControlName="precipitationProbability" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular" />
            </div>
          </div>

          <button
            type="submit"
            [disabled]="metricsForm.invalid"
            class="mt-5 w-full rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110"
          >
            Calculer l’indice et le risque
          </button>

          @if (comfortResult() || riskResult()) {
            <div class="mt-5 grid grid-cols-2 gap-3 border-t border-white/15 pt-4">
              @if (comfortResult(); as c) {
                <div class="rounded-2xl border border-sky-300/30 bg-sky-500/20 p-4 text-white">
                  <p class="text-xs text-sky-200">Indice de confort</p>
                  <p class="mt-1 font-mono-tabular text-2xl font-extrabold">{{ c.comfortIndex | unitTemp }}</p>
                  @if (c.label) {
                    <p class="mt-0.5 text-xs text-sky-100">{{ c.label }}</p>
                  }
                </div>
              }
              @if (riskResult(); as r) {
                <div class="rounded-2xl border border-violet-300/30 bg-violet-500/20 p-4">
                  <p class="text-xs font-semibold text-violet-200">Niveau de risque</p>
                  <p class="mt-2 text-lg"><ww-risk-label [level]="r.riskLevel"></ww-risk-label></p>
                </div>
              }
            </div>
          }
        </form>

        <!-- City Recommendations -->
        <div class="ww-glass-panel rounded-3xl p-6 lg:col-span-7">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 class="font-display text-base font-bold text-white">Conseils par ville</h2>
              <p class="text-xs text-sky-100/75">GET /api/insights/recommendations?city=</p>
            </div>
            <form [formGroup]="cityForm" (ngSubmit)="loadRecommendations()" class="flex gap-2">
              <input type="text" formControlName="city" placeholder="Ville (Tunis)" class="ww-glass-input w-40 rounded-xl px-3 py-1.5 text-sm" />
              <button type="submit" class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-3.5 py-1.5 text-xs font-semibold text-white shadow-sm hover:brightness-110">
                Charger
              </button>
            </form>
          </div>

          <div class="mt-5">
            @if (loading()) {
              <ww-loading-skeleton [rows]="3"></ww-loading-skeleton>
            } @else if (recommendations().length === 0) {
              <ww-empty-state
                title="Aucune recommandation trouvée"
                description="Aucune règle de recommandation n’a été déclenchée pour cette ville."
              ></ww-empty-state>
            } @else {
              <div class="space-y-3">
                @for (rec of recommendations(); track $index) {
                  <div class="rounded-2xl border border-white/15 bg-white/5 p-4 transition-all hover:bg-white/10">
                    <div class="flex flex-wrap items-center justify-between gap-2 text-xs text-sky-200">
                      <span class="font-bold text-violet-300">{{ rec.category }}</span>
                      <span>
                        Confort : <strong class="font-mono-tabular text-white">{{ rec.comfortIndex | unitTemp }}</strong>
                        · Risque : <ww-risk-label [level]="rec.riskLevel"></ww-risk-label>
                      </span>
                    </div>
                    <p class="mt-2 text-sm text-white/95">{{ rec.message }}</p>
                    <p class="mt-1 font-mono-tabular text-[11px] text-sky-200/70">
                      Généré le {{ rec.generatedAt | date: 'dd/MM/yyyy HH:mm' }}
                    </p>
                  </div>
                }
              </div>
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class InsightsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly insightsService = inject(WeatherInsightsService);

  readonly loading = signal(false);
  readonly recommendations = signal<Recommendation[]>([]);
  readonly comfortResult = signal<ComfortIndexResponse | null>(null);
  readonly riskResult = signal<RiskAssessmentResponse | null>(null);

  readonly LightbulbIcon = Lightbulb;
  readonly ThermometerIcon = Thermometer;
  readonly ActivityIcon = Activity;
  readonly AlertIcon = ShieldAlert;

  readonly cityForm = this.fb.nonNullable.group({
    city: ['Tunis', Validators.required],
  });

  readonly metricsForm = this.fb.nonNullable.group({
    temperature: [24, Validators.required],
    humidity: [55, [Validators.required, Validators.min(0), Validators.max(100)]],
    windSpeed: [18, [Validators.required, Validators.min(0)]],
    precipitationProbability: [20, [Validators.required, Validators.min(0), Validators.max(100)]],
  });

  ngOnInit(): void {
    this.loadRecommendations();
    this.evaluateMetrics();
  }

  loadRecommendations(): void {
    if (this.cityForm.invalid) return;
    this.loading.set(true);
    this.insightsService.getRecommendationsForCity(this.cityForm.getRawValue().city).subscribe({
      next: (list) => {
        this.recommendations.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  evaluateMetrics(): void {
    if (this.metricsForm.invalid) return;
    const payload = this.metricsForm.getRawValue();
    this.insightsService.calculateComfortIndex(payload).subscribe({
      next: (res) => this.comfortResult.set(res),
    });
    this.insightsService.assessRiskLevel(payload).subscribe({
      next: (res) => this.riskResult.set(res),
    });
  }
}
