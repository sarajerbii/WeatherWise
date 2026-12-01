import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  APP_INITIALIZER,
  ApplicationConfig,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideOAuthClient } from 'angular-oauth2-oidc';
import { environment } from '../environments/environment';
import { AuthService } from './core/auth/auth.service';
import { demoMockInterceptor } from './core/interceptors/demo-mock.interceptor';
import { httpErrorInterceptor } from './core/interceptors/http-error.interceptor';
import { jwtAuthInterceptor } from './core/interceptors/jwt-auth.interceptor';
import { routes } from './app.routes';

function initializeAuthFactory(authService: AuthService): () => Promise<void> {
  return () => authService.initAuth();
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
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
