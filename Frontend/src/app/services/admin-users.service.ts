import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ManagedUser, UpdateUserRoleRequest } from '../models/admin-user.model';

@Injectable({
  providedIn: 'root',
})
export class AdminUsersService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}${environment.apiRoutes.adminUsers}`;

  /** GET /api/admin/users (ADMIN) */
  getUsers(): Observable<ManagedUser[]> {
    return this.http.get<ManagedUser[]>(this.baseUrl);
  }

  /** PUT /api/admin/users/{id}/roles (ADMIN) */
  updateUserAccess(userId: string, payload: UpdateUserRoleRequest): Observable<ManagedUser> {
    return this.http.put<ManagedUser>(`${this.baseUrl}/${encodeURIComponent(userId)}/roles`, payload);
  }
}
