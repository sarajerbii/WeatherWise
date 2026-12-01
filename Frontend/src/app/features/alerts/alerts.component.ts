import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Bell, Mail, Pencil, Plus, Trash2 } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { AlertNotification, AlertRule, WeatherAlert } from '../../models/alert.model';
import { City } from '../../models/city.model';
import { ComparisonOperator, Severity, WeatherParameter } from '../../models/enums';
import { CityFavoritesService } from '../../services/city-favorites.service';
import { WeatherAlertService } from '../../services/weather-alert.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';

@Component({
  selector: 'ww-alerts',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    LucideAngularModule,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
  ],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wider text-rose-300">Surveillance & Seuils</p>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">Alertes météorologiques & Notifications</h1>
          <p class="mt-1 text-sm text-sky-100/80">
            Règles à seuils, alertes détectées et historique des e-mails SMTP (<code class="font-mono text-xs text-rose-200">/api/alerts</code>)
          </p>
        </div>

        <div class="flex items-center gap-1 rounded-2xl border border-white/15 bg-slate-950/45 p-1.5">
          <button
            type="button"
            (click)="activeTab.set('rules')"
            class="rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'rules' ? 'bg-gradient-to-r from-rose-500 to-orange-500 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            Mes règles ({{ rules().length }})
          </button>
          <button
            type="button"
            (click)="activeTab.set('alerts')"
            class="rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'alerts' ? 'bg-gradient-to-r from-rose-500 to-orange-500 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            Alertes ({{ alerts().length }})
          </button>
          <button
            type="button"
            (click)="activeTab.set('notifications')"
            class="rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-all duration-200"
            [class]="activeTab() === 'notifications' ? 'bg-gradient-to-r from-rose-500 to-orange-500 text-white' : 'text-sky-100/75 hover:text-white'"
          >
            Notifications ({{ notifications().length }})
          </button>
        </div>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadAll()"></ww-error-state>
      } @else {
        @if (activeTab() === 'rules') {
          <div class="grid gap-6 lg:grid-cols-12">
            <!-- Form -->
            <form
              [formGroup]="ruleForm"
              (ngSubmit)="saveRule()"
              class="ww-glass-panel h-fit rounded-3xl p-6 lg:col-span-5"
            >
              <h2 class="font-display text-base font-bold text-white">
                {{ editingRuleId() ? 'Modifier la règle d’alerte' : 'Nouvelle règle d’alerte' }}
              </h2>

              <div class="mt-4 space-y-4">
                <div>
                  <label class="block text-xs font-semibold text-sky-200">Nom de la règle</label>
                  <input
                    type="text"
                    formControlName="name"
                    placeholder="Ex: Vent fort Tunis"
                    class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm"
                  />
                </div>

                <div>
                  <label class="block text-xs font-semibold text-sky-200">Ville surveillée</label>
                  <select formControlName="cityName" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                    @for (c of availableCities(); track c.id) {
                      <option [value]="c.name">{{ c.name }} ({{ c.country }})</option>
                    }
                    <option value="Tunis">Tunis</option>
                    <option value="Sousse">Sousse</option>
                    <option value="Paris">Paris</option>
                  </select>
                </div>

                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">Paramètre</label>
                    <select formControlName="parameter" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (p of parameters; track p) {
                        <option [value]="p">{{ p }}</option>
                      }
                    </select>
                  </div>
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">Opérateur</label>
                    <select formControlName="operator" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (op of operators; track op) {
                        <option [value]="op">{{ op }}</option>
                      }
                    </select>
                  </div>
                </div>

                <div class="grid grid-cols-2 gap-3">
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">Seuil</label>
                    <input
                      type="number"
                      step="0.5"
                      formControlName="threshold"
                      class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular"
                    />
                  </div>
                  <div>
                    <label class="block text-xs font-semibold text-sky-200">Gravité</label>
                    <select formControlName="severity" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                      @for (sev of severities; track sev) {
                        <option [value]="sev">{{ sev }}</option>
                      }
                    </select>
                  </div>
                </div>

                <label class="flex items-center gap-2 text-sm text-sky-100">
                  <input type="checkbox" formControlName="active" class="h-4 w-4 rounded border-white/30 bg-white/10 text-rose-500" />
                  Règle active
                </label>

                <div class="flex items-center gap-2 pt-2">
                  <button
                    type="submit"
                    [disabled]="ruleForm.invalid"
                    class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-rose-500 to-orange-500 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110 disabled:opacity-50"
                  >
                    <lucide-icon [img]="PlusIcon" class="h-4 w-4"></lucide-icon>
                    {{ editingRuleId() ? 'Mettre à jour' : 'Créer la règle' }}
                  </button>
                  @if (editingRuleId()) {
                    <button
                      type="button"
                      (click)="cancelEdit()"
                      class="rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-medium text-white hover:bg-white/20"
                    >
                      Annuler
                    </button>
                  }
                </div>
              </div>
            </form>

            <!-- Rules List -->
            <div class="space-y-3 lg:col-span-7">
              @if (rules().length === 0) {
                <ww-empty-state
                  title="Aucune règle d’alerte configurée"
                  description="Créez votre première règle à gauche pour être notifié lors d’un dépassement de seuil."
                ></ww-empty-state>
              } @else {
                @for (rule of rules(); track rule.id) {
                  <div
                    class="ww-glass-panel flex items-start justify-between gap-4 rounded-2xl p-5 transition-all duration-200 hover:-translate-y-0.5"
                    [class]="rule.severity === 'CRITICAL' ? 'border-rose-400/45 bg-rose-500/15' : rule.severity === 'WARNING' ? 'border-amber-400/45 bg-amber-500/15' : 'border-sky-400/40 bg-sky-500/15'"
                  >
                    <div>
                      <div class="flex items-center gap-2 text-xs font-bold">
                        <span
                          [class.text-rose-200]="rule.severity === 'CRITICAL'"
                          [class.text-amber-200]="rule.severity === 'WARNING'"
                          [class.text-sky-200]="rule.severity === 'INFO'"
                        >
                          {{ rule.severity }}
                        </span>
                        <span class="text-white/30">·</span>
                        <span class="text-sky-100/80">{{ rule.active ? 'Active' : 'Inactive' }}</span>
                        @if (rule.city?.name || rule.cityName) {
                          <span class="text-white/30">·</span>
                          <span class="text-white">{{ rule.city?.name || rule.cityName }}</span>
                        }
                      </div>
                      <h3 class="mt-1 font-display text-base font-bold text-white">{{ rule.name }}</h3>
                      <p class="mt-1 font-mono-tabular text-xs text-sky-100/80">
                        {{ rule.parameter }} {{ rule.operator }} {{ rule.threshold }}
                      </p>
                    </div>
                    <div class="flex items-center gap-1">
                      <button
                        type="button"
                        (click)="editRule(rule)"
                        class="rounded-lg p-2 text-sky-200 hover:bg-white/15 hover:text-white"
                        title="Modifier"
                      >
                        <lucide-icon [img]="EditIcon" class="h-4 w-4"></lucide-icon>
                      </button>
                      <button
                        type="button"
                        (click)="deleteRule(rule.id)"
                        class="rounded-lg p-2 text-sky-200 hover:bg-rose-500/30 hover:text-rose-200"
                        title="Supprimer"
                      >
                        <lucide-icon [img]="TrashIcon" class="h-4 w-4"></lucide-icon>
                      </button>
                    </div>
                  </div>
                }
              }
            </div>
          </div>
        }

        @if (activeTab() === 'alerts') {
          @if (alerts().length === 0) {
            <ww-empty-state title="Aucune alerte détectée" description="Aucun dépassement de seuil n’a encore été enregistré."></ww-empty-state>
          } @else {
            <div class="ww-glass-panel overflow-x-auto rounded-3xl">
              <table class="w-full text-left text-sm">
                <thead class="border-b border-white/15 bg-slate-950/35 text-xs font-semibold text-sky-200">
                  <tr>
                    <th class="px-4 py-3">Date</th>
                    <th class="px-4 py-3">Gravité</th>
                    <th class="px-4 py-3">Statut</th>
                    <th class="px-4 py-3 text-right">Valeur mesurée</th>
                    <th class="px-4 py-3">Message</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-white/10">
                  @for (a of alerts(); track a.id) {
                    <tr class="hover:bg-white/5">
                      <td class="px-4 py-3 font-mono-tabular text-xs text-sky-200">{{ a.triggeredAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                      <td class="px-4 py-3 text-xs font-bold"
                        [class.text-rose-300]="a.severity === 'CRITICAL'"
                        [class.text-amber-300]="a.severity === 'WARNING'"
                        [class.text-sky-300]="a.severity === 'INFO'">
                        {{ a.severity }}
                      </td>
                      <td class="px-4 py-3 text-xs font-medium text-sky-100">{{ a.status }}</td>
                      <td class="px-4 py-3 text-right font-mono-tabular font-semibold text-white">{{ a.measuredValue }}</td>
                      <td class="px-4 py-3 text-white/90">{{ a.message }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        }

        @if (activeTab() === 'notifications') {
          @if (notifications().length === 0) {
            <ww-empty-state title="Historique des notifications vide" description="Aucune notification e-mail SMTP n’a encore été envoyée."></ww-empty-state>
          } @else {
            <div class="ww-glass-panel overflow-x-auto rounded-3xl">
              <table class="w-full text-left text-sm">
                <thead class="border-b border-white/15 bg-slate-950/35 text-xs font-semibold text-sky-200">
                  <tr>
                    <th class="px-4 py-3">Date d’envoi</th>
                    <th class="px-4 py-3">Canal</th>
                    <th class="px-4 py-3">Statut</th>
                    <th class="px-4 py-3 text-right">Tentatives</th>
                    <th class="px-4 py-3">Détail / Erreur</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-white/10">
                  @for (n of notifications(); track n.id) {
                    <tr class="hover:bg-white/5">
                      <td class="px-4 py-3 font-mono-tabular text-xs text-sky-200">{{ n.sentAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                      <td class="px-4 py-3 text-xs font-medium text-white">
                        <span class="inline-flex items-center gap-1.5">
                          <lucide-icon [img]="MailIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
                          {{ n.channel }}
                        </span>
                      </td>
                      <td class="px-4 py-3 text-xs font-semibold"
                        [class.text-emerald-300]="n.status === 'SENT'"
                        [class.text-amber-300]="n.status === 'PENDING'"
                        [class.text-rose-300]="n.status === 'FAILED'">
                        {{ n.status }}
                      </td>
                      <td class="px-4 py-3 text-right font-mono-tabular text-white">{{ n.attempts }}</td>
                      <td class="px-4 py-3 text-xs text-sky-100/80">{{ n.errorMessage || 'Livraison confirmée' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        }
      }
    </div>
  `,
})
export class AlertsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly alertService = inject(WeatherAlertService);
  private readonly cityService = inject(CityFavoritesService);
  private readonly toast = inject(NotificationToastService);

  readonly activeTab = signal<'rules' | 'alerts' | 'notifications'>('rules');
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly editingRuleId = signal<number | null>(null);

  readonly rules = signal<AlertRule[]>([]);
  readonly alerts = signal<WeatherAlert[]>([]);
  readonly notifications = signal<AlertNotification[]>([]);
  readonly availableCities = signal<City[]>([]);

  readonly parameters = Object.values(WeatherParameter);
  readonly operators = Object.values(ComparisonOperator);
  readonly severities = Object.values(Severity);

  readonly BellIcon = Bell;
  readonly PlusIcon = Plus;
  readonly EditIcon = Pencil;
  readonly TrashIcon = Trash2;
  readonly MailIcon = Mail;

  readonly ruleForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    cityName: ['Tunis', Validators.required],
    parameter: [WeatherParameter.TEMPERATURE, Validators.required],
    operator: [ComparisonOperator.GREATER_THAN, Validators.required],
    threshold: [35, Validators.required],
    severity: [Severity.WARNING, Validators.required],
    active: [true],
  });

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      rules: this.alertService.getMyRules().pipe(catchError((err) => of({ __err: err }))),
      alerts: this.alertService.getMyAlerts().pipe(catchError(() => of([] as WeatherAlert[]))),
      notifications: this.alertService.getNotificationHistory().pipe(catchError(() => of([] as AlertNotification[]))),
      favorites: this.cityService.getFavorites().pipe(catchError(() => of([]))),
    }).subscribe(({ rules, alerts, notifications, favorites }) => {
      if (!Array.isArray(rules) && '__err' in rules) {
        this.errorMessage.set(rules.__err?.error?.message || 'Service Weather-Alert-Service inaccessible.');
      } else if (Array.isArray(rules)) {
        this.rules.set(rules);
      }

      this.alerts.set(alerts);
      this.notifications.set(notifications);
      this.availableCities.set(favorites.map((f) => f.city));
      this.loading.set(false);
    });
  }

  saveRule(): void {
    if (this.ruleForm.invalid) return;
    const raw = this.ruleForm.getRawValue();
    const matchedCity = this.availableCities().find((c) => c.name === raw.cityName);

    const payload = {
      name: raw.name,
      parameter: raw.parameter,
      operator: raw.operator,
      threshold: Number(raw.threshold),
      severity: raw.severity,
      active: raw.active,
      cityName: raw.cityName,
      cityId: matchedCity?.id,
    };

    const editId = this.editingRuleId();
    if (editId) {
      this.alertService.updateRule(editId, payload).subscribe({
        next: (updated) => {
          this.rules.update((list) => list.map((r) => (r.id === editId ? updated : r)));
          this.cancelEdit();
          this.toast.success('Règle mise à jour', updated.name);
        },
      });
    } else {
      this.alertService.createRule(payload).subscribe({
        next: (created) => {
          this.rules.update((list) => [created, ...list]);
          this.ruleForm.reset({
            name: '',
            cityName: 'Tunis',
            parameter: WeatherParameter.TEMPERATURE,
            operator: ComparisonOperator.GREATER_THAN,
            threshold: 35,
            severity: Severity.WARNING,
            active: true,
          });
          this.toast.success('Règle d’alerte créée', created.name);
        },
      });
    }
  }

  editRule(rule: AlertRule): void {
    this.editingRuleId.set(rule.id);
    this.ruleForm.patchValue({
      name: rule.name,
      cityName: rule.city?.name || rule.cityName || 'Tunis',
      parameter: rule.parameter,
      operator: rule.operator,
      threshold: rule.threshold,
      severity: rule.severity,
      active: rule.active,
    });
  }

  cancelEdit(): void {
    this.editingRuleId.set(null);
    this.ruleForm.reset({
      name: '',
      cityName: 'Tunis',
      parameter: WeatherParameter.TEMPERATURE,
      operator: ComparisonOperator.GREATER_THAN,
      threshold: 35,
      severity: Severity.WARNING,
      active: true,
    });
  }

  deleteRule(id: number): void {
    this.alertService.deleteRule(id).subscribe({
      next: () => {
        this.rules.update((list) => list.filter((r) => r.id !== id));
        this.toast.success('Règle supprimée');
      },
    });
  }
}
