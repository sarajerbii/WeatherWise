import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  Activity,
  ArrowLeft,
  BellRing,
  BookOpenCheck,
  CloudSun,
  Database,
  LayoutDashboard,
  LogOut,
  Menu,
  ShieldCheck,
  X,
} from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth/auth.service';
import { GatewayStatusService } from '../../core/services/gateway-status.service';
import { WeatherThemeService } from '../../core/services/weather-theme.service';
import { UserPreferencesService } from '../../services/user-preferences.service';
import { Role } from '../../models/enums';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { ToastContainerComponent } from '../../shared/components/toast-container.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';

interface AdminNavItem {
  label: string;
  route: string;
  exact: boolean;
  icon: typeof LayoutDashboard;
  iconTint: string;
}

@Component({
  selector: 'ww-admin-layout',
  standalone: true,
  imports: [
    TranslatePipe,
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

      @if (mobileMenuOpen()) {
        <div
          class="fixed inset-0 z-30 bg-slate-950/70 backdrop-blur-sm lg:hidden"
          (click)="mobileMenuOpen.set(false)"
        ></div>
      }

      <div class="mx-auto flex min-h-screen max-w-[1600px] gap-4 p-2.5 sm:p-4 lg:p-5">
        <!-- Dedicated Frosted-Indigo Admin Sidebar -->
        <aside
          class="ww-glass-shell fixed inset-y-3 left-3 z-40 flex w-72 flex-col rounded-3xl border-violet-300/20 bg-indigo-950/55 transition-transform duration-200 lg:static lg:inset-auto lg:w-68 lg:shrink-0 lg:translate-x-0"
          [class.-translate-x-[110%]]="!mobileMenuOpen()"
          [class.translate-x-0]="mobileMenuOpen()"
        >
          <div class="flex h-16 items-center justify-between border-b border-white/10 px-5">
            <a routerLink="/admin" class="flex items-center gap-3 font-display text-lg font-bold tracking-tight text-white whitespace-nowrap">
              <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-violet-500 via-purple-600 to-amber-500 text-white shadow-md shadow-violet-950/50">
                <lucide-icon [img]="ShieldIcon" class="h-5 w-5"></lucide-icon>
              </span>
              <div>
                <span>WeatherWise</span>
                <span class="block text-[10px] font-semibold uppercase tracking-wider text-amber-300">{{ 'Administration' | t }}</span>
              </div>
            </a>
            <button
              type="button"
              (click)="mobileMenuOpen.set(false)"
              class="rounded-lg p-1.5 text-violet-200 hover:bg-white/10 lg:hidden"
              [attr.aria-label]="'Fermer le menu d’administration' | t"
            >
              <lucide-icon [img]="CloseIcon" class="h-5 w-5"></lucide-icon>
            </button>
          </div>

          <nav class="ww-scroll-thin flex-1 space-y-1.5 overflow-y-auto px-3.5 py-5" [attr.aria-label]="'Navigation administration' | t">
            @for (item of adminNavItems; track item.route) {
              <a
                [routerLink]="item.route"
                routerLinkActive="bg-gradient-to-r from-violet-500/35 to-indigo-500/25 text-white font-semibold ring-1 ring-violet-300/45 shadow-md"
                [routerLinkActiveOptions]="{ exact: item.exact }"
                (click)="mobileMenuOpen.set(false)"
                class="group flex items-center gap-3 rounded-2xl px-3.5 py-2.5 text-sm font-medium text-violet-100/85 transition-all duration-200 hover:translate-x-0.5 hover:bg-white/10 hover:text-white whitespace-nowrap"
              >
                <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-white/10 ring-1 ring-white/10 transition-transform duration-200 group-hover:scale-105">
                  <lucide-icon [img]="item.icon" class="h-4 w-4" [class]="item.iconTint"></lucide-icon>
                </span>
                <span class="truncate">{{ item.label | t }}</span>
              </a>
            }
          </nav>

          <div class="border-t border-white/10 p-4 space-y-3">
            @if (isDemoMode) {
              <div class="rounded-2xl border border-amber-300/30 bg-amber-500/15 px-3 py-2 text-xs text-amber-100">
                {{ 'Mode démonstration' | t }}
              </div>
            }

            @if (hasUserRole()) {
              <a
                routerLink="/dashboard"
                (click)="mobileMenuOpen.set(false)"
                class="flex items-center justify-center gap-2 rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-xs font-semibold text-cyan-200 transition-colors hover:bg-white/20"
              >
                <lucide-icon [img]="BackIcon" class="h-3.5 w-3.5"></lucide-icon>
                {{ 'Ouvrir l’espace utilisateur' | t }}
              </a>
            }

            <div class="flex items-center justify-between gap-2 rounded-2xl border border-white/15 bg-white/10 px-3 py-2.5">
              <div class="flex min-w-0 items-center gap-2.5">
                <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-amber-400 to-rose-500 font-display text-xs font-bold text-slate-950">
                  {{ userInitials() }}
                </span>
                <div class="min-w-0">
                  <p class="truncate text-sm font-semibold text-white">
                    {{ authService.user()?.firstName || authService.user()?.username }}
                  </p>
                  <p class="truncate text-xs text-amber-200">
                    {{ 'Administrateur' | t }}
                  </p>
                </div>
              </div>
              <button
                type="button"
                (click)="authService.logout()"
                class="rounded-xl p-2 text-violet-200 transition-colors hover:bg-rose-500/25 hover:text-rose-200"
                [title]="'Se déconnecter' | t"
                [attr.aria-label]="'Se déconnecter' | t"
              >
                <lucide-icon [img]="LogoutIcon" class="h-4 w-4"></lucide-icon>
              </button>
            </div>
          </div>
        </aside>

        <!-- Main Glass Column -->
        <div class="ww-glass-shell flex min-w-0 flex-1 flex-col overflow-x-clip rounded-3xl border-violet-300/20">
          <header class="sticky top-0 z-20 flex h-16 items-center justify-between gap-4 rounded-t-3xl border-b border-white/10 bg-slate-950/40 px-4 backdrop-blur-xl sm:px-6 lg:px-8">
            <div class="flex items-center gap-3">
              <button
                type="button"
                (click)="mobileMenuOpen.set(true)"
                class="rounded-xl border border-white/15 bg-white/10 p-2 text-white hover:bg-white/20 lg:hidden"
                [attr.aria-label]="'Ouvrir le menu d’administration' | t"
              >
                <lucide-icon [img]="MenuIcon" class="h-5 w-5"></lucide-icon>
              </button>
              <div class="flex items-center gap-2 text-xs text-violet-100/85">
                <span class="font-semibold text-amber-300">{{ 'Espace administrateur' | t }}</span>
              </div>
            </div>

            <div class="flex items-center gap-2.5">
              @if (hasUserRole()) {
                <a
                  routerLink="/dashboard"
                  class="hidden sm:inline-flex items-center gap-1.5 rounded-xl border border-sky-300/30 bg-sky-500/20 px-3 py-1.5 text-xs font-semibold text-sky-100 transition-colors hover:bg-sky-500/35 whitespace-nowrap"
                >
                  <lucide-icon [img]="BrandIcon" class="h-3.5 w-3.5"></lucide-icon>
                  {{ 'Espace Utilisateur' | t }}
                </a>
              }
              <button
                type="button"
                (click)="authService.logout()"
                class="inline-flex items-center gap-1.5 rounded-xl border border-rose-300/30 bg-rose-500/20 px-3 py-1.5 text-xs font-semibold text-rose-100 transition-colors hover:bg-rose-500/35 whitespace-nowrap"
              >
                <lucide-icon [img]="LogoutIcon" class="h-3.5 w-3.5"></lucide-icon>
                {{ 'Déconnexion' | t }}
              </button>
            </div>
          </header>

          @if (gatewayStatus.gatewayUnreachable()) {
            <div class="border-b border-rose-400/35 bg-rose-950/65 px-4 py-3 text-sm text-rose-100 sm:px-6 lg:px-8">
              <div class="flex flex-wrap items-center justify-between gap-3">
                <span>{{ gatewayStatus.lastError()?.message ?? '' | t }}</span>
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
export class AdminLayoutComponent implements OnInit {
  readonly authService = inject(AuthService);
  readonly gatewayStatus = inject(GatewayStatusService);
  private readonly prefs = inject(UserPreferencesService);
  private readonly weatherTheme = inject(WeatherThemeService);

  readonly mobileMenuOpen = signal(false);
  readonly isDemoMode = environment.demoMode;

  readonly BrandIcon = CloudSun;
  readonly ShieldIcon = ShieldCheck;
  readonly BackIcon = ArrowLeft;
  readonly LogoutIcon = LogOut;
  readonly MenuIcon = Menu;
  readonly CloseIcon = X;

  readonly adminNavItems: AdminNavItem[] = [
    { label: 'Tableau de bord', route: '/admin', exact: true, icon: LayoutDashboard, iconTint: 'text-amber-300' },
    { label: 'Alertes', route: '/admin/alerts', exact: false, icon: BellRing, iconTint: 'text-rose-300' },
    { label: 'Règles de conseils', route: '/admin/rules', exact: false, icon: BookOpenCheck, iconTint: 'text-violet-300' },
    { label: 'Gestion des mesures', route: '/admin/measurements', exact: false, icon: Database, iconTint: 'text-emerald-300' },
    { label: 'État des services', route: '/admin/supervision', exact: false, icon: Activity, iconTint: 'text-cyan-300' },
  ];

  readonly hasUserRole = computed(() => this.authService.hasRole(Role.USER));

  readonly userInitials = computed(() => {
    const u = this.authService.user();
    const label = (u?.firstName || u?.username || 'AD').trim();
    return label.slice(0, 2).toUpperCase();
  });

  ngOnInit(): void {
    this.weatherTheme.setAdminBackdropTheme();
    this.prefs.loadForSession().subscribe();
  }
}
