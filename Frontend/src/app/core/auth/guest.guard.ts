import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Empêche un utilisateur déjà authentifié d'accéder aux écrans de connexion/inscription
 * et le redirige directement vers son espace (USER -> /dashboard, ADMIN -> /admin).
 */
export const guestGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    return true;
  }

  return router.createUrlTree([authService.defaultHomeRoute()]);
};
