import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, tap, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { GatewayStatusService } from '../services/gateway-status.service';
import { NotificationToastService } from '../services/notification-toast.service';
import { SILENT_REQUEST } from './silent-request';

/** Message lisible, quel que soit le service : {message}, ProblemDetail {detail}, {error} ou {errors: {champ: texte}}. */
function readServerMessage(body: any): string | undefined {
  if (!body || typeof body !== 'object') return undefined;
  if (typeof body.message === 'string' && body.message) return body.message;
  if (typeof body.detail === 'string') return body.detail;
  if (body.errors && typeof body.errors === 'object') {
    return Object.entries(body.errors).map(([field, text]) => `${field} : ${text}`).join(' · ');
  }
  // Erreur par défaut de Spring ({error: "Not Found", path}) : rien d'utile à afficher
  return typeof body.error === 'string' && !body.path ? body.error : undefined;
}

export const httpErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const authService = inject(AuthService);
  const gatewayStatus = inject(GatewayStatusService);
  const toast = inject(NotificationToastService);

  return next(req).pipe(
    tap(() => {
      if (req.url.includes('/api/')) {
        gatewayStatus.markHealthy();
      }
    }),
    catchError((error: HttpErrorResponse) => {
      const isGatewayUnavailable =
        error.status === 0 || error.status === 502 || error.status === 503 || error.status === 504;

      const serverMessage = readServerMessage(error.error);
      let message = 'Une erreur inattendue est survenue.';
      if (error.status === 0) {
        message = 'Connexion impossible. Vérifiez votre accès à Internet, puis réessayez.';
      } else if (error.status === 401) {
        message = 'Votre session a expiré. Veuillez vous reconnecter.';
        authService.clearSessionLocal();
        const currentUrl = router.url;
        if (!currentUrl.startsWith('/auth')) {
          router.navigate(['/auth'], {
            queryParams: currentUrl && currentUrl !== '/' ? { returnUrl: currentUrl } : undefined,
          });
        }
      } else if (error.status === 403) {
        message = 'Vous n’avez pas accès à cette page.';
        if (!router.url.startsWith('/forbidden') && !req.context.get(SILENT_REQUEST)) {
          router.navigate(['/forbidden']);
        }
      } else if (error.status === 404) {
        message = serverMessage || 'Aucune donnée trouvée.';
      } else if (error.status === 409) {
        message = serverMessage || 'Cet élément existe déjà ou les dates ne sont pas cohérentes.';
      } else if (error.status === 503) {
        message = 'Ce service est momentanément indisponible. Réessayez dans un instant.';
      } else if (serverMessage && error.status < 500) {
        message = serverMessage;
      } else if (error.status >= 500) {
        // La Gateway répond 500 tant qu'un service n'est pas visible dans Eureka (environ 30 s après son démarrage)
        message = 'Ce service est momentanément indisponible. Réessayez dans un instant.';
      }

      // Les écrans lisent `err.error.message` : même forme pour tous les services
      const normalized = new HttpErrorResponse({
        error: { ...(error.error && typeof error.error === 'object' ? error.error : {}), message },
        headers: error.headers,
        status: error.status,
        statusText: error.statusText,
        url: error.url ?? undefined,
      });

      if (req.context.get(SILENT_REQUEST) && error.status !== 401) {
        return throwError(() => normalized);
      }

      gatewayStatus.reportError({
        status: error.status,
        message,
        endpoint: req.url,
        timestamp: new Date().toISOString(),
        isGatewayUnavailable,
      });

      if (error.status !== 404) {
        toast.error(error.status === 0 ? 'Problème de connexion' : 'Un problème est survenu', message);
      }

      return throwError(() => normalized);
    })
  );
};
