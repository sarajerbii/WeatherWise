import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Calendar, Compass, MapPin, Plus, Trash2 } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { AirQualityObservationDto } from '../../core/api/api-dto';
import { mapAirQuality } from '../../core/api/mappers';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { City } from '../../models/city.model';
import { TripStatus } from '../../models/enums';
import { Trip, TripSummaryResponse } from '../../models/trip.model';
import { CityFavoritesService } from '../../services/city-favorites.service';
import { TripPlannerService } from '../../services/trip-planner.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { RiskLabelComponent } from '../../shared/components/risk-label.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { resolveAqiDescription } from '../../shared/utils/label-formatters';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

@Component({
  selector: 'ww-trips',
  providers: [UnitTempPipe, UnitWindPipe],
  standalone: true,
  imports: [
    TranslatePipe,
    DatePipe,
    ReactiveFormsModule,
    LucideAngularModule,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
    RiskLabelComponent,
  ],
  template: `
    <div class="space-y-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-teal-300">{{ 'Itinéraires & Prévisions' | t }}</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Planification des voyages' | t }}</h1>
        <p class="mt-1 text-sm text-sky-100/80">
          {{ 'Préparez chaque étape avec la météo, la qualité de l’air et des conseils.' | t }}
        </p>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="4"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadTrips()"></ww-error-state>
      } @else {
        <div class="grid gap-6 lg:grid-cols-12">
          <!-- Create Trip Form -->
          <form [formGroup]="tripForm" (ngSubmit)="createTrip()" class="ww-glass-panel h-fit rounded-3xl p-6 lg:col-span-4">
            <h2 class="font-display text-base font-bold text-white">{{ 'Nouveau voyage' | t }}</h2>
            <div class="mt-4 space-y-3.5">
              <div>
                <label class="block text-xs font-semibold text-sky-200">{{ 'Titre' | t }}</label>
                <input type="text" formControlName="title" [placeholder]="'Ex: Tournée Méditerranée' | t" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm" />
              </div>
              <div>
                <label class="block text-xs font-semibold text-sky-200">{{ 'Description' | t }}</label>
                <textarea formControlName="description" rows="2" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm"></textarea>
              </div>
              <div class="grid grid-cols-2 gap-2.5">
                <div>
                  <label class="block text-xs font-semibold text-sky-200">{{ 'Début' | t }}</label>
                  <input type="date" formControlName="startDate" class="ww-glass-input mt-1 w-full rounded-xl px-2.5 py-2 text-xs font-mono-tabular" />
                </div>
                <div>
                  <label class="block text-xs font-semibold text-sky-200">{{ 'Fin' | t }}</label>
                  <input type="date" formControlName="endDate" class="ww-glass-input mt-1 w-full rounded-xl px-2.5 py-2 text-xs font-mono-tabular" />
                </div>
              </div>
              <div>
                <label class="block text-xs font-semibold text-sky-200">{{ 'Statut' | t }}</label>
                <select formControlName="status" class="ww-glass-input mt-1 w-full rounded-xl px-3 py-2 text-sm">
                  @for (st of statuses; track st) {
                    <option [value]="st">{{ st | t }}</option>
                  }
                </select>
              </div>
              <button
                type="submit"
                [disabled]="tripForm.invalid"
                class="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-cyan-400 to-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
              >
                <lucide-icon [img]="PlusIcon" class="h-4 w-4"></lucide-icon>
                {{ 'Créer le voyage' | t }}
              </button>
            </div>
          </form>

          <!-- Trips List & Detail -->
          <div class="space-y-6 lg:col-span-8">
            @if (trips().length === 0) {
              <ww-empty-state title="Aucun voyage planifié" description="Créez votre premier voyage à gauche puis ajoutez vos villes d’étape."></ww-empty-state>
            } @else {
              @for (trip of trips(); track trip.id) {
                <div class="ww-glass-panel rounded-3xl p-6 transition-all duration-200">
                  <div class="flex flex-wrap items-start justify-between gap-4 border-b border-white/15 pb-4">
                    <div>
                      <div class="flex items-center gap-2 text-xs text-sky-200/80">
                        <span class="font-bold text-teal-300">{{ trip.status | t }}</span>
                        <span>·</span>
                        <span class="font-mono-tabular">{{ trip.startDate | date: 'dd/MM/yyyy' }} → {{ trip.endDate | date: 'dd/MM/yyyy' }}</span>
                      </div>
                      <h3 class="mt-1 font-display text-lg font-bold text-white">{{ trip.title }}</h3>
                      @if (trip.description) {
                        <p class="mt-1 text-sm text-sky-100/80">{{ trip.description | t }}</p>
                      }
                    </div>

                    <div class="flex items-center gap-2">
                      <button
                        type="button"
                        (click)="loadSummary(trip.id)"
                        class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-3.5 py-2 text-xs font-semibold text-white shadow-sm transition-all hover:brightness-110"
                      >
                        {{ 'Analyser météo & risques' | t }}
                      </button>
                      <button
                        type="button"
                        (click)="deleteTrip(trip.id)"
                        class="rounded-lg p-2 text-sky-200 hover:bg-rose-500/25 hover:text-rose-200"
                        [title]="'Supprimer le voyage' | t"
                      >
                        <lucide-icon [img]="TrashIcon" class="h-4 w-4"></lucide-icon>
                      </button>
                    </div>
                  </div>

                  <!-- Stops -->
                  <div class="mt-4 space-y-3">
                    <h4 class="text-xs font-semibold uppercase tracking-wide text-sky-200/75">
                      {{ 'Étapes' | t }} ({{ trip.stops.length }})
                    </h4>

                    @for (stop of trip.stops; track stop.id) {
                      <div class="flex flex-col gap-2 rounded-2xl border border-white/15 bg-white/5 p-4 sm:flex-row sm:items-center sm:justify-between">
                        <div>
                          <p class="flex items-center gap-1.5 text-sm font-bold text-white">
                            <lucide-icon [img]="PinIcon" class="h-4 w-4 text-teal-300"></lucide-icon>
                            {{ stop.city?.name || stop.cityName || ('Ville' | t) }}
                          </p>
                          <p class="mt-0.5 font-mono-tabular text-xs text-sky-200/80">
                            {{ stop.arrivalDate }} → {{ stop.departureDate }}
                          </p>
                          @if (stop.weatherSummary) {
                            <p class="mt-1 text-xs text-sky-100/90">{{ summaryText(stop.weatherSummary) }}</p>
                          }
                        </div>
                        <div class="text-end">
                          <span class="text-xs text-sky-200/80">{{ 'Risque' | t }} : </span>
                          <ww-risk-label [level]="stop.riskLevel"></ww-risk-label>
                        </div>
                      </div>
                    }

                    <!-- Add Stop Inline Form -->
                    <form [formGroup]="stopForm" (ngSubmit)="addStop(trip.id)" class="mt-3 flex flex-wrap items-end gap-2 border-t border-white/15 pt-3">
                      <select formControlName="cityId" class="ww-glass-input rounded-xl px-3 py-1.5 text-xs">
                        @for (c of cities(); track c.id) {
                          <option [value]="c.id">{{ c.name }} ({{ c.country }})</option>
                        }
                      </select>
                      <input type="date" formControlName="arrivalDate" class="ww-glass-input rounded-xl px-2.5 py-1.5 text-xs font-mono-tabular" />
                      <input type="date" formControlName="departureDate" class="ww-glass-input rounded-xl px-2.5 py-1.5 text-xs font-mono-tabular" />
                      <button
                        type="submit"
                        [disabled]="stopForm.invalid"
                        class="rounded-xl bg-gradient-to-r from-cyan-400 to-teal-600 px-3.5 py-1.5 text-xs font-semibold text-white shadow-sm hover:brightness-110"
                      >
                        + {{ 'Ajouter étape' | t }}
                      </button>
                    </form>
                  </div>

                  <!-- Summary Panel -->
                  @if (summaries()[trip.id]; as summary) {
                    <div class="mt-4 rounded-2xl border border-violet-300/30 bg-violet-500/15 p-4">
                      <div class="flex items-center justify-between text-xs font-bold text-violet-200">
                        <span>{{ 'Synthèse météo, air & recommandations du voyage' | t }}</span>
                        <span>{{ 'Risque global' | t }} : <ww-risk-label [level]="summary.overallRiskLevel"></ww-risk-label></span>
                      </div>
                      <div class="mt-2 space-y-1.5 text-xs text-sky-100">
                        @for (item of summary.stopsSummary; track $index) {
                          <div class="rounded-xl border border-white/10 bg-slate-950/25 p-3">
                            <p>
                              <strong class="text-white">{{ item.stop.city?.name || item.stop.cityName || ('Étape' | t) }} :</strong>
                              {{ summaryText(item.weatherSummary) }}
                            </p>
                            <p class="mt-1.5">
                              <strong class="text-emerald-300">{{ 'Qualité de l’air' | t }} :</strong>
                              @if (item.airQuality?.airQualityIndex?.aqiValue != null) {
                                {{ airText(item.airQuality!) }}
                              } @else {
                                <span class="text-sky-100/70">{{ 'Mesure indisponible pour le moment' | t }}</span>
                              }
                            </p>
                            @if (item.recommendations?.length) {
                              <p class="mt-1.5 font-semibold text-violet-200">{{ 'Recommandations' | t }}</p>
                              <ul class="ms-4 list-disc">
                                @for (rec of item.recommendations; track $index) {
                                  <li>{{ rec.message | t }}</li>
                                }
                              </ul>
                            }
                          </div>
                        }
                      </div>
                    </div>
                  }
                </div>
              }
            }
          </div>
        </div>
      }
    </div>
  `,
})
export class TripsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly tripService = inject(TripPlannerService);
  private readonly cityService = inject(CityFavoritesService);
  private readonly i18n = inject(TranslationService);
  private readonly unitTemp = inject(UnitTempPipe);
  private readonly unitWind = inject(UnitWindPipe);
  private readonly toast = inject(NotificationToastService);

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly trips = signal<Trip[]>([]);
  readonly cities = signal<City[]>([]);
  readonly summaries = signal<Record<number, TripSummaryResponse>>({});

  readonly statuses = Object.values(TripStatus);

  readonly CompassIcon = Compass;
  readonly CalendarIcon = Calendar;
  readonly PinIcon = MapPin;
  readonly PlusIcon = Plus;
  readonly TrashIcon = Trash2;

  readonly tripForm = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.minLength(2)]],
    description: [''],
    startDate: [new Date().toISOString().slice(0, 10), Validators.required],
    endDate: [new Date(Date.now() + 3 * 86400000).toISOString().slice(0, 10), Validators.required],
    status: [TripStatus.PLANNED, Validators.required],
  });

  readonly stopForm = this.fb.nonNullable.group({
    cityId: [1, Validators.required],
    arrivalDate: [new Date().toISOString().slice(0, 10), Validators.required],
    departureDate: [new Date(Date.now() + 86400000).toISOString().slice(0, 10), Validators.required],
  });

  /** Résumé écrit en français par Trip-Planner, réécrit dans la langue et les unités choisies. */
  summaryText(summary: string): string {
    const m = /^Température (?:(-?\d+) à|max) (-?\d+) °C(?:, vent jusqu'à (\d+) km\/h)?(?:, pluie jusqu'à (\d+) %)?(?:, conditions : (.+))?$/.exec(summary);
    if (!m) return this.i18n.t(summary);
    const temp = (v: string) => this.unitTemp.transform(Number(v));
    const parts = [`${this.i18n.t('Température')} ${m[1] ? temp(m[1]) + ' → ' : 'max '}${temp(m[2])}`];
    if (m[3]) parts.push(`${this.i18n.t('Vent max')} ${this.unitWind.transform(Number(m[3]))}`);
    if (m[4]) parts.push(`${this.i18n.t('Pluie max')} ${m[4]} %`);
    if (m[5]) parts.push(this.i18n.t(m[5]));
    return parts.join(' · ');
  }

  airText(dto: AirQualityObservationDto): string {
    const air = mapAirQuality(dto);
    return `${this.i18n.t('IQA')} ${air.aqi} · ${resolveAqiDescription(air.aqi, this.i18n.currentLanguage()).label} · ${this.i18n.t(air.healthAdvice)}`;
  }

  ngOnInit(): void {
    this.loadTrips();
  }

  loadTrips(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      trips: this.tripService.getMyTrips().pipe(catchError((err) => of({ __err: err }))),
      cities: this.cityService.listCities().pipe(catchError(() => of([] as City[]))),
    }).subscribe(({ trips, cities }) => {
      if (!Array.isArray(trips) && '__err' in trips) {
        this.errorMessage.set(trips.__err?.error?.message || 'Vos voyages sont momentanément indisponibles.');
      } else if (Array.isArray(trips)) {
        this.trips.set(trips);
      }
      this.cities.set(cities);
      if (cities.length && !cities.some((c) => c.id === Number(this.stopForm.getRawValue().cityId))) {
        this.stopForm.patchValue({ cityId: cities[0].id });
      }
      this.loading.set(false);
    });
  }

  createTrip(): void {
    if (this.tripForm.invalid) return;
    this.tripService.createTrip(this.tripForm.getRawValue()).subscribe({
      next: (created) => {
        this.trips.update((list) => [created, ...list]);
        this.tripForm.patchValue({ title: '', description: '' });
        this.toast.success('Voyage créé', created.title);
      },
    });
  }

  addStop(tripId: number): void {
    if (this.stopForm.invalid) return;
    const raw = this.stopForm.getRawValue();
    const city = this.cities().find((c) => c.id === Number(raw.cityId));
    if (!city) return;
    this.tripService
      .addStop(tripId, {
        cityId: city.id,
        cityName: city.name,
        country: city.country,
        arrivalDate: raw.arrivalDate,
        departureDate: raw.departureDate,
      })
      .subscribe({
        next: (stop) => {
          this.trips.update((list) =>
            list.map((t) => (t.id === tripId ? { ...t, stops: [...(t.stops || []), stop] } : t))
          );
          this.toast.success('Étape ajoutée au voyage');
        },
      });
  }

  loadSummary(tripId: number): void {
    this.tripService.getTripSummary(tripId).subscribe({
      next: (summary) => {
        this.summaries.update((m) => ({ ...m, [tripId]: summary }));
      },
    });
  }

  deleteTrip(id: number): void {
    this.tripService.deleteTrip(id).subscribe({
      next: () => {
        this.trips.update((list) => list.filter((t) => t.id !== id));
        this.toast.success('Voyage supprimé');
      },
    });
  }
}
