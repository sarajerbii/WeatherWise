import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { guestGuard } from './core/auth/guest.guard';
import { roleGuard } from './core/auth/role.guard';
import { userSpaceGuard } from './core/auth/user-space.guard';
import { Role } from './models/enums';
import { AdminLayoutComponent } from './layouts/admin-layout/admin-layout.component';
import { MainLayoutComponent } from './layouts/main-layout/main-layout.component';
import { AdminMeasurementsComponent } from './features/admin-measurements/admin-measurements.component';
import { AdminComponent } from './features/admin/admin.component';
import { AirQualityComponent } from './features/air-quality/air-quality.component';
import { AlertsComponent } from './features/alerts/alerts.component';
import { AuthCallbackComponent } from './features/auth/auth-callback.component';
import { AuthComponent } from './features/auth/auth.component';
import { ForbiddenComponent } from './features/auth/forbidden.component';
import { CitiesComponent } from './features/cities/cities.component';
import { CurrentWeatherComponent } from './features/current-weather/current-weather.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { FavoritesComponent } from './features/favorites/favorites.component';
import { ForecastsComponent } from './features/forecasts/forecasts.component';
import { InsightsComponent } from './features/insights/insights.component';
import { LandingComponent } from './features/landing/landing.component';
import { PreferencesComponent } from './features/preferences/preferences.component';
import { TripsComponent } from './features/trips/trips.component';

export const routes: Routes = [
  // Espace Visiteur (public, aucun JWT requis)
  { path: '', component: LandingComponent, title: 'WeatherWise — Accueil' },
  {
    path: 'auth',
    component: AuthComponent,
    canActivate: [guestGuard],
    title: 'WeatherWise — Connexion',
  },
  {
    path: 'auth/register',
    component: AuthComponent,
    canActivate: [guestGuard],
    data: { mode: 'register' },
    title: 'WeatherWise — Inscription',
  },
  { path: 'auth/callback', component: AuthCallbackComponent, title: 'WeatherWise — Connexion' },
  { path: 'forbidden', component: ForbiddenComponent, title: 'WeatherWise — Accès refusé' },

  // Espace Utilisateur authentifié (rôle USER requis)
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard, roleGuard],
    data: { roles: [Role.USER] },
    children: [
      { path: 'dashboard', component: DashboardComponent, title: 'WeatherWise — Tableau de bord' },
      { path: 'weather', component: CurrentWeatherComponent, title: 'WeatherWise — Météo actuelle' },
      { path: 'forecasts', component: ForecastsComponent, title: 'WeatherWise — Prévisions' },
      { path: 'air-quality', component: AirQualityComponent, title: 'WeatherWise — Qualité de l’air' },
      { path: 'cities', component: CitiesComponent, title: 'WeatherWise — Recherche de villes' },
      { path: 'favorites', component: FavoritesComponent, title: 'WeatherWise — Favoris' },
      { path: 'alerts', component: AlertsComponent, title: 'WeatherWise — Alertes' },
      { path: 'preferences', component: PreferencesComponent, title: 'WeatherWise — Préférences' },
      { path: 'trips', component: TripsComponent, canActivate: [userSpaceGuard], title: 'WeatherWise — Voyages' },
      { path: 'insights', component: InsightsComponent, title: 'WeatherWise — Recommandations' },
    ],
  },

  // Espace Administrateur distinct (rôle ADMIN requis)
  {
    path: 'admin',
    component: AdminLayoutComponent,
    canActivate: [authGuard, roleGuard],
    data: { roles: [Role.ADMIN] },
    children: [
      { path: '', component: AdminComponent, data: { section: 'overview' }, title: 'WeatherWise — Administration' },
      { path: 'alerts', component: AdminComponent, data: { section: 'alerts' }, title: 'WeatherWise — Toutes les alertes' },
      { path: 'rules', component: AdminComponent, data: { section: 'rules' }, title: 'WeatherWise — Règles de recommandation' },
      { path: 'measurements', component: AdminMeasurementsComponent, title: 'WeatherWise — Gestion des mesures' },
      { path: 'supervision', component: AdminComponent, data: { section: 'supervision' }, title: 'WeatherWise — État des services' },
    ],
  },

  { path: '**', redirectTo: '' },
];
