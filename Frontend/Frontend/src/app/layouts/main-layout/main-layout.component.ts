import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  Bell,
  CloudSun,
  Compass,
  LayoutDashboard,
  Lightbulb,
  LogOut,
  MapPin,
  Menu,
  Search,
  Settings,
  ShieldCheck,
  Star,
  ThermometerSun,
  WifiOff,
  Wind,
  X,
} from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth/auth.service';
import { GatewayStatusService } from '../../core/services/gateway-status.service';
import { AlertPopupService } from '../../core/services/alert-popup.service';
import { UserPreferencesService } from '../../services/user-preferences.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { ToastContainerComponent } from '../../shared/components/toast-container.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';

interface NavItem {
  label: string;
  route: string;
  icon: typeof LayoutDashboard;
  iconTint: string;
  /** Réservé aux utilisateurs : masqué pour un compte ADMIN. */
  userOnly?: boolean;
}

@Component({
  selector: 'ww-main-layout',
  standalone: true,
  imports: [
    TranslatePipe,
    ReactiveFormsModule,
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    LucideAngularModule,
    AtmosphericBackgroundComponent,
    ToastContainerComponent,
  ],
  template: `
    <div class="relative isolate min-h-screen text-white">
      <ww-atmospheric-background></ww-atmospheric-background>

      <!-- Mobile backdrop -->
      @if (mobileMenuOpen()) {
        <div
          class="fixed inset-0 z-30 bg-slate-950/65 backdrop-blur-sm lg:hidden"
          (click)="mobileMenuOpen.set(false)"
        ></div>
      }

      <!-- Immersive Outer Container -->
      <div class="mx-auto flex min-h-screen max-w-[1600px] gap-4 p-2.5 sm:p-4 lg:p-5">
        <!-- Frosted Glass Sidebar -->
        <aside
          class="ww-glass-shell fixed inset-y-3 left-3 z-40 flex w-68 flex-col rounded-3xl transition-transform duration-200 lg:static lg:inset-auto lg:w-64 lg:shrink-0 lg:translate-x-0"
          [class.-translate-x-[110%]]="!mobileMenuOpen()"
          [class.translate-x-0]="mobileMenuOpen()"
        >
          <div class="flex h-16 items-center justify-between border-b border-white/10 px-5">
            <a
              routerLink="/dashboard"
              class="flex items-center gap-3 font-display text-lg font-bold tracking-tight text-white whitespace-nowrap"
            >
              <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-amber-400 via-orange-500 to-sky-500 text-white shadow-lg shadow-sky-950/40">
                <lucide-icon [img]="BrandIcon" class="h-5 w-5"></lucide-icon>
              </span>
              <span>WeatherWise</span>
            </a>
            <button
              type="button"
              (click)="mobileMenuOpen.set(false)"
              class="rounded-lg p-1.5 text-sky-200 hover:bg-white/10 lg:hidden"
              [attr.aria-label]="'Fermer le menu' | t"
            >
              <lucide-icon [img]="CloseIcon" class="h-5 w-5"></lucide-icon>
            </button>
          </div>

          <!-- Active Atmosphere Pill Summary (Text-first) -->
          <div class="mx-3.5 mt-4 rounded-2xl border border-white/15 bg-white/10 px-3.5 py-2.5">
            <p class="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-sky-200/80">
              <lucide-icon [img]="PinIcon" class="h-3 w-3 text-amber-300"></lucide-icon>
              {{ weatherTheme.activeCity() }}
            </p>
            <p class="mt-0.5 text-xs font-semibold text-white">
              {{ 'Ambiance' | t }} · <span [class]="weatherTheme.activeTheme().accentText">{{ weatherTheme.activeTheme().label | t }}</span>
            </p>
          </div>

          <nav class="ww-scroll-thin flex-1 space-y-1 overflow-y-auto px-3 py-4" [attr.aria-label]="'Navigation principale' | t">
            @for (item of visibleNavItems(); track item.route) {
              <a
                [routerLink]="item.route"
                [title]="item.label | t"
                routerLinkActive="bg-gradient-to-r from-sky-400/30 via-blue-500/25 to-cyan-400/20 text-white font-semibold ring-1 ring-sky-300/45 shadow-md"
                (click)="mobileMenuOpen.set(false)"
                class="group flex items-center gap-3 rounded-2xl px-3 py-2.5 text-sm font-medium text-sky-100/85 transition-all duration-200 hover:translate-x-0.5 hover:bg-white/10 hover:text-white whitespace-nowrap"
              >
                <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-white/10 ring-1 ring-white/10 transition-transform duration-200 group-hover:scale-105">
                  <lucide-icon [img]="item.icon" class="h-4 w-4" [class]="item.iconTint"></lucide-icon>
                </span>
                <span class="truncate">{{ item.label | t }}</span>
              </a>
            }
          </nav>

          <div class="border-t border-white/10 p-3.5 space-y-2.5">
            @if (isDemoMode) {
              <div class="rounded-2xl border border-amber-300/30 bg-amber-500/15 px-3 py-2 text-[11px] text-amber-100">
                {{ 'Mode démonstration' | t }}
              </div>
            }
            <div class="flex items-center justify-between gap-2 rounded-2xl border border-white/15 bg-white/10 px-3 py-2.5">
              <div class="flex min-w-0 items-center gap-2.5">
                <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-cyan-400 to-violet-500 font-display text-xs font-bold text-white shadow-sm">
                  {{ userInitials() }}
                </span>
                <div class="min-w-0">
                  <p class="truncate text-sm font-semibold text-white">
                    {{ authService.user()?.firstName || authService.user()?.username }}
                  </p>
                  <p class="truncate text-[11px] text-sky-200/85">
                    {{ authService.isAdmin() ? ('Administrateur' | t) : ('Utilisateur' | t) }}
                  </p>
                </div>
              </div>
              <button
                type="button"
                (click)="authService.logout()"
                class="rounded-xl p-2 text-sky-200 transition-colors hover:bg-rose-500/25 hover:text-rose-200"
                [title]="'Se déconnecter' | t"
                [attr.aria-label]="'Se déconnecter' | t"
              >
                <lucide-icon [img]="LogoutIcon" class="h-4 w-4"></lucide-icon>
              </button>
            </div>
          </div>
        </aside>

        <!-- Main Glass Workspace -->
        <div class="ww-glass-shell flex min-w-0 flex-1 flex-col overflow-x-clip rounded-3xl">
          <!-- Floating Top Glass Bar -->
          <header class="sticky top-0 z-20 flex flex-wrap items-center justify-between gap-3 rounded-t-3xl border-b border-white/10 bg-slate-950/35 px-4 py-3 backdrop-blur-xl sm:px-6 lg:px-8">
            <div class="flex items-center gap-3 min-w-0">
              <button
                type="button"
                (click)="mobileMenuOpen.set(true)"
                class="rounded-xl border border-white/15 bg-white/10 p-2 text-white hover:bg-white/20 lg:hidden"
                [attr.aria-label]="'Ouvrir le menu' | t"
              >
                <lucide-icon [img]="MenuIcon" class="h-5 w-5"></lucide-icon>
              </button>

              <!-- Quick Header City Search -->
              <form (ngSubmit)="onQuickCitySearch()" class="relative flex items-center gap-2">
                <div class="relative">
                  <span class="pointer-events-none absolute start-3 top-1/2 -translate-y-1/2 text-sky-300">
                    <lucide-icon [img]="SearchIcon" [size]="16"></lucide-icon>
                  </span>
                  <input
                    type="text"
                    [formControl]="quickSearchControl"
                    [placeholder]="'Rechercher une ville...' | t"
                    class="ww-glass-input w-44 rounded-xl py-2 ps-9 pe-3 text-xs sm:w-64 sm:text-sm"
                  />
                </div>
                <button
                  type="submit"
                  class="hidden sm:inline-flex rounded-xl border border-sky-300/35 bg-sky-500/25 px-3 py-2 text-xs font-semibold text-white transition-colors hover:bg-sky-500/40"
                >
                  {{ 'Explorer' | t }}
                </button>
              </form>

            </div>

            <div class="flex items-center gap-2">
              <a
                routerLink="/alerts"
                class="inline-flex items-center gap-1.5 rounded-xl border border-rose-300/30 bg-rose-500/20 px-3 py-2 text-xs font-semibold text-rose-100 transition-all duration-200 hover:-translate-y-0.5 hover:bg-rose-500/35 whitespace-nowrap"
              >
                <lucide-icon [img]="BellIcon" class="h-4 w-4 text-rose-300"></lucide-icon>
                <span class="hidden sm:inline">{{ 'Alertes' | t }}</span>
              </a>

              <a
                routerLink="/preferences"
                class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-3 py-2 text-xs font-semibold text-white transition-all duration-200 hover:-translate-y-0.5 hover:bg-white/20 whitespace-nowrap"
              >
                <lucide-icon [img]="SettingsIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
                <span class="hidden sm:inline">{{ 'Préférences' | t }}</span>
              </a>

              @if (authService.isAdmin()) {
                <a
                  routerLink="/admin"
                  class="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-violet-500 to-indigo-600 px-3.5 py-2 text-xs font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110 whitespace-nowrap"
                >
                  <lucide-icon [img]="AdminIcon" class="h-3.5 w-3.5"></lucide-icon>
                  <span>{{ 'Admin' | t }}</span>
                </a>
              }
            </div>
          </header>

          <!-- Gateway Connectivity Warning Banner -->
          @if (gatewayStatus.gatewayUnreachable()) {
            <div class="border-b border-rose-400/35 bg-rose-950/65 px-4 py-3 text-sm text-rose-100 sm:px-6 lg:px-8">
              <div class="flex flex-wrap items-center justify-between gap-3">
                <div class="flex items-center gap-2.5">
                  <lucide-icon [img]="WifiOffIcon" class="h-4 w-4 shrink-0 text-rose-300"></lucide-icon>
                  <span>{{ gatewayStatus.lastError()?.message ?? '' | t }}</span>
                </div>
                <button
                  type="button"
                  (click)="gatewayStatus.clearError()"
                  class="text-xs font-semibold text-rose-200 underline hover:text-white"
                >
                  {{ 'Masquer' | t }}
                </button>
              </div>
            </div>
          }

          <!-- Viewport Content -->
          <main class="flex-1 p-4 sm:p-6 lg:p-8">
            <div class="mx-auto max-w-7xl ww-page-enter">
              <router-outlet></router-outlet>
            </div>
          </main>
        </div>
      </div>

      <ww-toast-container></ww-toast-container>
    </div>
  `,
})
export class MainLayoutComponent implements OnInit, OnDestroy {
  readonly authService = inject(AuthService);
  readonly gatewayStatus = inject(GatewayStatusService);
  readonly weatherTheme = inject(WeatherThemeService);
  private readonly router = inject(Router);
  private readonly prefs = inject(UserPreferencesService);
  private readonly popups = inject(AlertPopupService);

  private destroyed = false;
  readonly mobileMenuOpen = signal(false);
  readonly isDemoMode = environment.demoMode;
  readonly quickSearchControl = new FormControl('', { nonNullable: true });

  readonly BrandIcon = CloudSun;
  readonly MenuIcon = Menu;
  readonly CloseIcon = X;
  readonly LogoutIcon = LogOut;
  readonly BellIcon = Bell;
  readonly SettingsIcon = Settings;
  readonly AdminIcon = ShieldCheck;
  readonly WifiOffIcon = WifiOff;
  readonly SearchIcon = Search;
  readonly PinIcon = MapPin;

  private readonly navItems: NavItem[] = [
    { label: 'Tableau de bord', route: '/dashboard', icon: LayoutDashboard, iconTint: 'text-sky-300' },
    { label: 'Météo actuelle', route: '/weather', icon: ThermometerSun, iconTint: 'text-amber-300' },
    { label: 'Prévisions', route: '/forecasts', icon: CloudSun, iconTint: 'text-cyan-300' },
    { label: 'Qualité de l’air', route: '/air-quality', icon: Wind, iconTint: 'text-emerald-300' },
    { label: 'Recherche de villes', route: '/cities', icon: Search, iconTint: 'text-blue-200' },
    { label: 'Villes favorites', route: '/favorites', icon: Star, iconTint: 'text-yellow-300' },
    { label: 'Alertes météo', route: '/alerts', icon: Bell, iconTint: 'text-rose-300' },
    { label: 'Planification voyages', route: '/trips', icon: Compass, iconTint: 'text-teal-300', userOnly: true },
    { label: 'Recommandations', route: '/insights', icon: Lightbulb, iconTint: 'text-violet-300' },
    { label: 'Préférences', route: '/preferences', icon: Settings, iconTint: 'text-sky-200' },
  ];

  readonly visibleNavItems = computed(() => this.navItems.filter((item) => !item.userOnly || !this.authService.isAdmin()));

  readonly userInitials = computed(() => {
    const u = this.authService.user();
    const label = (u?.firstName || u?.username || 'WW').trim();
    return label.slice(0, 2).toUpperCase();
  });

  ngOnInit(): void {
    // Langue, unités et choix des notifications d'abord, puis surveillance des alertes
    this.prefs.loadForSession().subscribe(() => {
      if (!this.destroyed) this.popups.start();
    });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.popups.stop();
  }

  onQuickCitySearch(): void {
    const city = this.quickSearchControl.value.trim();
    if (!city) return;
    this.weatherTheme.setActiveCity(city);
    this.quickSearchControl.setValue('');
    this.router.navigate(['/dashboard'], { queryParams: { city } });
  }
}
