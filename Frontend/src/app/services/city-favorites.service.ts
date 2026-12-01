import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AddFavoriteRequest, City, CityRequest, FavoriteCity } from '../models/city.model';

@Injectable({
  providedIn: 'root',
})
export class CityFavoritesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.cities}`;

  // ---------- Recherche (contrat d'API) ----------

  /** GET /api/cities/search?name={q} */
  searchByName(query: string): Observable<City[]> {
    const params = new HttpParams().set('name', query.trim());
    return this.http.get<City[]>(`${this.baseUrl}/search`, { params });
  }

  /**
   * GET /api/cities/search?lat=&lon=
   * Le service renvoie UNE ville (la plus proche) ou 404 : on normalise en tableau
   * (liste vide si aucune ville n'est trouvée) pour l'affichage.
   */
  searchByCoords(lat: number, lon: number): Observable<City[]> {
    const params = new HttpParams().set('lat', lat.toString()).set('lon', lon.toString());
    return this.http.get<City | City[]>(`${this.baseUrl}/search`, { params }).pipe(
      map((res) => (Array.isArray(res) ? res : [res])),
      catchError((err: HttpErrorResponse) => (err.status === 404 ? of([] as City[]) : throwError(() => err)))
    );
  }

  /** GET /api/cities/{id} */
  getCityById(id: number): Observable<City> {
    return this.http.get<City>(`${this.baseUrl}/${id}`);
  }

  // ---------- CRUD du référentiel de villes ----------

  /** GET /api/cities */
  listCities(): Observable<City[]> {
    return this.http.get<City[]>(this.baseUrl);
  }

  /** POST /api/cities (201, 400, 409 si la ville existe déjà) */
  createCity(request: CityRequest): Observable<City> {
    return this.http.post<City>(this.baseUrl, request);
  }

  /** PUT /api/cities/{id} */
  updateCity(id: number, request: CityRequest): Observable<City> {
    return this.http.put<City>(`${this.baseUrl}/${id}`, request);
  }

  /** DELETE /api/cities/{id} (204, 409 si la ville est utilisée dans des favoris) */
  deleteCity(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  // ---------- Favoris ----------

  /** GET /api/cities/favorites */
  getFavorites(): Observable<FavoriteCity[]> {
    return this.http.get<FavoriteCity[]>(`${this.baseUrl}/favorites`);
  }

  /** POST /api/cities/favorites */
  addFavorite(request: AddFavoriteRequest): Observable<FavoriteCity> {
    return this.http.post<FavoriteCity>(`${this.baseUrl}/favorites`, request);
  }

  /** PUT /api/cities/favorites/{id} : modifie l'alias */
  updateFavoriteAlias(favoriteId: number, alias: string): Observable<FavoriteCity> {
    return this.http.put<FavoriteCity>(`${this.baseUrl}/favorites/${favoriteId}`, { alias });
  }

  /** DELETE /api/cities/favorites/{id} */
  removeFavorite(favoriteId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/favorites/${favoriteId}`);
  }
}
