import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, tap, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { GatewayStatusService } from '../services/gateway-status.service';
import { NotificationToastService } from '../services/notification-toast.service';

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

      // Les microservices Spring renvoient un ProblemDetail (champ `detail`) ; d'autres services un champ `message`.
      const serverMessage: string | undefined = error.error?.message ?? error.error?.detail;
      let message = 'Une erreur inattendue est survenue.';
      if (error.status === 0) {
        message = 'Impossible de joindre Spring Cloud Gateway (http://localhost:8080). Vérifiez que la passerelle est active.';
      } else if (error.status === 401) {
        message = 'Session expirée ou jeton JWT invalide. Veuillez vous authentifier via Keycloak.';
        authService.clearSessionLocal();
        const currentUrl = router.url;
        if (!currentUrl.startsWith('/auth')) {
          router.navigate(['/auth'], {
            queryParams: currentUrl && currentUrl !== '/' ? { returnUrl: currentUrl } : undefined,
          });
        }
      } else if (error.status === 403) {
        message = 'Accès refusé : rôle ou autorisation insuffisante pour cette ressource.';
        if (!router.url.startsWith('/forbidden')) {
          router.navigate(['/forbidden']);
        }
      } else if (error.status === 404) {
        message = serverMessage || 'Ressource météorologique introuvable.';
      } else if (error.status === 409) {
        message = serverMessage || 'Conflit détecté (doublon ou dates incohérentes).';
      } else if (error.status === 503) {
        message = 'Microservice cible ou API météo externe temporairement indisponible (503).';
      } else if (serverMessage) {
        message = serverMessage;
      }

      gatewayStatus.reportError({
        status: error.status,
        message,
        endpoint: req.url,
        timestamp: new Date().toISOString(),
        isGatewayUnavailable,
      });

      if (error.status !== 404) {
        toast.error(`Erreur HTTP ${error.status || 'Réseau'}`, message);
      }

      return throwError(() => error);
    })
  );
};
