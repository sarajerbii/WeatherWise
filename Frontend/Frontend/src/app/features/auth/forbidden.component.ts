import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LogOut, ShieldOff } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';

@Component({
  selector: 'ww-forbidden',
  standalone: true,
  imports: [TranslatePipe, RouterLink, LucideAngularModule, AtmosphericBackgroundComponent],
  template: `
    <div class="relative isolate flex min-h-screen items-center justify-center overflow-hidden px-4 text-white">
      <ww-atmospheric-background></ww-atmospheric-background>
      <div class="ww-glass-shell max-w-md rounded-3xl border-rose-400/35 p-8 text-center ww-page-enter">
        <div class="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-rose-500 to-red-600 text-white shadow-lg">
          <lucide-icon [img]="ShieldOffIcon" class="h-7 w-7"></lucide-icon>
        </div>
        <p class="mt-4 text-xs font-bold uppercase tracking-wider text-rose-300">{{ 'Accès refusé' | t }}</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white">{{ 'Accès non autorisé' | t }}</h1>
        <p class="mt-2 text-sm text-sky-100/85">
          {{ 'Votre compte ne permet pas d’ouvrir cette page.' | t }}
        </p>

        @if (authService.isAuthenticated()) {
          <div class="mt-4 rounded-2xl border border-white/15 bg-white/10 p-3.5 text-start text-xs text-sky-100">
            <p><strong>{{ 'Compte' | t }} :</strong> {{ authService.user()?.username }}</p>
          </div>
        }

        <div class="mt-6 flex flex-wrap justify-center gap-3">
          <a
            [routerLink]="authService.defaultHomeRoute()"
            class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-5 py-2.5 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110"
          >
            {{ authService.isAuthenticated() ? ('Retour à mon espace' | t) : ('Retour à l’accueil' | t) }}
          </a>
          @if (authService.isAuthenticated()) {
            <button
              type="button"
              (click)="authService.logout()"
              class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white hover:bg-white/20"
            >
              <lucide-icon [img]="LogoutIcon" class="h-4 w-4"></lucide-icon>
              {{ 'Se déconnecter' | t }}
            </button>
          }
        </div>
      </div>
    </div>
  `,
})
export class ForbiddenComponent {
  readonly authService = inject(AuthService);
  readonly ShieldOffIcon = ShieldOff;
  readonly LogoutIcon = LogOut;
}
