import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CloudSun, KeyRound, ShieldAlert, UserPlus } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth/auth.service';
import { Role } from '../../models/enums';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { WeatherSceneComponent } from '../../shared/components/weather-scene.component';

@Component({
  selector: 'ww-auth',
  standalone: true,
  imports: [RouterLink, LucideAngularModule, AtmosphericBackgroundComponent, WeatherSceneComponent],
  template: `
    <div class="relative isolate flex min-h-screen flex-col justify-center overflow-hidden px-4 py-12 text-white">
      <ww-atmospheric-background></ww-atmospheric-background>

      <div class="ww-glass-shell relative mx-auto w-full max-w-md rounded-3xl p-8 ww-page-enter">
        <div class="flex items-center justify-between gap-3">
          <div class="flex items-center gap-3">
            <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-amber-400 via-orange-500 to-sky-500 text-white shadow-md">
              <lucide-icon [img]="BrandIcon" class="h-5 w-5"></lucide-icon>
            </span>
            <div>
              <h1 class="font-display text-xl font-extrabold text-white">WeatherWise</h1>
              <p class="text-xs font-medium text-sky-200">
                {{ registerMode() ? 'Inscription via Keycloak' : 'Authentification centralisée Keycloak' }}
              </p>
            </div>
          </div>
          <ww-weather-scene kind="sun" [size]="52"></ww-weather-scene>
        </div>

        <p class="mt-6 text-sm leading-relaxed text-sky-100/85">
          L’accès aux espaces privés (<strong class="text-white">USER</strong> et <strong class="text-white">ADMIN</strong>)
          utilise le protocole <strong class="font-semibold text-white">OpenID Connect (Authorization Code + PKCE)</strong>
          sur le realm <code class="rounded-lg bg-white/15 px-1.5 py-0.5 font-mono text-xs text-cyan-200">weatherwise</code>.
          Tout nouveau compte inscrit reçoit uniquement le rôle standard <code class="rounded-lg bg-white/15 px-1.5 py-0.5 font-mono text-xs text-cyan-200">USER</code>.
        </p>

        @if (returnUrl()) {
          <div class="mt-4 rounded-2xl border border-sky-300/35 bg-sky-500/20 px-3.5 py-2.5 text-xs text-sky-100">
            Authentification requise pour accéder à <code class="font-mono font-semibold text-white">{{ returnUrl() }}</code>.
          </div>
        }

        @if (authService.authError()) {
          <div class="mt-5 flex items-start gap-2.5 rounded-2xl border border-rose-400/40 bg-rose-950/60 p-3.5 text-xs text-rose-100">
            <lucide-icon [img]="AlertIcon" class="mt-0.5 h-4 w-4 shrink-0 text-rose-300"></lucide-icon>
            <span>{{ authService.authError() }}</span>
          </div>
        }

        <div class="mt-6 space-y-3">
          @if (registerMode()) {
            <button
              type="button"
              (click)="authService.register()"
              class="flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-3 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110"
            >
              <lucide-icon [img]="UserPlusIcon" class="h-4 w-4"></lucide-icon>
              Créer un compte sur Keycloak
            </button>
            <button
              type="button"
              (click)="login()"
              class="flex w-full items-center justify-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 py-3 text-sm font-semibold text-white transition-all duration-200 hover:bg-white/20"
            >
              <lucide-icon [img]="KeyIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
              Déjà inscrit ? Se connecter
            </button>
          } @else {
            <button
              type="button"
              (click)="login()"
              class="flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-3 text-sm font-semibold text-white shadow-md transition-all duration-200 hover:-translate-y-0.5 hover:brightness-110"
            >
              <lucide-icon [img]="KeyIcon" class="h-4 w-4"></lucide-icon>
              Se connecter via Keycloak
            </button>

            <button
              type="button"
              (click)="authService.register()"
              class="flex w-full items-center justify-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 py-3 text-sm font-semibold text-white transition-all duration-200 hover:bg-white/20"
            >
              <lucide-icon [img]="UserPlusIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
              S’inscrire sur Keycloak
            </button>
          }
        </div>

        @if (isDemoMode) {
          <div class="mt-6 border-t border-white/15 pt-5">
            <p class="text-xs font-semibold text-amber-200">
              Mode Démonstration Isolé (ng serve -c demo)
            </p>
            <div class="mt-2.5 grid grid-cols-2 gap-2">
              <button
                type="button"
                (click)="loginDemo(Role.USER)"
                class="rounded-xl border border-amber-300/35 bg-amber-500/20 px-3 py-2 text-xs font-semibold text-amber-100 hover:bg-amber-500/35"
              >
                Session USER
              </button>
              <button
                type="button"
                (click)="loginDemo(Role.ADMIN)"
                class="rounded-xl border border-violet-300/35 bg-violet-500/20 px-3 py-2 text-xs font-semibold text-violet-100 hover:bg-violet-500/35"
              >
                Session ADMIN
              </button>
            </div>
          </div>
        }

        <div class="mt-6 border-t border-white/15 pt-4 text-center">
          <a routerLink="/" class="text-xs font-semibold text-sky-200 hover:text-white hover:underline">
            ← Retour à l’accueil Visiteur
          </a>
        </div>
      </div>
    </div>
  `,
})
export class AuthComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly isDemoMode = environment.demoMode;
  readonly Role = Role;
  readonly registerMode = signal(false);
  readonly returnUrl = signal<string | undefined>(undefined);

  readonly BrandIcon = CloudSun;
  readonly KeyIcon = KeyRound;
  readonly UserPlusIcon = UserPlus;
  readonly AlertIcon = ShieldAlert;

  ngOnInit(): void {
    const mode = this.route.snapshot.data['mode'] as string | undefined;
    this.registerMode.set(mode === 'register');

    const requestedReturnUrl = this.route.snapshot.queryParamMap.get('returnUrl') || undefined;
    this.returnUrl.set(requestedReturnUrl);

    if (this.authService.isAuthenticated()) {
      this.router.navigateByUrl(requestedReturnUrl || this.authService.defaultHomeRoute());
    }
  }

  login(): void {
    this.authService.login(this.returnUrl());
  }

  loginDemo(role: Role): void {
    this.authService.enableDemoSession(role);
    const target = this.returnUrl() || (role === Role.ADMIN ? '/admin' : '/dashboard');
    this.router.navigateByUrl(target);
  }
}
