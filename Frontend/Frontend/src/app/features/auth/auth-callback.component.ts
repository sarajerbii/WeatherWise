import { Component, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AtmosphericBackgroundComponent } from '../../shared/components/atmospheric-background.component';
import { TranslatePipe } from '../../shared/pipes/translate.pipe';

@Component({
  selector: 'ww-auth-callback',
  standalone: true,
  imports: [TranslatePipe, AtmosphericBackgroundComponent],
  template: `
    <div class="relative isolate flex min-h-screen items-center justify-center px-4 text-white">
      <ww-atmospheric-background></ww-atmospheric-background>
      <div class="ww-glass-shell rounded-3xl p-8 text-center">
        <div class="mx-auto h-9 w-9 animate-spin rounded-full border-3 border-sky-300 border-t-transparent"></div>
        <h1 class="mt-4 font-display text-base font-bold text-white">{{ 'Connexion en cours' | t }}</h1>
        <p class="mt-1 text-sm text-sky-100/80">{{ 'Nous préparons votre espace personnel...' | t }}</p>
      </div>
    </div>
  `,
})
export class AuthCallbackComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  async ngOnInit(): Promise<void> {
    const targetRoute = await this.authService.handleCallback();
    await this.router.navigateByUrl(targetRoute, { replaceUrl: true });
  }
}
