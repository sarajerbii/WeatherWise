import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LogOut, ShieldOff } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { AuthService } from '../../core/auth/auth.service';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';

@Component({
  selector: 'ww-forbidden',
  standalone: true,
  imports: [RouterLink, LucideAngularModule, AtmosphericBackgroundComponent],
  template: `
    <div class="relative isolate flex min-h-screen items-center justify-center overflow-hidden px-4 text-white">
      <ww-atmospheric-background></ww-atmospheric-background>
      <div class="ww-glass-shell max-w-md rounded-3xl border-rose-400/35 p-8 text-center ww-page-enter">
        <div class="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-rose-500 to-red-600 text-white shadow-lg">
          <lucide-icon [img]="ShieldOffIcon" class="h-7 w-7"></lucide-icon>
        </div>
        <p class="mt-4 text-xs font-bold uppercase tracking-wider text-rose-300">Erreur HTTP 403</p>
        <h1 class="mt-1 font-display text-2xl font-extrabold text-white">Accès non autorisé</h1>
        <p class="mt-2 text-sm text-sky-100/85">
          Votre jeton JWT Keycloak ne dispose pas des autorisations requises (<code class="font-mono text-xs text-rose-200">ADMIN</code>, <code class="font-mono text-xs text-sky-200">USER</code> ou propriétaire de la ressource) pour consulter cette section.
        </p>

        @if (authService.isAuthenticated()) {
          <div class="mt-4 rounded-2xl border border-white/15 bg-white/10 p-3.5 text-left text-xs text-sky-100">
            <p><strong>Session :</strong> {{ authService.user()?.username }}</p>
            <p class="mt-1">
              <strong>Rôles JWT :</strong>
              <span class="font-mono text-amber-200">
                {{ authService.roles().length > 0 ? authService.roles().join(', ') : 'Aucun rôle applicatif' }}
              </span>
            </p>
          </div>
        }

        <div class="mt-6 flex flex-wrap justify-center gap-3">
          <a
            [routerLink]="authService.defaultHomeRoute()"
            class="rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-5 py-2.5 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110"
          >
            {{ authService.isAuthenticated() ? 'Retour à mon espace' : 'Retour à l’accueil' }}
          </a>
          @if (authService.isAuthenticated()) {
            <button
              type="button"
              (click)="authService.logout()"
              class="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white hover:bg-white/20"
            >
              <lucide-icon [img]="LogoutIcon" class="h-4 w-4"></lucide-icon>
              Se déconnecter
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
