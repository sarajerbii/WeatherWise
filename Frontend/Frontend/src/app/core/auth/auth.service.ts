import { Injectable, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { OAuthService, OAuthErrorEvent } from 'angular-oauth2-oidc';
import { environment } from '../../../environments/environment';
import { AuthenticatedUser } from '../../models/api-error.model';
import { Role } from '../../models/enums';
import { keycloakAuthConfig } from './auth.config';
import { TranslationService } from '../services/translation.service';

interface KeycloakJwtPayload {
  sub?: string;
  preferred_username?: string;
  email?: string;
  given_name?: string;
  family_name?: string;
  realm_access?: { roles?: string[] };
  resource_access?: Record<string, { roles?: string[] }>;
  exp?: number;
}

const POST_LOGIN_REDIRECT_KEY = 'ww_post_login_redirect';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly oauthService = inject(OAuthService);
  private readonly router = inject(Router);

  private readonly _isAuthenticated = signal<boolean>(false);
  private readonly i18n = inject(TranslationService);
  private readonly _user = signal<AuthenticatedUser | null>(null);
  private readonly _authError = signal<string | null>(null);
  private readonly _initialized = signal<boolean>(false);

  readonly isAuthenticated = this._isAuthenticated.asReadonly();
  readonly user = this._user.asReadonly();
  readonly authError = this._authError.asReadonly();
  readonly initialized = this._initialized.asReadonly();

  readonly roles = computed(() => this._user()?.roles ?? []);
  readonly isAdmin = computed(() => this._user()?.isAdmin ?? false);
  readonly isUser = computed(() => this.roles().includes(Role.USER));

  /**
   * Initialise le flux OpenID Connect (Authorization Code + PKCE) auprès de Keycloak.
   * En mode `demo` (`ng serve -c demo`), initialise uniquement un contexte local de test sans contacter Keycloak.
   */
  async initAuth(): Promise<void> {
    if (environment.demoMode) {
      this._initialized.set(true);
      return;
    }

    this.oauthService.configure(keycloakAuthConfig);
    this.oauthService.setupAutomaticSilentRefresh();

    this.oauthService.events.subscribe((event) => {
      if (event instanceof OAuthErrorEvent) {
        this._authError.set(this.i18n.t('La connexion a échoué. Veuillez réessayer.'));
      }
      if (event.type === 'token_received' || event.type === 'token_refreshed') {
        this.syncUserFromToken();
      }
      if (event.type === 'logout' || event.type === 'session_terminated' || event.type === 'session_error') {
        this.clearSessionLocal();
      }
    });

    try {
      await this.oauthService.loadDiscoveryDocumentAndTryLogin();
      this.syncUserFromToken();
    } catch {
      this._authError.set(
        this.i18n.t('La connexion est momentanément indisponible. Réessayez dans un instant.')
      );
      this.clearSessionLocal();
    } finally {
      this._initialized.set(true);
    }
  }

  /**
   * Retourne la route d'atterrissage par défaut selon le rôle réel extrait du JWT.
   * ADMIN -> /admin, USER -> /dashboard, sinon /forbidden (si authentifié sans rôle) ou /.
   */
  defaultHomeRoute(): string {
    if (!this.isAuthenticated()) {
      return '/';
    }
    if (this.isAdmin()) {
      return '/admin';
    }
    if (this.isUser()) {
      return '/dashboard';
    }
    return '/forbidden';
  }

  /**
   * Déclenche la redirection vers la page de connexion Keycloak (Authorization Code + PKCE).
   * Ne stocke un redirect explicite que lorsqu'une route protégée ciblée était demandée.
   */
  login(targetUrl?: string): void {
    this._authError.set(null);
    if (environment.demoMode) {
      this.enableDemoSession(Role.USER);
      this.router.navigateByUrl(targetUrl || this.defaultHomeRoute());
      return;
    }

    if (targetUrl && targetUrl !== '/' && targetUrl !== '/auth' && targetUrl !== '/auth/callback') {
      sessionStorage.setItem(POST_LOGIN_REDIRECT_KEY, targetUrl);
    } else {
      sessionStorage.removeItem(POST_LOGIN_REDIRECT_KEY);
    }
    this.oauthService.initCodeFlow();
  }

  /**
   * Déclenche la redirection vers l'écran d'inscription Keycloak.
   * L'utilisateur inscrit reçoit uniquement les rôles par défaut configurés dans Keycloak (USER, jamais ADMIN).
   */
  register(): void {
    this._authError.set(null);
    sessionStorage.removeItem(POST_LOGIN_REDIRECT_KEY);
    if (environment.demoMode) {
      this.enableDemoSession(Role.USER);
      this.router.navigateByUrl('/dashboard');
      return;
    }

    this.oauthService.initCodeFlow(undefined, { prompt: 'create' });
  }

  /**
   * Déconnexion OIDC complète avec révocation / fin de session Keycloak.
   */
  logout(): void {
    sessionStorage.removeItem(POST_LOGIN_REDIRECT_KEY);
    if (environment.demoMode) {
      this.clearSessionLocal();
      this.router.navigateByUrl('/');
      return;
    }

    this.clearSessionLocal();
    this.oauthService.logOut();
  }

  /**
   * Réinitialise uniquement l'état de session local (utile après 401 ou expiration de jeton).
   */
  clearSessionLocal(): void {
    this._isAuthenticated.set(false);
    this._user.set(null);
  }

  /**
   * Traite le callback OAuth2 après retour de Keycloak (`/auth/callback`).
   * Applique la redirection par rôle (USER -> /dashboard, ADMIN -> /admin)
   * ou redirige vers /forbidden si le deep-link demandé dépasse les privilèges du JWT.
   */
  async handleCallback(): Promise<string> {
    if (environment.demoMode) {
      return this.defaultHomeRoute();
    }

    try {
      await this.oauthService.loadDiscoveryDocumentAndTryLogin();
      this.syncUserFromToken();
      const savedRedirect = sessionStorage.getItem(POST_LOGIN_REDIRECT_KEY);
      sessionStorage.removeItem(POST_LOGIN_REDIRECT_KEY);

      if (this.isAuthenticated()) {
        if (savedRedirect && savedRedirect !== '/auth' && savedRedirect !== '/auth/callback') {
          if (savedRedirect.startsWith('/admin') && !this.isAdmin()) {
            return '/forbidden';
          }
          return savedRedirect;
        }
        return this.defaultHomeRoute();
      }
      return '/auth';
    } catch {
      this._authError.set(this.i18n.t('La connexion a échoué. Veuillez réessayer.'));
      return '/auth';
    }
  }

  /**
   * Retourne le JWT d'accès courant pour l'en-tête `Authorization: Bearer`.
   */
  getAccessToken(): string | null {
    if (environment.demoMode && this._isAuthenticated()) {
      return 'demo-jwt-token';
    }
    if (!this.oauthService.hasValidAccessToken()) {
      return null;
    }
    return this.oauthService.getAccessToken();
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role.toUpperCase());
  }

  hasAnyRole(requiredRoles: string[]): boolean {
    if (requiredRoles.length === 0) return true;
    return requiredRoles.some((r) => this.hasRole(r));
  }

  /**
   * Uniquement utilisé dans l'environnement isolé `demo` (`ng serve -c demo`).
   */
  enableDemoSession(role: Role): void {
    if (!environment.demoMode) return;
    const isAdmin = role === Role.ADMIN;
    this._isAuthenticated.set(true);
    this._user.set({
      sub: isAdmin ? 'demo-admin-sub-001' : 'demo-user-sub-001',
      username: isAdmin ? 'admin.weatherwise' : 'gdenguir',
      email: isAdmin ? 'admin@weatherwise.local' : 'user@weatherwise.local',
      firstName: isAdmin ? 'Administrateur' : 'Ghassen',
      lastName: isAdmin ? 'WeatherWise' : 'Denguir',
      roles: isAdmin ? [Role.USER, Role.ADMIN] : [Role.USER],
      isAdmin,
    });
  }

  private syncUserFromToken(): void {
    if (!this.oauthService.hasValidAccessToken()) {
      this.clearSessionLocal();
      return;
    }

    const token = this.oauthService.getAccessToken();
    const payload = this.decodeJwt(token);
    if (!payload) {
      this.clearSessionLocal();
      return;
    }

    const realmRoles = payload.realm_access?.roles ?? [];
    const clientRoles = payload.resource_access?.[environment.keycloak.clientId]?.roles ?? [];
    const normalizedRoles = Array.from(
      new Set(
        [...realmRoles, ...clientRoles].map((r) =>
          r.toUpperCase().replace(/^ROLE_/, '')
        )
      )
    );

    const user: AuthenticatedUser = {
      sub: payload.sub ?? '',
      username: payload.preferred_username ?? 'utilisateur',
      email: payload.email ?? '',
      firstName: payload.given_name ?? '',
      lastName: payload.family_name ?? '',
      roles: normalizedRoles,
      isAdmin: normalizedRoles.includes(Role.ADMIN),
    };

    this._isAuthenticated.set(true);
    this._user.set(user);
    this._authError.set(null);
  }

  private decodeJwt(token: string): KeycloakJwtPayload | null {
    try {
      const parts = token.split('.');
      if (parts.length !== 3) return null;
      const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      );
      return JSON.parse(jsonPayload) as KeycloakJwtPayload;
    } catch {
      return null;
    }
  }
}
