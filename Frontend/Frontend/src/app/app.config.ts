import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeAr from '@angular/common/locales/ar-TN';
import localeFr from '@angular/common/locales/fr';
import {
  APP_INITIALIZER,
  ApplicationConfig,
  provideZoneChangeDetection,
} from '@angular/core';
import { TitleStrategy, provideRouter } from '@angular/router';
import { provideOAuthClient } from 'angular-oauth2-oidc';
import { environment } from '../environments/environment';
import { AuthService } from './core/auth/auth.service';
import { demoMockInterceptor } from './core/interceptors/demo-mock.interceptor';
import { httpErrorInterceptor } from './core/interceptors/http-error.interceptor';
import { jwtAuthInterceptor } from './core/interceptors/jwt-auth.interceptor';
import { TranslatedTitleStrategy } from './core/services/translated-title.strategy';
import { routes } from './app.routes';

registerLocaleData(localeFr);
registerLocaleData(localeAr);

function initializeAuthFactory(authService: AuthService): () => Promise<void> {
  return () => authService.initAuth();
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    { provide: TitleStrategy, useExisting: TranslatedTitleStrategy },
    provideOAuthClient(),
    provideHttpClient(
      withInterceptors(
        environment.demoMode
          ? [jwtAuthInterceptor, demoMockInterceptor, httpErrorInterceptor]
          : [jwtAuthInterceptor, httpErrorInterceptor]
      )
    ),
    {
      provide: APP_INITIALIZER,
      useFactory: initializeAuthFactory,
      deps: [AuthService],
      multi: true,
    },
  ],
};
