import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideAngularModule, Pencil, Plus, Trash2 } from 'lucide-angular';
import { Subscription } from 'rxjs';
import { localInputValue } from '../../core/api/mappers';
import { CityResolverService } from '../../core/services/city-resolver.service';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { TranslationService } from '../../core/services/translation.service';
import { City } from '../../models/city.model';
import { MeasurementKind, MeasurementsService } from '../../services/measurements.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { COLUMNS, FIELDS, FieldDef, FormValue, MeasurementRow, toBody, toForm, toLocalInput, toRow } from './measurement-forms';

const HOUR = 3_600_000;
const DAY = 24 * HOUR;
const PAGE = 10;

/** Gestion des mesures (ADMIN) : CRUD des observations, des prévisions et de la qualité de l'air. */
@Component({
  selector: 'ww-admin-measurements',
  standalone: true,
  imports: [
    DatePipe, FormsModule, ReactiveFormsModule, LucideAngularModule, TranslatePipe,
    EmptyStateComponent, ErrorStateComponent, LoadingSkeletonComponent,
  ],
  template: `
    <div class="space-y-6">
      <div>
        <h1 class="font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Gestion des mesures' | t }}</h1>
        <p class="mt-1 text-sm text-sky-100/80">{{ 'Ajoutez une mesure manquante, corrigez une valeur ou supprimez une erreur.' | t }}</p>
      </div>

      <div class="flex flex-wrap gap-2" role="tablist">
        @for (tab of tabs; track tab.kind) {
          <button
            type="button"
            role="tab"
            [attr.aria-selected]="kind() === tab.kind"
            (click)="selectKind(tab.kind)"
            class="rounded-xl border px-4 py-2 text-sm font-semibold transition-colors"
            [class]="kind() === tab.kind ? 'border-violet-300/50 bg-violet-500/35 text-white' : 'border-white/15 bg-white/5 text-sky-100/80 hover:bg-white/15'"
          >
            {{ tab.label | t }}
          </button>
        }
      </div>

      <!-- Filtres -->
      <div class="ww-glass-panel flex flex-wrap items-end gap-3 rounded-3xl p-5">
        <label class="block text-xs font-semibold text-sky-200">
          {{ 'Ville' | t }}
          <select [ngModel]="cityId()" (ngModelChange)="selectCity($event)" name="city" class="ww-glass-input mt-1 block w-44 rounded-xl px-3 py-2 text-sm">
            @for (city of cities(); track city.id) {
              <option [ngValue]="city.id">{{ city.name }}</option>
            }
          </select>
        </label>
        @if (kind() === 'forecasts') {
          <label class="block text-xs font-semibold text-sky-200">
            {{ 'Type de prévision' | t }}
            <select [ngModel]="granularity()" (ngModelChange)="selectGranularity($event)" name="granularity" class="ww-glass-input mt-1 block rounded-xl px-3 py-2 text-sm">
              <option value="HOURLY">{{ 'Heure par heure' | t }}</option>
              <option value="DAILY">{{ 'Par jour' | t }}</option>
            </select>
          </label>
        }
        <label class="block text-xs font-semibold text-sky-200">
          {{ 'Du' | t }}
          <input type="datetime-local" [(ngModel)]="from" name="from" class="ww-glass-input mt-1 block rounded-xl px-3 py-2 text-sm" />
        </label>
        <label class="block text-xs font-semibold text-sky-200">
          {{ 'Au' | t }}
          <input type="datetime-local" [(ngModel)]="to" name="to" class="ww-glass-input mt-1 block rounded-xl px-3 py-2 text-sm" />
        </label>
        <button type="button" (click)="load()" [disabled]="!cityId() || !from || !to" class="rounded-xl border border-white/20 bg-white/10 px-4 py-2 text-sm font-semibold text-white hover:bg-white/20 disabled:opacity-50">
          {{ 'Afficher' | t }}
        </button>
      </div>

      <div class="grid gap-6 xl:grid-cols-12">
        <!-- Ajout / modification -->
        <form [formGroup]="form" (ngSubmit)="save()" #formPanel class="ww-glass-panel order-2 h-fit scroll-mt-24 rounded-3xl p-6 xl:order-1 xl:col-span-4">
          <h2 class="font-display text-base font-bold text-white">
            {{ (editing() ? 'Modifier la mesure' : 'Ajouter une mesure') | t }}
          </h2>
          <p class="mt-1 text-xs text-sky-100/75">{{ selectedCity()?.name }}</p>
          <div class="mt-4 grid grid-cols-2 gap-3">
            @for (field of fields(); track kind() + field.key) {
              <div [class.col-span-2]="field.type !== 'number'">
                <label [for]="'m-' + field.key" class="block text-xs font-semibold text-sky-200">
                  {{ field.label | t }}@if (field.required) { * }
                </label>
                @if (field.type === 'select') {
                  <select [id]="'m-' + field.key" [formControlName]="field.key" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                    <option [ngValue]="null">—</option>
                    @for (option of optionsOf(field); track option) {
                      <option [ngValue]="option">{{ option | t }}</option>
                    }
                  </select>
                } @else {
                  <input
                    [id]="'m-' + field.key"
                    [type]="field.type === 'datetime' ? 'datetime-local' : 'number'"
                    [step]="field.type === 'datetime' ? 60 : 'any'"
                    [formControlName]="field.key"
                    class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm font-mono-tabular"
                  />
                }
                @if (form.get(field.key)?.touched && form.get(field.key)?.errors; as errors) {
                  <p class="mt-1 text-xs text-rose-300">{{ errorText(field, errors) }}</p>
                }
              </div>
            }
          </div>
          @if (formError(); as message) {
            <p class="mt-3 text-xs font-semibold text-rose-300" role="alert">{{ message | t }}</p>
          }
          @if (kind() === 'forecasts') {
            <p class="mt-3 text-xs text-amber-200">{{ 'Les prévisions à venir sont remplacées à la prochaine mise à jour automatique de la ville.' | t }}</p>
          }
          <div class="mt-5 flex gap-2">
            <button
              type="submit"
              [disabled]="saving() || !cityId()"
              class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md hover:brightness-110 disabled:opacity-50"
            >
              @if (!editing()) { <lucide-icon [img]="PlusIcon" [size]="16"></lucide-icon> }
              {{ (editing() ? 'Enregistrer' : 'Ajouter') | t }}
            </button>
            @if (editing()) {
              <button type="button" (click)="resetForm()" class="rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-medium text-white hover:bg-white/20">
                {{ 'Annuler' | t }}
              </button>
            }
          </div>
        </form>

        <!-- Liste -->
        <div class="ww-glass-panel order-1 rounded-3xl p-6 xl:order-2 xl:col-span-8">
          <div class="flex items-center justify-between gap-3">
            <h2 class="font-display text-base font-bold text-white">{{ 'Mesures enregistrées' | t }} ({{ rows().length }})</h2>
            <button type="button" (click)="resetForm(); showForm(formPanel)" class="rounded-xl border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-semibold text-white hover:bg-white/20 xl:hidden">
              {{ 'Ajouter une mesure' | t }}
            </button>
          </div>
          <div class="mt-4">
            @if (loading()) {
              <ww-loading-skeleton [rows]="5"></ww-loading-skeleton>
            } @else if (errorMessage()) {
              <ww-error-state [message]="errorMessage()!" (retry)="cities().length ? load() : loadCities()"></ww-error-state>
            } @else if (rows().length === 0) {
              <ww-empty-state title="Aucune mesure" description="Changez de ville ou de période, ou ajoutez une mesure."></ww-empty-state>
            } @else {
              <div class="overflow-x-auto">
                <table class="w-full text-start text-sm">
                  <thead class="border-b border-white/15 bg-slate-950/35 text-xs font-semibold text-sky-200">
                    <tr>
                      <th class="px-3 py-3 text-start">{{ 'Date' | t }}</th>
                      @for (column of columns(); track column) {
                        <th class="px-3 py-3 text-start">{{ column | t }}</th>
                      }
                      <th class="px-3 py-3 text-end">{{ 'Actions' | t }}</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-white/10">
                    @for (row of rows().slice(0, limit()); track row.id) {
                      <tr [class]="editing()?.id === row.id ? 'bg-violet-500/20' : 'hover:bg-white/5'">
                        <td class="whitespace-nowrap px-3 py-2.5 font-mono-tabular text-xs text-sky-100">{{ row.date | date: 'dd/MM/yyyy HH:mm' }}</td>
                        @for (cell of row.cells; track $index) {
                          <td class="px-3 py-2.5 text-white/90">{{ cell | t }}</td>
                        }
                        <td class="whitespace-nowrap px-3 py-2.5 text-end">
                          <button type="button" (click)="edit(row); showForm(formPanel)" [title]="'Modifier' | t" [attr.aria-label]="'Modifier' | t" class="rounded-lg p-2 text-sky-200 hover:bg-white/15 hover:text-white">
                            <lucide-icon [img]="EditIcon" [size]="16"></lucide-icon>
                          </button>
                          <button type="button" (click)="remove(row)" [title]="'Supprimer' | t" [attr.aria-label]="'Supprimer' | t" class="rounded-lg p-2 text-sky-200 hover:bg-rose-500/25 hover:text-rose-200">
                            <lucide-icon [img]="TrashIcon" [size]="16"></lucide-icon>
                          </button>
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
              @if (rows().length > limit()) {
                <button type="button" (click)="limit.set(limit() + 10)" class="mt-4 w-full rounded-xl border border-white/15 bg-white/5 py-2 text-xs font-semibold text-sky-100 hover:bg-white/15">
                  {{ 'Afficher plus' | t }}
                </button>
              }
            }
          </div>
        </div>
      </div>
    </div>
  `,
})
export class AdminMeasurementsComponent implements OnInit {
  private readonly measurements = inject(MeasurementsService);
  private readonly cityResolver = inject(CityResolverService);
  private readonly toast = inject(NotificationToastService);
  private readonly i18n = inject(TranslationService);

  readonly PlusIcon = Plus;
  readonly EditIcon = Pencil;
  readonly TrashIcon = Trash2;

  readonly tabs: { kind: MeasurementKind; label: string }[] = [
    { kind: 'observations', label: 'Observations météo' },
    { kind: 'forecasts', label: 'Prévisions' },
    { kind: 'air', label: 'Qualité de l’air' },
  ];

  readonly kind = signal<MeasurementKind>('observations');
  readonly cities = signal<City[]>([]);
  readonly cityId = signal<number | null>(null);
  readonly selectedCity = computed(() => this.cities().find((c) => c.id === this.cityId()));
  readonly granularity = signal<'HOURLY' | 'DAILY'>('HOURLY');
  readonly fields = computed(() => FIELDS[this.kind()]);
  readonly columns = computed(() => COLUMNS[this.kind()]);

  readonly rows = signal<MeasurementRow[]>([]);
  readonly limit = signal(PAGE);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly formError = signal<string | null>(null);
  readonly editing = signal<MeasurementRow | null>(null);

  from = '';
  to = '';
  form = new FormGroup<Record<string, FormControl>>({});
  private request?: Subscription;

  ngOnInit(): void {
    this.resetPeriod();
    this.resetForm();
    this.loadCities();
  }

  loadCities(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.cityResolver.listAll().subscribe({
      next: (cities) => {
        this.cities.set(cities);
        this.cityId.set(cities[0]?.id ?? null);
        this.load();
      },
      error: (err) => this.showError(err),
    });
  }

  selectKind(kind: MeasurementKind): void {
    if (kind === this.kind()) return;
    this.kind.set(kind);
    this.resetPeriod();
    this.resetForm();
    this.load();
  }

  selectCity(id: number): void {
    this.cityId.set(id);
    this.resetForm();
    this.load();
  }

  selectGranularity(granularity: 'HOURLY' | 'DAILY'): void {
    this.granularity.set(granularity);
    this.resetPeriod();
    this.resetForm();
    this.load();
  }

  load(): void {
    const cityId = this.cityId();
    this.request?.unsubscribe(); // une réponse en retard n'écrase pas la nouvelle sélection
    this.limit.set(PAGE);
    if (!cityId || !this.from || !this.to) {
      this.rows.set([]);
      this.loading.set(false);
      return;
    }
    const kind = this.kind();
    this.loading.set(true);
    this.errorMessage.set(null);
    this.request = this.measurements
      .list(kind, { cityId, from: this.from, to: this.to, granularity: this.granularity() })
      .subscribe({
        next: (list) => {
          this.rows.set(list.map((dto) => toRow(kind, dto)));
          this.loading.set(false);
        },
        error: (err) => this.showError(err),
      });
  }

  edit(row: MeasurementRow): void {
    this.formError.set(null);
    this.editing.set(row);
    this.form = this.buildForm(toForm(this.kind(), row.source));
  }

  /** Sur petit écran le formulaire est sous la liste : on y amène l'administrateur. */
  showForm(panel: HTMLElement): void {
    panel.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  save(): void {
    const city = this.selectedCity();
    if (!city) return;
    this.form.markAllAsTouched();
    this.formError.set(null);
    if (this.form.invalid) return;

    const kind = this.kind();
    const value = this.form.getRawValue() as FormValue;
    const problem = this.checkValues(kind, value);
    if (problem) {
      this.formError.set(problem);
      return;
    }

    const row = this.editing();
    const body = toBody(kind, value, city, this.granularity(), row?.source);
    this.saving.set(true);
    (row ? this.measurements.update(kind, row.id, body) : this.measurements.create(kind, body)).subscribe({
      next: () => {
        this.saving.set(false);
        this.includeInPeriod(String(value['observedAt'] ?? value['startTime']));
        this.resetForm();
        this.toast.success(row ? 'Mesure modifiée' : 'Mesure ajoutée', city.name);
        this.load();
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.formError.set(this.saveErrorText(err));
      },
    });
  }

  remove(row: MeasurementRow): void {
    if (!window.confirm(this.i18n.t('Supprimer définitivement cette mesure ?'))) return;
    this.measurements.delete(this.kind(), row.id).subscribe({
      next: () => {
        if (this.editing()?.id === row.id) this.resetForm();
        this.rows.update((rows) => rows.filter((r) => r.id !== row.id));
        this.toast.success('Mesure supprimée', this.selectedCity()?.name);
      },
      error: (err: HttpErrorResponse) => {
        if (err.status === 404) this.load(); // déjà supprimée ailleurs
      },
    });
  }

  resetForm(): void {
    this.editing.set(null);
    this.formError.set(null);
    const length = this.granularity() === 'DAILY' ? DAY : HOUR;
    this.form = this.buildForm(
      this.kind() === 'forecasts'
        ? { startTime: localInputValue(), endTime: localInputValue(length) }
        : { observedAt: localInputValue() }
    );
  }

  /** Garde la valeur d'origine si elle ne fait pas partie des choix habituels. */
  optionsOf(field: FieldDef): string[] {
    const options = field.options ?? [];
    const current = this.editing() ? toForm(this.kind(), this.editing()!.source)[field.key] : null;
    return typeof current === 'string' && current && !options.includes(current) ? [current, ...options] : options;
  }

  errorText(field: FieldDef, errors: Record<string, unknown>): string {
    if (errors['required']) return this.i18n.t('Champ obligatoire');
    if (field.max === undefined) return this.i18n.t('Valeur minimale : {{min}}', { min: field.min ?? 0 });
    return this.i18n.t('Valeur entre {{min}} et {{max}}', { min: field.min ?? 0, max: field.max });
  }

  private checkValues(kind: MeasurementKind, v: FormValue): string | null {
    if (kind === 'forecasts') {
      if (new Date(String(v['endTime'])) <= new Date(String(v['startTime']))) return 'La fin doit être après le début.';
      if (Number(v['temperatureMin']) > Number(v['temperatureMax'])) return 'La température min doit être inférieure ou égale à la max.';
      return null;
    }
    return new Date(String(v['observedAt'])).getTime() > Date.now() ? 'La date de la mesure ne peut pas être dans le futur.' : null;
  }

  private buildForm(values: FormValue): FormGroup<Record<string, FormControl>> {
    const controls: Record<string, FormControl> = {};
    for (const f of FIELDS[this.kind()]) {
      const validators = [];
      if (f.required) validators.push(Validators.required);
      if (f.min !== undefined) validators.push(Validators.min(f.min));
      if (f.max !== undefined) validators.push(Validators.max(f.max));
      controls[f.key] = new FormControl(values[f.key] ?? null, validators);
    }
    return new FormGroup(controls);
  }

  /** Observations et air : les 7 derniers jours. Prévisions : à partir de maintenant. */
  private resetPeriod(): void {
    if (this.kind() === 'forecasts') {
      const daily = this.granularity() === 'DAILY';
      this.from = daily ? localInputValue(-DAY) : localInputValue(-HOUR);
      this.to = localInputValue(daily ? 7 * DAY : 2 * DAY);
    } else {
      this.from = localInputValue(-7 * DAY);
      this.to = localInputValue(HOUR);
    }
  }

  /** La mesure enregistrée doit être visible dans la liste, même hors de la période affichée. */
  private includeInPeriod(date: string): void {
    if (date < this.from) this.from = date;
    if (date >= this.to) this.to = toLocalInput(new Date(new Date(date).getTime() + 60_000).toISOString());
  }

  private saveErrorText(err: HttpErrorResponse): string {
    if (err.status === 409) return 'Une mesure existe déjà pour cette ville à cette date.';
    if (err.status === 404) return 'Cette mesure ou cette ville n’existe plus. Actualisez la liste.';
    if (err.status === 400) return 'Certaines valeurs ne sont pas valides. Vérifiez le formulaire.';
    return err.error?.message ?? 'Une erreur inattendue est survenue.';
  }

  private showError(err: HttpErrorResponse): void {
    this.rows.set([]);
    this.loading.set(false);
    this.errorMessage.set(err.error?.message ?? 'Une erreur inattendue est survenue.');
  }
}
