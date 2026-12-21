import { Role } from './enums';

export interface ManagedUser {
  id: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: Role[];
  enabled: boolean;
  lastLoginAt?: string;
}

export interface UpdateUserRoleRequest {
  roles: Role[];
  enabled?: boolean;
}
