import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map, of, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { City } from '../../models/city.model';
import { notFoundError } from '../api/mappers';

/**
 * Les écrans raisonnent en noms de villes ; Weather-Data, Air-Quality et Weather-Alert
 * identifient une ville par son `cityId` (référentiel de City-Favorites-Service).
 * Ce service fait la traduction nom / coordonnées -> City et mémorise les résultats.
 */
@Injectable({ providedIn: 'root' })
export class CityResolverService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.cities}`;
  private readonly byName = new Map<string, City>();
  private readonly byId = new Map<number, City>();

  /** GET /api/cities/search?name= (liste) ; correspondance exacte d'abord, sinon première ville trouvée. */
  resolveByName(name: string): Observable<City> {
    const key = name.trim().toLowerCase();
    const cached = this.byName.get(key);
    if (cached) return of(cached);

    const params = new HttpParams().set('name', name.trim());
    return this.http.get<City[]>(`${this.baseUrl}/search`, { params }).pipe(
      map((list) => {
        const found = list.find((c) => c.name.toLowerCase() === key) ?? list[0];
        if (!found) notFoundError(`Ville introuvable : ${name}`);
        return found;
      }),
      tap((city) => this.remember(key, city))
    );
  }

  /** GET /api/cities/search?lat=&lon= (une seule ville, 404 si aucune dans la zone). */
  resolveByCoords(lat: number, lon: number): Observable<City> {
    const params = new HttpParams().set('lat', lat.toString()).set('lon', lon.toString());
    return this.http
      .get<City>(`${this.baseUrl}/search`, { params })
      .pipe(tap((city) => this.remember(city.name.toLowerCase(), city)));
  }

  /** GET /api/cities/{id} */
  resolveById(id: number): Observable<City> {
    const cached = this.byId.get(id);
    if (cached) return of(cached);
    return this.http.get<City>(`${this.baseUrl}/${id}`).pipe(tap((city) => this.remember(city.name.toLowerCase(), city)));
  }

  /** GET /api/cities (référentiel complet) */
  listAll(): Observable<City[]> {
    return this.http.get<City[]>(this.baseUrl).pipe(tap((list) => list.forEach((c) => this.remember(c.name.toLowerCase(), c))));
  }

  private remember(key: string, city: City): void {
    this.byName.set(key, city);
    this.byId.set(city.id, city);
  }
}
