import { Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import {
  ArrowRight,
  Bell,
  CloudSun,
  Compass,
  Eye,
  Layers,
  Lightbulb,
  LogOut,
  MapPin,
  ShieldCheck,
  TrendingUp,
  UserCheck,
} from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';

@Component({
  selector: 'ww-landing',
  standalone: true,
  imports: [RouterLink, LucideAngularModule, AtmosphericBackgroundComponent, WeatherSceneComponent],
  template: `
    <div class="relative isolate min-h-screen text-white">
      <ww-atmospheric-background></ww-atmospheric-background>

      <!-- Top Bar (Espace Visiteur) -->
      <header class="sticky top-0 z-20 border-b border-white/15 bg-slate-950/35 backdrop-blur-xl">
        <div class="mx-auto flex h-16 max-w-7xl items-center justify-between gap-8 px-4 sm:px-6 lg:px-8">
          <a routerLink="/" class="flex items-center gap-2.5 font-display text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0">
            <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-amber-400 via-orange-500 to-sky-500 text-white shadow-md">
              <lucide-icon [img]="CloudSunIcon" class="h-5 w-5"></lucide-icon>
            </span>
            WeatherWise
          </a>

          <nav class="hidden md:flex items-center gap-6 text-sm font-medium text-sky-100/85">
            <a href="#services" class="hover:text-white transition-colors whitespace-nowrap shrink-0">Fonctionnalités</a>
            <a href="#roles" class="hover:text-white transition-colors whitespace-nowrap shrink-0">Espaces & Rôles</a>
            <a href="#architecture" class="hover:text-white transition-colors whitespace-nowrap shrink-0">Architecture</a>
          </nav>

          <div class="flex items-center gap-2.5 shrink-0">
            @if (authService.isAuthenticated()) {
              <button
                type="button"
                (click)="goToDashboard()"
                class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2 text-xs font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 whitespace-nowrap"
              >
                {{ authService.isAdmin() ? 'Console Admin' : 'Mon Dashboard' }}
                <lucide-icon [img]="ArrowIcon" class="h-3.5 w-3.5"></lucide-icon>
              </button>
              <button
                type="button"
                (click)="authService.logout()"
                class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3 py-2 text-xs font-semibold text-white hover:bg-white/20 whitespace-nowrap"
              >
                <lucide-icon [img]="LogoutIcon" class="h-3.5 w-3.5"></lucide-icon>
                Déconnexion
              </button>
            } @else {
              <a
                routerLink="/auth/register"
                class="hidden sm:inline-flex items-center rounded-xl border border-white/20 bg-white/10 px-3.5 py-2 text-xs font-semibold text-white transition-colors hover:bg-white/20 whitespace-nowrap"
              >
                Inscription
              </a>
              <a
                routerLink="/auth"
                class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-4 py-2 text-xs font-bold text-slate-950 shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-105 whitespace-nowrap"
              >
                Connexion Keycloak
                <lucide-icon [img]="ArrowIcon" class="h-3.5 w-3.5"></lucide-icon>
              </a>
            }
          </div>
        </div>
      </header>

      <!-- Hero -->
      <section class="relative py-14 lg:py-20">
        <div class="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div class="grid items-center gap-10 lg:grid-cols-12">
            <div class="lg:col-span-7">
              <p class="text-xs font-semibold uppercase tracking-wider text-cyan-300">
                Espace Visiteur · Microservices · Spring Cloud Gateway · Keycloak OIDC
              </p>
              <h1 class="mt-3 max-w-2xl font-display text-4xl font-extrabold tracking-tight text-white sm:text-5xl text-balance">
                Plateforme intelligente de suivi météorologique et de planification
              </h1>
              <p class="mt-5 max-w-xl text-base leading-relaxed text-sky-100/90">
                Consultez les observations en temps réel, comparez les prévisions horaires et journalières,
                configurez des alertes e-mail sur seuils personnalisés et évaluez les risques météo de chaque étape de voyage.
              </p>

              <div class="mt-8 flex flex-wrap items-center gap-4">
                @if (authService.isAuthenticated()) {
                  <button
                    type="button"
                    (click)="goToDashboard()"
                    class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-6 py-3 text-sm font-bold text-slate-950 shadow-lg transition-all duration-200 hover:-translate-y-0.5 hover:shadow-xl"
                  >
                    Ouvrir mon espace WeatherWise
                    <lucide-icon [img]="ArrowIcon" class="h-4 w-4"></lucide-icon>
                  </button>
                } @else {
                  <button
                    type="button"
                    (click)="authService.login()"
                    class="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-6 py-3 text-sm font-bold text-slate-950 shadow-lg transition-all duration-200 hover:-translate-y-0.5 hover:shadow-xl"
                  >
                    Se connecter avec Keycloak
                    <lucide-icon [img]="ArrowIcon" class="h-4 w-4"></lucide-icon>
                  </button>
                  <button
                    type="button"
                    (click)="authService.register()"
                    class="inline-flex items-center gap-2 rounded-xl border border-white/25 bg-white/10 px-6 py-3 text-sm font-semibold text-white backdrop-blur-md transition-all duration-200 hover:bg-white/20"
                  >
                    Créer un compte (USER)
                  </button>
                }
              </div>
            </div>

            <!-- Interactive Atmospheric Floating Glass Card -->
            <div class="lg:col-span-5">
              <div class="ww-glass-shell rounded-3xl p-6">
                <div class="flex items-center justify-between gap-4 border-b border-white/15 pb-5">
                  <div>
                    <h2 class="font-display text-lg font-bold text-white">
                      Topologie d’intégration
                    </h2>
                    <p class="mt-1 text-xs text-sky-100/85">
                      Passerelle unique Spring Cloud Gateway avec jeton Bearer JWT.
                    </p>
                  </div>
                  <ww-weather-scene [kind]="weatherTheme.activeTheme().kind" [size]="68"></ww-weather-scene>
                </div>

                <!-- Interactive Atmosphere Preview Switcher -->
                <div class="mt-4">
                  <div class="flex items-center justify-between text-[11px] font-semibold text-sky-200/85">
                    <span>Aperçu d’ambiance dynamique</span>
                    <span [class]="weatherTheme.activeTheme().accentText">{{ weatherTheme.activeTheme().label }}</span>
                  </div>
                  <div class="mt-2 grid grid-cols-5 gap-1.5">
                    @for (preset of atmospherePresets; track preset.id) {
                      <button
                        type="button"
                        (click)="selectAtmosphere(preset.id)"
                        class="rounded-xl border px-2 py-1.5 text-[11px] font-semibold transition-all duration-200"
                        [class]="selectedAtmosphere === preset.id
                          ? 'border-sky-300/60 bg-sky-400/25 text-white shadow-sm'
                          : 'border-white/10 bg-white/5 text-sky-100/75 hover:bg-white/15 hover:text-white'"
                      >
                        {{ preset.label }}
                      </button>
                    }
                  </div>
                </div>

                <div class="mt-5 grid grid-cols-3 gap-2.5 text-center">
                  <div class="ww-glass-panel rounded-2xl p-3">
                    <ww-weather-scene kind="partly-cloudy" [size]="40" class="mx-auto"></ww-weather-scene>
                    <p class="mt-1 text-[11px] font-semibold text-sky-100">Prévisions</p>
                  </div>
                  <div class="ww-glass-panel rounded-2xl p-3">
                    <ww-weather-scene kind="rain" [size]="40" class="mx-auto"></ww-weather-scene>
                    <p class="mt-1 text-[11px] font-semibold text-cyan-200">Alertes</p>
                  </div>
                  <div class="ww-glass-panel rounded-2xl p-3">
                    <ww-weather-scene kind="storm" [size]="40" class="mx-auto"></ww-weather-scene>
                    <p class="mt-1 text-[11px] font-semibold text-amber-200">Risques</p>
                  </div>
                </div>

                <div class="mt-5 divide-y divide-white/15 text-xs">
                  <div class="flex items-center justify-between py-2.5">
                    <span class="font-medium text-sky-100">Spring Cloud Gateway</span>
                    <span class="font-mono-tabular text-cyan-200">localhost:8080</span>
                  </div>
                  <div class="flex items-center justify-between py-2.5">
                    <span class="font-medium text-sky-100">Keycloak (Realm weatherwise)</span>
                    <span class="font-mono-tabular text-cyan-200">localhost:8180</span>
                  </div>
                  <div class="flex items-center justify-between py-2.5">
                    <span class="font-medium text-sky-100">Client OIDC Public (PKCE)</span>
                    <span class="font-mono-tabular text-amber-200 font-semibold">weatherwise-frontend</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Features Grid -->
      <section id="services" class="py-14">
        <div class="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div class="ww-glass-shell rounded-3xl p-6 sm:p-8 lg:p-10">
            <h2 class="font-display text-2xl font-extrabold text-white">
              Capacités de la plateforme
            </h2>
            <p class="mt-2 max-w-2xl text-sm text-sky-100/80">
              Une interface unifiée connectée aux sept microservices métier Spring Boot et Django après authentification Keycloak.
            </p>

            <div class="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-sky-400 to-blue-600 text-white shadow-md">
                  <lucide-icon [img]="CloudSunIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Données & Historique</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Observations actuelles par ville ou coordonnées GPS et historique filtrable sur plage horaire.
                </p>
              </div>

              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-cyan-400 to-teal-600 text-white shadow-md">
                  <lucide-icon [img]="TrendingIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Prévisions & Comparaisons</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Courbes horaires, tendances sur 7 jours et comparaison directe entre deux périodes.
                </p>
              </div>

              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-rose-500 to-orange-500 text-white shadow-md">
                  <lucide-icon [img]="BellIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Alertes & Notifications SMTP</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Règles à seuils sur température, vent ou pluie et suivi complet des envois e-mail.
                </p>
              </div>

              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-amber-400 to-orange-600 text-white shadow-md">
                  <lucide-icon [img]="MapPinIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Villes & Favoris</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Recherche géographique rapide et gestion personnalisée de vos villes suivies.
                </p>
              </div>

              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-500 to-indigo-700 text-white shadow-md">
                  <lucide-icon [img]="CompassIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Planification de voyages</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Itinéraires multi-étapes avec calcul automatique des prévisions et du risque météo par escale.
                </p>
              </div>

              <div class="ww-glass-card-interactive rounded-3xl p-6">
                <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-violet-500 to-purple-700 text-white shadow-md">
                  <lucide-icon [img]="LightbulbIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Indice de confort & Conseils</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Service Django dédié au calcul de la température ressentie et des recommandations pratiques.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Three Actors & Spaces Presentation -->
      <section id="roles" class="py-10">
        <div class="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div class="ww-glass-shell rounded-3xl p-6 sm:p-8 lg:p-10">
            <h2 class="font-display text-2xl font-extrabold text-white">
              Séparation stricte des espaces et rôles Keycloak
            </h2>
            <p class="mt-2 max-w-2xl text-sm text-sky-100/80">
              Chaque acteur dispose d’un périmètre d’accès dédié, protégé par Guards Angular côté client et par validation JWT sur Spring Cloud Gateway.
            </p>

            <div class="mt-8 grid gap-6 lg:grid-cols-3">
              <div class="ww-glass-panel rounded-3xl p-6">
                <span class="flex h-10 w-10 items-center justify-center rounded-xl bg-sky-400/20 text-sky-200 ring-1 ring-sky-300/30">
                  <lucide-icon [img]="EyeIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Visiteur (Public)</h3>
                <p class="mt-1.5 text-sm text-sky-100/80">
                  Accès aux pages publiques uniquement : présentation WeatherWise, fonctionnalités, connexion et inscription Keycloak. Toute route privée redirige vers la connexion.
                </p>
              </div>

              <div class="ww-glass-panel rounded-3xl border-sky-300/30 bg-sky-500/10 p-6">
                <span class="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-500 text-white shadow-md">
                  <lucide-icon [img]="UserCheckIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Utilisateur authentifié (USER)</h3>
                <p class="mt-1.5 text-sm text-sky-100/85">
                  Dashboard météo, observations actuelles, prévisions, favoris, règles d’alerte personnelles, notifications, préférences, voyages et recommandations strictement isolés par compte.
                </p>
              </div>

              <div class="ww-glass-panel rounded-3xl border-violet-300/30 bg-violet-500/15 p-6">
                <span class="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-600 text-white shadow-md">
                  <lucide-icon [img]="ShieldIcon" class="h-5 w-5"></lucide-icon>
                </span>
                <h3 class="mt-4 font-display text-base font-bold text-white">Administrateur (ADMIN)</h3>
                <p class="mt-1.5 text-sm text-sky-100/85">
                  Espace dédié et invisible aux utilisateurs USER : dashboard d’administration, supervision globale des alertes, CRUD des règles de recommandation et rafraîchissement des caches.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Security & Architecture Footer -->
      <section id="architecture" class="py-10">
        <div class="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div class="ww-glass-panel flex flex-col items-start justify-between gap-6 rounded-3xl px-6 py-6 sm:flex-row sm:items-center">
            <div class="flex items-center gap-3">
              <lucide-icon [img]="ShieldIcon" class="h-5 w-5 text-amber-300"></lucide-icon>
              <p class="text-sm text-sky-100">
                Authentification centralisée Keycloak (OAuth2 / OIDC · Authorization Code + PKCE · Rôles USER & ADMIN).
              </p>
            </div>
            <a routerLink="/auth" class="text-sm font-bold text-sky-300 hover:text-white hover:underline whitespace-nowrap">
              Portail d’authentification →
            </a>
          </div>
        </div>
      </section>
    </div>
  `,
})
export class LandingComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  readonly weatherTheme = inject(WeatherThemeService);

  readonly CloudSunIcon = CloudSun;
  readonly ArrowIcon = ArrowRight;
  readonly TrendingIcon = TrendingUp;
  readonly BellIcon = Bell;
  readonly MapPinIcon = MapPin;
  readonly CompassIcon = Compass;
  readonly LightbulbIcon = Lightbulb;
  readonly ShieldIcon = ShieldCheck;
  readonly LayersIcon = Layers;
  readonly EyeIcon = Eye;
  readonly UserCheckIcon = UserCheck;
  readonly LogoutIcon = LogOut;

  readonly atmospherePresets = [
    { id: 'sun', label: 'Soleil', description: 'Ciel dégagé', temp: 25, forceDayOnly: true },
    { id: 'rain', label: 'Pluie', description: 'Pluie passagère', temp: 14, forceDayOnly: true },
    { id: 'storm', label: 'Orage', description: 'Orage violent', temp: 18, forceDayOnly: true },
    { id: 'snow', label: 'Neige', description: 'Chutes de neige', temp: -1, forceDayOnly: true },
    { id: 'night', label: 'Nuit', description: 'Ciel dégagé', temp: 16, forceDayOnly: false },
  ] as const;

  selectedAtmosphere: (typeof this.atmospherePresets)[number]['id'] = 'sun';

  ngOnInit(): void {
    this.selectAtmosphere('sun');
  }

  selectAtmosphere(id: (typeof this.atmospherePresets)[number]['id']): void {
    this.selectedAtmosphere = id;
    const preset = this.atmospherePresets.find((p) => p.id === id) ?? this.atmospherePresets[0];
    if (id === 'night') {
      this.weatherTheme.setAdminBackdropTheme();
      return;
    }
    this.weatherTheme.setPreviewTheme(preset.description, preset.temp, preset.forceDayOnly);
  }

  goToDashboard(): void {
    this.router.navigateByUrl(this.authService.defaultHomeRoute());
  }
}
