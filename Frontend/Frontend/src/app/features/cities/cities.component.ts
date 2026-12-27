import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CloudSun, MapPin, Search, Star, Trash2 } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { City } from '../../models/city.model';
import { WeatherObservation } from '../../models/weather.model';
import { CityFavoritesService } from '../../services/city-favorites.service';
import { WeatherDataService } from '../../services/weather-data.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { WeatherMapComponent, WeatherMapMarker, cityToMapMarker } from '../../shared/components/weather-map.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { resolveWeatherTheme } from '../../shared/utils/weather-theme';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

@Component({
  selector: 'ww-cities',
  standalone: true,
  imports: [
    TranslatePipe,
    ReactiveFormsModule,
    LucideAngularModule,
    UnitTempPipe,
    UnitWindPipe,
    LoadingSkeletonComponent,
    EmptyStateComponent,
    WeatherSceneComponent,
    WeatherMapComponent,
  ],
  template: `
    <div class="space-y-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-sky-300">{{ 'Exploration géographique' | t }}</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Recherche de villes' | t }}</h1>
        <p class="mt-1 text-sm text-sky-100/80">
          {{ 'Trouvez une ville par son nom ou sa position' | t }}
        </p>
      </div>

      <div class="grid gap-5 lg:grid-cols-2">
        <form [formGroup]="nameForm" (ngSubmit)="searchByName()" class="ww-glass-panel rounded-3xl p-5">
          <label class="block font-display text-sm font-bold text-white">{{ 'Rechercher par nom' | t }}</label>
          <div class="mt-3 flex gap-2">
            <input
              type="text"
              formControlName="name"
              [placeholder]="'Nom de la ville (ex: Tunis, Paris, Lyon)' | t"
              class="ww-glass-input flex-1 rounded-xl px-3.5 py-2.5 text-sm"
            />
            <button
              type="submit"
              [disabled]="nameForm.invalid"
              class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="SearchIcon" class="h-4 w-4"></lucide-icon>
              {{ 'Chercher' | t }}
            </button>
          </div>
        </form>

        <form [formGroup]="coordsForm" (ngSubmit)="searchByCoords()" class="ww-glass-panel rounded-3xl p-5">
          <label class="block font-display text-sm font-bold text-white">{{ 'Rechercher par coordonnées' | t }}</label>
          <div class="mt-3 flex flex-wrap gap-2">
            <input type="number" step="any" formControlName="lat" [placeholder]="'Latitude' | t" class="ww-glass-input w-28 flex-1 rounded-xl px-3 py-2.5 text-sm font-mono-tabular" />
            <input type="number" step="any" formControlName="lon" [placeholder]="'Longitude' | t" class="ww-glass-input w-28 flex-1 rounded-xl px-3 py-2.5 text-sm font-mono-tabular" />
            <button
              type="submit"
              [disabled]="coordsForm.invalid"
              class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-cyan-400 to-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 disabled:opacity-50"
            >
              <lucide-icon [img]="PinIcon" class="h-4 w-4"></lucide-icon>
              {{ 'Rechercher' | t }}
            </button>
          </div>
        </form>
      </div>

      <div class="ww-glass-panel rounded-3xl p-5">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <label class="block font-display text-sm font-bold text-white">{{ 'Ajouter une ville manquante' | t }}</label>
            <p class="mt-0.5 text-xs text-sky-100/70">
              {{ 'Elle sera ensuite disponible dans la recherche' | t }}
            </p>
          </div>
          <button
            type="button"
            (click)="showCreate.set(!showCreate())"
            class="inline-flex items-center rounded-xl border border-white/20 bg-white/10 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-white/20"
          >
            {{ showCreate() ? ('Fermer' | t) : ('+ Nouvelle ville' | t) }}
          </button>
        </div>

        @if (showCreate()) {
          <form [formGroup]="createForm" (ngSubmit)="createCity()" class="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <input type="text" formControlName="name" [placeholder]="'Nom (ex: Monastir)' | t" class="ww-glass-input rounded-xl px-3 py-2.5 text-sm" />
            <input type="text" formControlName="country" [placeholder]="'Pays (ex: Tunisie)' | t" class="ww-glass-input rounded-xl px-3 py-2.5 text-sm" />
            <input type="number" step="any" formControlName="latitude" [placeholder]="'Latitude' | t" class="ww-glass-input rounded-xl px-3 py-2.5 text-sm font-mono-tabular" />
            <input type="number" step="any" formControlName="longitude" [placeholder]="'Longitude' | t" class="ww-glass-input rounded-xl px-3 py-2.5 text-sm font-mono-tabular" />
            <input type="text" formControlName="timezone" [placeholder]="'Fuseau (ex: Africa/Tunis)' | t" class="ww-glass-input rounded-xl px-3 py-2.5 text-sm" />
            <button
              type="submit"
              [disabled]="createForm.invalid"
              class="rounded-xl bg-gradient-to-r from-emerald-400 to-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110 disabled:opacity-50 sm:col-span-2 lg:col-span-5"
            >
              {{ 'Enregistrer la ville' | t }}
            </button>
          </form>
        }
      </div>

      @if (cities().length > 0) {
        <ww-weather-map
          [markers]="mapMarkers()"
          (citySelected)="inspectCityByMarker($event)"
          (coordsSelected)="onMapCoordsSelected($event)"
        ></ww-weather-map>
      }

      @if (loading()) {
        <ww-loading-skeleton [rows]="3"></ww-loading-skeleton>
      } @else if (cities().length > 0) {
        <div class="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          @for (city of cities(); track city.id) {
            <div class="ww-glass-panel flex flex-col justify-between rounded-3xl p-5 transition-all duration-200 hover:-translate-y-0.5">
              <div>
                <div class="flex items-start justify-between gap-2">
                  <div>
                    <h3 class="font-display text-lg font-bold text-white">{{ city.name }}</h3>
                    <p class="text-xs font-medium text-sky-200/80">{{ city.country }} · {{ city.timezone }}</p>
                  </div>
                  <span class="font-mono-tabular text-xs font-semibold text-cyan-300">
                    {{ city.latitude.toFixed(2) }}, {{ city.longitude.toFixed(2) }}
                  </span>
                </div>

                @if (weatherPreview()[city.id]; as obs) {
                  @let previewTheme = themeFor(obs.description, obs.temperature, city.timezone, obs.observedAt);
                  <div class="mt-4 flex items-center justify-between rounded-2xl border border-white/15 bg-gradient-to-br p-4 text-white shadow-sm" [class]="previewTheme.heroGradient">
                    <div>
                      <p class="text-xs font-semibold text-white/90">{{ obs.description | t }}</p>
                      <p class="mt-1 font-display text-2xl font-extrabold tabular-nums">{{ obs.temperature | unitTemp }}</p>
                      <p class="mt-1 text-[11px] text-white/85">
                        {{ 'Hum.' | t }} {{ obs.humidity }}% · {{ 'Vent' | t }} {{ obs.windSpeed | unitWind }}
                      </p>
                    </div>
                    <ww-weather-scene [kind]="previewTheme.kind" [size]="48"></ww-weather-scene>
                  </div>
                }
              </div>

              <div class="mt-5 flex items-center gap-2">
                <button
                  type="button"
                  (click)="inspectWeather(city)"
                  class="flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3 py-2 text-xs font-semibold text-white transition-colors hover:bg-white/20"
                >
                  <lucide-icon [img]="WeatherIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
                  {{ 'Voir météo' | t }}
                </button>
                <button
                  type="button"
                  (click)="addToFavorites(city)"
                  class="flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-3 py-2 text-xs font-bold text-slate-950 shadow-sm transition-all hover:brightness-105"
                >
                  <lucide-icon [img]="StarIcon" class="h-3.5 w-3.5"></lucide-icon>
                  {{ 'Favori' | t }}
                </button>
                <button
                  type="button"
                  (click)="deleteCity(city)"
                  class="inline-flex items-center justify-center rounded-xl border border-rose-300/30 bg-rose-500/15 px-2.5 py-2 text-rose-100 transition-colors hover:bg-rose-500/40"
                  [title]="'Supprimer la ville' | t"
                  [attr.aria-label]="'Supprimer la ville' | t"
                >
                  <lucide-icon [img]="TrashIcon" class="h-3.5 w-3.5"></lucide-icon>
                </button>
              </div>
            </div>
          }
        </div>
      } @else if (searched()) {
        <ww-empty-state
          title="Aucune ville trouvée"
          description="Essayez un autre nom de ville ou vérifiez les coordonnées saisies."
        ></ww-empty-state>
      }
    </div>
  `,
})
export class CitiesComponent implements OnInit {
  private readonly i18n = inject(TranslationService);
  private readonly fb = inject(FormBuilder);
  private readonly cityService = inject(CityFavoritesService);
  private readonly weatherService = inject(WeatherDataService);
  private readonly toast = inject(NotificationToastService);
  private readonly weatherThemeService = inject(WeatherThemeService);

  readonly loading = signal(false);
  readonly searched = signal(false);
  readonly cities = signal<City[]>([]);
  readonly weatherPreview = signal<Record<number, WeatherObservation>>({});

  readonly SearchIcon = Search;
  readonly PinIcon = MapPin;
  readonly WeatherIcon = CloudSun;
  readonly StarIcon = Star;
  readonly TrashIcon = Trash2;

  readonly showCreate = signal(false);

  ngOnInit(): void {
    this.loading.set(true);
    this.cityService.listCities().subscribe({
      next: (res) => {
        this.cities.set(res);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  readonly nameForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
  });

  readonly coordsForm = this.fb.nonNullable.group({
    lat: [36.8065, Validators.required],
    lon: [10.1815, Validators.required],
  });

  readonly createForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    country: ['', [Validators.required, Validators.maxLength(120)]],
    latitude: [0, [Validators.required, Validators.min(-90), Validators.max(90)]],
    longitude: [0, [Validators.required, Validators.min(-180), Validators.max(180)]],
    timezone: [''],
  });

  readonly mapMarkers = computed<WeatherMapMarker[]>(() => {
    const previews = this.weatherPreview();
    return this.cities().map((c) =>
      cityToMapMarker(c, { observation: previews[c.id] })
    );
  });

  searchByName(): void {
    if (this.nameForm.invalid) return;
    this.loading.set(true);
    this.searched.set(true);
    this.cityService.searchByName(this.nameForm.getRawValue().name).subscribe({
      next: (res) => {
        this.cities.set(res);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  searchByCoords(): void {
    if (this.coordsForm.invalid) return;
    const { lat, lon } = this.coordsForm.getRawValue();
    this.loading.set(true);
    this.searched.set(true);
    this.cityService.searchByCoords(lat, lon).subscribe({
      next: (res) => {
        this.cities.set(res);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  onMapCoordsSelected(coords: { lat: number; lon: number }): void {
    this.coordsForm.patchValue({ lat: coords.lat, lon: coords.lon });
    this.searchByCoords();
  }

  inspectCityByMarker(marker: WeatherMapMarker): void {
    const found = this.cities().find((c) => c.id === marker.id);
    if (found) {
      this.inspectWeather(found);
    }
  }

  inspectWeather(city: City): void {
    this.weatherService.getCurrentByCity(city.name).subscribe({
      next: (obs) => {
        this.weatherPreview.update((map) => ({ ...map, [city.id]: obs }));
        this.weatherThemeService.applyObservation(obs);
      },
    });
  }

  addToFavorites(city: City): void {
    this.cityService.addFavorite({ cityId: city.id, alias: city.name }).subscribe({
      next: () => {
        this.toast.success('Ville ajoutée aux favoris', this.i18n.t('{{city}} figure maintenant dans vos favoris.', { city: city.name }));
      },
      error: (err) => {
        if (err.status === 409) {
          this.toast.warning('Déjà dans les favoris', this.i18n.t('{{city}} est déjà enregistrée dans votre liste.', { city: city.name }));
        }
      },
    });
  }

  createCity(): void {
    if (this.createForm.invalid) return;
    const v = this.createForm.getRawValue();
    this.cityService
      .createCity({
        name: v.name.trim(),
        country: v.country.trim(),
        latitude: v.latitude,
        longitude: v.longitude,
        timezone: v.timezone.trim() || undefined,
      })
      .subscribe({
        next: (created) => {
          this.cities.update((list) => [created, ...list]);
          this.searched.set(true);
          this.toast.success('Ville ajoutée', this.i18n.t('{{city}} a été ajoutée.', { city: created.name }));
          this.createForm.reset({ name: '', country: '', latitude: 0, longitude: 0, timezone: '' });
          this.showCreate.set(false);
        },
      });
  }

  deleteCity(city: City): void {
    if (!window.confirm(this.i18n.t('Supprimer {{city}} de la liste des villes ?', { city: city.name }))) return;
    this.cityService.deleteCity(city.id).subscribe({
      next: () => {
        this.cities.update((list) => list.filter((c) => c.id !== city.id));
        this.toast.success('Ville supprimée', this.i18n.t('{{city}} a été supprimée.', { city: city.name }));
      },
    });
  }

  themeFor(description?: string, temp?: number, timezone?: string, observedAt?: string) {
    return resolveWeatherTheme(description, temp, { timezone, observedAt });
  }
}
