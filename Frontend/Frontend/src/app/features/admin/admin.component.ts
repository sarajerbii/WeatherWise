import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  Activity,
  AlertTriangle,
  BellRing,
  BookOpenCheck,
  Pencil,
  Plus,
  RefreshCw,
  Server,
  ShieldCheck,
  Trash2,
} from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { AuthService } from '../../core/auth/auth.service';
import { MONITORED_SERVICES, ServiceStatusService } from '../../services/service-status.service';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { WeatherAlert } from '../../models/alert.model';
import {
  ComparisonOperator,
  RecommendationCategory,
  Severity,
  WeatherParameter,
} from '../../models/enums';
import { RecommendationRule } from '../../models/insights.model';
import { WeatherAlertService } from '../../services/weather-alert.service';
import { WeatherDataService } from '../../services/weather-data.service';
import { WeatherInsightsService } from '../../services/weather-insights.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

type AdminSection = 'overview' | 'alerts' | 'rules' | 'supervision';

type ServiceState = 'checking' | 'up' | 'down';

@Component({
  selector: 'ww-admin',
  standalone: true,
  imports: [
    TranslatePipe,
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    LucideAngularModule,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
  ],
  template: `
    <div class="space-y-6">
      <!-- Header & Admin Actions -->
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <div class="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-amber-300">
            <lucide-icon [img]="ShieldIcon" class="h-4 w-4"></lucide-icon>
            {{ 'Espace administrateur' | t }}
          </div>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">
            @switch (section()) {
              @case ('alerts') { {{ 'Toutes les alertes' | t }} }
              @case ('rules') { {{ 'Règles de conseils' | t }} }
              @case ('supervision') { {{ 'État des services' | t }} }
              @default { {{ 'Tableau de bord administrateur' | t }} }
            }
          </h1>
          <p class="mt-1 text-sm text-sky-100/80">
            {{ 'Suivez les alertes, gérez les conseils et vérifiez les services.' | t }}
          </p>
        </div>

        <div class="flex flex-wrap gap-2">
          <button
            type="button"
            (click)="refreshWeatherCache()"
            class="inline-flex items-center gap-1.5 rounded-xl border border-sky-300/35 bg-sky-500/20 px-3.5 py-2 text-xs font-semibold text-sky-100 transition-all hover:-translate-y-0.5 hover:bg-sky-500/35"
          >
            <lucide-icon [img]="RefreshIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
            {{ 'Actualiser les données météo' | t }}
          </button>
        </div>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadAdminData()"></ww-error-state>
      } @else {
        <!-- KPI Summary Row -->
        @if (section() === 'overview' || section() === 'supervision') {
          <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <a
              routerLink="/admin/alerts"
              class="ww-glass-card-interactive rounded-2xl border-rose-400/30 bg-rose-500/15 p-5 text-white"
            >
              <div class="flex items-center justify-between text-xs font-semibold uppercase tracking-wide text-rose-200">
                <span>{{ 'Alertes critiques' | t }}</span>
                <lucide-icon [img]="AlertIcon" class="h-4 w-4 text-rose-300"></lucide-icon>
              </div>
              <p class="mt-3 font-mono-tabular text-3xl font-extrabold">{{ criticalAlertsCount() }}</p>
              <p class="mt-1 text-xs text-rose-100/80">{{ 'Sur' | t }} {{ allAlerts().length }} {{ 'alertes globales' | t }}</p>
            </a>

            <a
              routerLink="/admin/alerts"
              class="ww-glass-card-interactive rounded-2xl border-amber-400/30 bg-amber-500/15 p-5 text-white"
            >
              <div class="flex items-center justify-between text-xs font-semibold uppercase tracking-wide text-amber-200">
                <span>{{ 'Alertes actives' | t }}</span>
                <lucide-icon [img]="BellIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
              </div>
              <p class="mt-3 font-mono-tabular text-3xl font-extrabold">{{ activeAlertsCount() }}</p>
              <p class="mt-1 text-xs text-amber-100/80">{{ 'En cours actuellement' | t }}</p>
            </a>

            <a
              routerLink="/admin/rules"
              class="ww-glass-card-interactive rounded-2xl border-violet-400/30 bg-violet-500/15 p-5 text-white"
            >
              <div class="flex items-center justify-between text-xs font-semibold uppercase tracking-wide text-violet-200">
                <span>{{ 'Règles actives' | t }}</span>
                <lucide-icon [img]="RulesIcon" class="h-4 w-4 text-violet-300"></lucide-icon>
              </div>
              <p class="mt-3 font-mono-tabular text-3xl font-extrabold">{{ activeRulesCount() }}</p>
              <p class="mt-1 text-xs text-violet-100/80">{{ recommendationRules().length }} {{ 'règles configurées' | t }}</p>
            </a>

            <a
              routerLink="/admin/supervision"
              class="ww-glass-card-interactive rounded-2xl border-sky-400/30 bg-sky-500/15 p-5 text-white"
            >
              <div class="flex items-center justify-between text-xs font-semibold uppercase tracking-wide text-sky-200">
                <span>{{ 'Services disponibles' | t }}</span>
                <lucide-icon [img]="ServerIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
              </div>
              <p class="mt-3 font-mono-tabular text-3xl font-extrabold">{{ servicesUp() }}</p>
              <p class="mt-1 text-xs text-sky-100/80">
                {{ 'sur' | t }} {{ services.length }}
              </p>
            </a>
          </div>
        }

        <!-- Recommendation Rules Management (/api/insights/rules) -->
        @if (section() === 'overview' || section() === 'rules') {
          <div class="grid gap-6 lg:grid-cols-12">
            <form
              [formGroup]="ruleForm"
              (ngSubmit)="saveRule()"
              class="ww-glass-panel h-fit rounded-3xl p-6 lg:col-span-5"
            >
              <h2 class="font-display text-base font-bold text-white">
                {{ editingRuleId() ? ('Modifier une règle de recommandation' | t) : ('Créer une règle de recommandation' | t) }}
              </h2>

              <div class="mt-4 space-y-3.5">
                <div>
                  <label class="block text-xs font-semibold text-sky-200">{{ 'Nom' | t }}</label>
                  <input
                    type="text"
                    formControlName="name"
                    [placeholder]="'Ex: Risque d’orage estival' | t"
                    class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm"
                  />
                </div>

                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">{{ 'Paramètre' | t }}</label>
                    <select formControlName="parameter" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (p of parameters; track p) {
                        <option [value]="p">{{ p | t }}</option>
                      }
                    </select>
                  </div>
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">{{ 'Opérateur' | t }}</label>
                    <select formControlName="operator" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (op of operators; track op) {
                        <option [value]="op">{{ op | t }}</option>
                      }
                    </select>
                  </div>
                </div>

                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">{{ 'Seuil' | t }}</label>
                    <input
                      type="number"
                      step="0.5"
                      formControlName="threshold"
                      class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular"
                    />
                  </div>
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">{{ 'Catégorie' | t }}</label>
                    <select formControlName="category" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (cat of categories; track cat) {
                        <option [value]="cat">{{ cat | t }}</option>
                      }
                    </select>
                  </div>
                </div>

                <div>
                  <label class="block text-xs font-semibold text-sky-200">{{ 'Message de recommandation' | t }}</label>
                  <textarea
                    formControlName="message"
                    rows="2"
                    [placeholder]="'Message affiché aux utilisateurs lorsque la règle est déclenchée' | t"
                    class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm"
                  ></textarea>
                </div>

                <label class="flex items-center gap-2 text-sm text-sky-100">
                  <input type="checkbox" formControlName="active" class="h-4 w-4 rounded border-white/30 bg-white/10 text-violet-500" />
                  {{ 'Règle active' | t }}
                </label>

                <div class="flex gap-2">
                  <button
                    type="submit"
                    [disabled]="ruleForm.invalid"
                    class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md hover:brightness-110 disabled:opacity-50"
                  >
                    <lucide-icon [img]="PlusIcon" class="h-4 w-4"></lucide-icon>
                    {{ editingRuleId() ? ('Enregistrer' | t) : ('Créer' | t) }}
                  </button>
                  @if (editingRuleId()) {
                    <button
                      type="button"
                      (click)="cancelEdit()"
                      class="rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-medium text-white hover:bg-white/20"
                    >
                      {{ 'Annuler' | t }}
                    </button>
                  }
                </div>
              </div>
            </form>

            <div class="ww-glass-panel rounded-3xl p-6 lg:col-span-7">
              <div class="flex items-center justify-between gap-2">
                <div>
                  <h2 class="font-display text-base font-bold text-white">
                    {{ 'Règles de recommandation' | t }} ({{ recommendationRules().length }})
                  </h2>
                  <p class="mt-0.5 text-xs text-sky-100/75">{{ 'Les conseils affichés aux utilisateurs selon la météo' | t }}</p>
                </div>
                @if (section() === 'overview') {
                  <a routerLink="/admin/rules" class="text-xs font-semibold text-violet-300 hover:text-white hover:underline">
                    {{ 'Plein écran' | t }} →
                  </a>
                }
              </div>

              <div class="mt-4 space-y-3">
                @if (recommendationRules().length === 0) {
                  <ww-empty-state title="Aucune règle configurée" description="Ajoutez une règle de recommandation depuis le formulaire."></ww-empty-state>
                } @else {
                  @for (rule of recommendationRules(); track rule.id) {
                    <div class="flex items-start justify-between gap-4 rounded-2xl border border-white/15 bg-white/5 p-4 transition-colors hover:bg-white/10">
                      <div>
                        <div class="flex items-center gap-2 text-xs text-sky-200">
                          <span class="font-bold text-violet-300">{{ rule.category | t }}</span>
                          <span class="text-white/25">·</span>
                          <span [class.text-emerald-300]="rule.active" [class.font-semibold]="rule.active">
                            {{ rule.active ? ('Active' | t) : ('Inactive' | t) }}
                          </span>
                        </div>
                        <h3 class="mt-1 text-sm font-bold text-white">{{ rule.name }}</h3>
                        <p class="mt-0.5 font-mono-tabular text-xs text-sky-100/75">
                          {{ rule.parameter | t }} {{ rule.operator | t }} {{ rule.threshold }}
                        </p>
                        <p class="mt-1 text-xs text-sky-100/90">{{ rule.message }}</p>
                      </div>
                      <div class="flex shrink-0 items-center gap-1">
                        <button
                          type="button"
                          (click)="editRule(rule)"
                          class="rounded-lg p-2 text-sky-200 transition-colors hover:bg-white/15 hover:text-white"
                          [title]="'Modifier la règle' | t"
                          [attr.aria-label]="'Modifier la règle' | t"
                        >
                          <lucide-icon [img]="EditIcon" class="h-4 w-4"></lucide-icon>
                        </button>
                        <button
                          type="button"
                          (click)="deleteRule(rule.id)"
                          class="rounded-lg p-2 text-sky-200 transition-colors hover:bg-rose-500/25 hover:text-rose-200"
                          [title]="'Supprimer la règle' | t"
                          [attr.aria-label]="'Supprimer la règle' | t"
                        >
                          <lucide-icon [img]="TrashIcon" class="h-4 w-4"></lucide-icon>
                        </button>
                      </div>
                    </div>
                  }
                }
              </div>
            </div>
          </div>
        }

        <!-- Global Alerts Supervision (/api/alerts/admin/all) -->
        @if (section() === 'overview' || section() === 'alerts') {
          <div class="ww-glass-panel rounded-3xl p-6">
            <div class="flex flex-wrap items-center justify-between gap-4">
              <div>
                <h2 class="font-display text-base font-bold text-white">
                  {{ 'Toutes les alertes' | t }} ({{ filteredAlerts().length }})
                </h2>
                <p class="mt-1 text-xs text-sky-100/75">{{ 'Alertes déclenchées pour l’ensemble des utilisateurs' | t }}</p>
              </div>

              <div class="flex flex-wrap items-center gap-2">
                <select
                  [attr.aria-label]="'Filtrer par gravité' | t"
                  [value]="severityFilter()"
                  (change)="severityFilter.set($any($event.target).value)"
                  class="ww-glass-input rounded-xl px-3 py-1.5 text-xs font-semibold"
                >
                  <option value="ALL">{{ 'Toutes gravités' | t }}</option>
                  <option value="CRITICAL">{{ 'CRITICAL' | t }}</option>
                  <option value="WARNING">{{ 'WARNING' | t }}</option>
                  <option value="INFO">{{ 'INFO' | t }}</option>
                </select>
                @if (section() === 'overview') {
                  <a routerLink="/admin/alerts" class="text-xs font-semibold text-rose-300 hover:text-white hover:underline">
                    {{ 'Vue dédiée' | t }} →
                  </a>
                }
              </div>
            </div>

            <div class="mt-4">
              @if (filteredAlerts().length === 0) {
                <ww-empty-state title="Aucune alerte" description="Aucune alerte correspondant à ce filtre n’a été déclenchée."></ww-empty-state>
              } @else {
                <div class="overflow-x-auto">
                  <table class="w-full text-start text-sm">
                    <thead class="border-b border-white/15 bg-slate-950/35 text-xs font-semibold text-sky-200">
                      <tr>
                        <th class="px-4 py-3">{{ 'Déclenchée le' | t }}</th>
                        <th class="px-4 py-3">{{ 'Gravité' | t }}</th>
                        <th class="px-4 py-3">{{ 'Statut' | t }}</th>
                        <th class="px-4 py-3 text-end">{{ 'Valeur' | t }}</th>
                        <th class="px-4 py-3">{{ 'Message' | t }}</th>
                      </tr>
                    </thead>
                    <tbody class="divide-y divide-white/10">
                      @for (alert of filteredAlerts(); track alert.id) {
                        <tr class="hover:bg-white/5">
                          <td class="px-4 py-3 font-mono-tabular text-xs text-sky-100/80">{{ alert.triggeredAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                          <td class="px-4 py-3 text-xs font-bold"
                            [class.text-rose-300]="alert.severity === 'CRITICAL'"
                            [class.text-amber-300]="alert.severity === 'WARNING'"
                            [class.text-sky-300]="alert.severity === 'INFO'">
                            {{ alert.severity | t }}
                          </td>
                          <td class="px-4 py-3 text-xs font-medium text-sky-100">{{ alert.status | t }}</td>
                          <td class="px-4 py-3 text-end font-mono-tabular font-semibold text-white">{{ alert.measuredValue }}</td>
                          <td class="px-4 py-3 text-white/90">{{ i18n.alertText(alert) }}</td>
                        </tr>
                      }
                    </tbody>
                  </table>
                </div>
              }
            </div>
          </div>
        }

        <!-- État des services -->
        @if (section() === 'supervision') {
          <div class="grid gap-6 lg:grid-cols-12">
            <div class="ww-glass-panel rounded-3xl p-6 lg:col-span-8">
              <div class="flex flex-wrap items-center justify-between gap-3">
                <h2 class="flex items-center gap-2.5 font-display text-base font-bold text-white">
                  <lucide-icon [img]="ActivityIcon" class="h-5 w-5 text-sky-300"></lucide-icon>
                  {{ 'État des services' | t }}
                </h2>
                <button
                  type="button"
                  (click)="checkServices()"
                  class="rounded-xl border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-semibold text-white hover:bg-white/20"
                >
                  {{ 'Vérifier à nouveau' | t }}
                </button>
              </div>
              <ul class="mt-4 divide-y divide-white/10">
                @for (service of services; track service.url) {
                  <li class="flex items-center justify-between gap-4 py-3 text-sm">
                    <span class="font-semibold text-white">{{ service.name | t }}</span>
                    @switch (serviceStates()[service.url]) {
                      @case ('up') { <span class="rounded-full bg-emerald-500/20 px-3 py-1 text-xs font-semibold text-emerald-200">{{ 'Disponible' | t }}</span> }
                      @case ('down') { <span class="rounded-full bg-rose-500/25 px-3 py-1 text-xs font-semibold text-rose-200">{{ 'Indisponible' | t }}</span> }
                      @default { <span class="rounded-full bg-white/10 px-3 py-1 text-xs font-semibold text-sky-100">{{ 'Vérification...' | t }}</span> }
                    }
                  </li>
                }
              </ul>
              @if (checkedAt(); as at) {
                <p class="mt-3 text-xs text-sky-100/75">{{ 'Dernière vérification' | t }} : {{ at | date: 'dd/MM/yyyy HH:mm' }}</p>
              }
            </div>

            <div class="ww-glass-panel h-fit space-y-4 rounded-3xl p-6 lg:col-span-4">
              <h2 class="font-display text-base font-bold text-white">{{ 'Mon compte' | t }}</h2>
              <div class="space-y-2 rounded-2xl border border-white/15 bg-white/5 p-4 text-xs text-sky-100">
                <p><strong class="text-white">{{ 'Nom' | t }} :</strong> {{ authService.user()?.firstName || authService.user()?.username }}</p>
                <p><strong class="text-white">{{ 'Profil' | t }} :</strong> {{ 'Administrateur' | t }}</p>
              </div>
            </div>
          </div>
        }
      }
    </div>
  `,
})
export class AdminComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly alertService = inject(WeatherAlertService);
  private readonly insightsService = inject(WeatherInsightsService);
  private readonly weatherService = inject(WeatherDataService);
  readonly i18n = inject(TranslationService);
  private readonly toast = inject(NotificationToastService);
  readonly authService = inject(AuthService);
  private readonly statusService = inject(ServiceStatusService);

  readonly section = signal<AdminSection>('overview');
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly editingRuleId = signal<number | null>(null);
  readonly severityFilter = signal<'ALL' | Severity>('ALL');

  readonly allAlerts = signal<WeatherAlert[]>([]);
  readonly recommendationRules = signal<RecommendationRule[]>([]);

  readonly parameters = Object.values(WeatherParameter);
  readonly operators = Object.values(ComparisonOperator);
  readonly categories = Object.values(RecommendationCategory);

  readonly ShieldIcon = ShieldCheck;
  readonly RefreshIcon = RefreshCw;
  readonly PlusIcon = Plus;
  readonly EditIcon = Pencil;
  readonly TrashIcon = Trash2;
  readonly AlertIcon = AlertTriangle;
  readonly BellIcon = BellRing;
  readonly RulesIcon = BookOpenCheck;
  readonly ServerIcon = Server;
  readonly ActivityIcon = Activity;

  readonly services = MONITORED_SERVICES;
  readonly serviceStates = signal<Record<string, ServiceState>>({});
  readonly checkedAt = signal<Date | null>(null);
  readonly servicesUp = computed(() => Object.values(this.serviceStates()).filter((s) => s === 'up').length);

  readonly criticalAlertsCount = computed(
    () => this.allAlerts().filter((a) => a.severity === Severity.CRITICAL).length
  );
  readonly activeAlertsCount = computed(
    () => this.allAlerts().filter((a) => a.status === 'ACTIVE').length
  );
  readonly activeRulesCount = computed(
    () => this.recommendationRules().filter((r) => r.active).length
  );
  readonly filteredAlerts = computed(() => {
    const filter = this.severityFilter();
    if (filter === 'ALL') return this.allAlerts();
    return this.allAlerts().filter((a) => a.severity === filter);
  });

  readonly ruleForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    parameter: [WeatherParameter.PRECIPITATION, Validators.required],
    operator: [ComparisonOperator.GREATER_OR_EQUAL, Validators.required],
    threshold: [60, Validators.required],
    category: [RecommendationCategory.UMBRELLA, Validators.required],
    message: ['', Validators.required],
    active: [true],
  });

  ngOnInit(): void {
    this.route.data.subscribe((data) => {
      const nextSection = (data['section'] as AdminSection | undefined) ?? 'overview';
      this.section.set(nextSection);
    });
    this.loadAdminData();
    this.checkServices();
  }

  /** Interroge réellement chaque service : l'état affiché n'est pas une valeur fixe. */
  checkServices(): void {
    this.serviceStates.set({});
    this.checkedAt.set(null);
    this.statusService.check().subscribe({
      next: ({ url, up }) => this.serviceStates.update((states) => ({ ...states, [url]: up ? 'up' : 'down' })),
      complete: () => this.checkedAt.set(new Date()),
    });
  }

  loadAdminData(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      alerts: this.alertService.getAllAlertsAdmin().pipe(catchError((err) => of({ __err: err }))),
      rules: this.insightsService.getRecommendationRules().pipe(catchError(() => of([] as RecommendationRule[]))),
    }).subscribe(({ alerts, rules }) => {
      if (!Array.isArray(alerts) && '__err' in alerts) {
        this.errorMessage.set(
          alerts.__err?.error?.message || 'Les données d’administration sont momentanément indisponibles.'
        );
      } else if (Array.isArray(alerts)) {
        this.allAlerts.set(alerts);
      }
      this.recommendationRules.set(rules);
      this.loading.set(false);
    });
  }

  saveRule(): void {
    if (this.ruleForm.invalid) return;
    const payload = this.ruleForm.getRawValue();
    const editId = this.editingRuleId();

    if (editId) {
      this.insightsService.updateRecommendationRule(editId, payload).subscribe({
        next: (updated) => {
          this.recommendationRules.update((list) => list.map((r) => (r.id === editId ? updated : r)));
          this.cancelEdit();
          this.toast.success('Règle mise à jour', updated.name);
        },
      });
    } else {
      this.insightsService.createRecommendationRule(payload).subscribe({
        next: (created) => {
          this.recommendationRules.update((list) => [created, ...list]);
          this.cancelEdit();
          this.toast.success('Règle créée', created.name);
        },
      });
    }
  }

  editRule(rule: RecommendationRule): void {
    this.editingRuleId.set(rule.id);
    this.ruleForm.patchValue(rule);
  }

  deleteRule(id: number): void {
    this.insightsService.deleteRecommendationRule(id).subscribe({
      next: () => {
        if (this.editingRuleId() === id) {
          this.cancelEdit();
        }
        this.recommendationRules.update((list) => list.filter((r) => r.id !== id));
        this.toast.success('Règle supprimée');
      },
    });
  }

  cancelEdit(): void {
    this.editingRuleId.set(null);
    this.ruleForm.reset({
      name: '',
      parameter: WeatherParameter.PRECIPITATION,
      operator: ComparisonOperator.GREATER_OR_EQUAL,
      threshold: 60,
      category: RecommendationCategory.UMBRELLA,
      message: '',
      active: true,
    });
  }

  refreshWeatherCache(): void {
    this.weatherService.refreshObservations().subscribe({
      next: (res) => this.toast.success('Météo et prévisions', res.message),
    });
  }

}
