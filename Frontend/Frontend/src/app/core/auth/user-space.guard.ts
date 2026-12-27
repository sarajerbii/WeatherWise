import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Écrans propres aux utilisateurs (voyages) : un compte ADMIN est renvoyé vers sa console. */
export const userSpaceGuard: CanActivateFn = () =>
  inject(AuthService).isAdmin() ? inject(Router).createUrlTree(['/admin']) : true;
