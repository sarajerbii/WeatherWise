import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AlertTriangle, CloudSun, Pencil, Star, Trash2 } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { FavoriteCity } from '../../models/city.model';
import { WeatherObservation } from '../../models/weather.model';
import { CityFavoritesService } from '../../services/city-favorites.service';
import { WeatherDataService } from '../../services/weather-data.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingSkeletonComponent } from '../../shared/components/loading-skeleton.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';
import { UnitTempPipe } from '../../shared/pipes/unit-temp.pipe';
import { UnitWindPipe } from '../../shared/pipes/unit-wind.pipe';
import { resolveWeatherTheme } from '../../shared/utils/weather-theme';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';
import { TranslationService } from '../../core/services/translation.service';

@Component({
  selector: 'ww-favorites',
  standalone: true,
  imports: [
    TranslatePipe,
    DatePipe,
    RouterLink,
    LucideAngularModule,
    UnitTempPipe,
    UnitWindPipe,
    LoadingSkeletonComponent,
    ErrorStateComponent,
    EmptyStateComponent,
    WeatherSceneComponent,
  ],
  template: `
    <div class="space-y-6">
      <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wider text-amber-300">{{ 'Suivi personnalisé' | t }}</p>
          <h1 class="mt-1 font-display text-2xl font-extrabold text-white sm:text-3xl">{{ 'Villes favorites' | t }}</h1>
          <p class="mt-1 text-sm text-sky-100/80">
            {{ 'Retrouvez vos villes en un coup d’œil' | t }}
          </p>
        </div>
        <a
          routerLink="/cities"
          class="inline-flex items-center justify-center rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2.5 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110"
        >
          + {{ 'Ajouter une ville' | t }}
        </a>
      </div>

      @if (loading()) {
        <ww-loading-skeleton [rows]="3"></ww-loading-skeleton>
      } @else if (errorMessage()) {
        <ww-error-state [message]="errorMessage()!" (retry)="loadFavorites()"></ww-error-state>
      } @else if (favorites().length === 0) {
        <ww-empty-state
          title="Aucune ville favorite enregistrée"
          description="Recherchez une ville et ajoutez-la à vos favoris pour suivre sa météo en un clic."
        ></ww-empty-state>
      } @else {
        <div class="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          @for (fav of favorites(); track fav.id) {
            @let obs = weatherByCity()[fav.city.name];
            @let theme = themeFor(obs?.description, obs?.temperature, fav.city.timezone, obs?.observedAt);
            <div class="ww-glass-panel flex flex-col justify-between overflow-hidden rounded-3xl transition-all duration-200 hover:-translate-y-0.5">
              <div class="bg-gradient-to-br p-5 text-white" [class]="theme.heroGradient">
                <div class="flex items-start justify-between gap-2">
                  <div>
                    <div class="flex items-center gap-2">
                      <lucide-icon [img]="StarIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
                      <h2 class="font-display text-xl font-extrabold text-white">
                        {{ fav.alias || fav.city.name }}
                      </h2>
                    </div>
                    <p class="mt-0.5 text-xs text-white/85">
                      {{ fav.city.name }}, {{ fav.city.country }} · {{ 'Ajouté le' | t }} {{ fav.addedAt | date: 'dd/MM/yyyy' }}
                    </p>
                  </div>
                  <div class="flex items-center gap-1.5">
                    <button
                      type="button"
                      (click)="renameFavorite(fav)"
                      class="rounded-lg bg-white/15 p-1.5 text-white transition-colors hover:bg-white/30"
                      [title]="'Renommer le favori' | t"
                      [attr.aria-label]="'Renommer le favori' | t"
                    >
                      <lucide-icon [img]="EditIcon" class="h-4 w-4"></lucide-icon>
                    </button>
                    <button
                      type="button"
                      (click)="removeFavorite(fav)"
                      class="rounded-lg bg-white/15 p-1.5 text-white transition-colors hover:bg-rose-500/80"
                      [title]="'Retirer des favoris' | t"
                      [attr.aria-label]="'Retirer des favoris' | t"
                    >
                      <lucide-icon [img]="TrashIcon" class="h-4 w-4"></lucide-icon>
                    </button>
                  </div>
                </div>

                @if (fav.activeAlert; as alert) {
                  <div
                    class="mt-3 flex items-center gap-2 rounded-xl border px-3 py-2 text-xs"
                    [class]="
                      alert.severity === 'CRITICAL'
                        ? 'border-rose-300/40 bg-rose-500/30 text-rose-100'
                        : alert.severity === 'WARNING'
                          ? 'border-amber-300/40 bg-amber-500/30 text-amber-100'
                          : 'border-sky-300/40 bg-sky-500/30 text-sky-100'
                    "
                    [title]="alert.message"
                  >
                    <lucide-icon [img]="AlertIcon" class="h-4 w-4 shrink-0"></lucide-icon>
                    <span class="shrink-0 font-bold uppercase tracking-wide">{{ alert.severity | t }}</span>
                    <span class="truncate">{{ alert.message }}</span>
                  </div>
                }

                @if (obs) {
                  <div class="mt-4 flex items-center justify-between border-t border-white/20 pt-3">
                    <div>
                      <p class="text-xs font-semibold text-white/95">{{ obs.description | t }}</p>
                      <p class="mt-1 font-mono-tabular text-xs text-white/85">
                        {{ 'Humidité' | t }} {{ obs.humidity }}% · {{ 'Vent' | t }} {{ obs.windSpeed | unitWind }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <ww-weather-scene [kind]="theme.kind" [size]="44"></ww-weather-scene>
                      <span class="font-display text-3xl font-extrabold text-white tabular-nums">
                        {{ obs.temperature | unitTemp }}
                      </span>
                    </div>
                  </div>
                }
              </div>

              <div class="flex items-center gap-2 p-4">
                <a
                  routerLink="/forecasts"
                  class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3 py-2 text-xs font-semibold text-white hover:bg-white/20"
                >
                  <lucide-icon [img]="CloudSunIcon" class="h-3.5 w-3.5 text-sky-300"></lucide-icon>
                  {{ 'Prévisions' | t }}
                </a>
                <a
                  routerLink="/insights"
                  class="inline-flex flex-1 items-center justify-center rounded-xl border border-violet-300/30 bg-violet-500/20 px-3 py-2 text-xs font-semibold text-violet-100 hover:bg-violet-500/35"
                >
                  {{ 'Recommandations' | t }}
                </a>
              </div>
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class FavoritesComponent implements OnInit {
  private readonly i18n = inject(TranslationService);
  private readonly cityService = inject(CityFavoritesService);
  private readonly weatherService = inject(WeatherDataService);
  private readonly toast = inject(NotificationToastService);
  private readonly weatherThemeService = inject(WeatherThemeService);

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly favorites = signal<FavoriteCity[]>([]);
  readonly weatherByCity = signal<Record<string, WeatherObservation>>({});

  readonly StarIcon = Star;
  readonly TrashIcon = Trash2;
  readonly EditIcon = Pencil;
  readonly CloudSunIcon = CloudSun;
  readonly AlertIcon = AlertTriangle;

  ngOnInit(): void {
    this.loadFavorites();
  }

  loadFavorites(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.cityService.getFavorites().subscribe({
      next: (list) => {
        this.favorites.set(list);
        this.loading.set(false);
        list.forEach((fav, idx) => {
          this.weatherService.getCurrentByCity(fav.city.name).subscribe({
            next: (obs) => {
              this.weatherByCity.update((m) => ({ ...m, [fav.city.name]: obs }));
              if (idx === 0) {
                this.weatherThemeService.applyObservation(obs);
              }
            },
          });
        });
      },
      error: (err) => {
        this.errorMessage.set(err.error?.message || 'Impossible de charger vos villes favorites.');
        this.loading.set(false);
      },
    });
  }

  removeFavorite(fav: FavoriteCity): void {
    this.cityService.removeFavorite(fav.id).subscribe({
      next: () => {
        this.favorites.update((list) => list.filter((f) => f.id !== fav.id));
        this.toast.success('Favori supprimé', this.i18n.t('{{city}} a été retirée de vos favoris.', { city: fav.city.name }));
      },
    });
  }

  renameFavorite(fav: FavoriteCity): void {
    const input = window.prompt(this.i18n.t('Nouvel alias pour ce favori :'), fav.alias || fav.city.name);
    if (input === null) return;
    this.cityService.updateFavoriteAlias(fav.id, input.trim()).subscribe({
      next: (updated) => {
        this.favorites.update((list) => list.map((f) => (f.id === fav.id ? { ...f, alias: updated.alias } : f)));
        this.toast.success('Alias modifié', this.i18n.t('Le favori s’appelle maintenant « {{alias}} ».', { alias: updated.alias || fav.city.name }));
      },
    });
  }

  themeFor(description?: string, temp?: number, timezone?: string, observedAt?: string) {
    return resolveWeatherTheme(description, temp, { timezone, observedAt });
  }
}
