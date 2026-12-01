export interface ApiErrorInfo {
  status: number;
  message: string;
  endpoint?: string;
  timestamp: string;
  isGatewayUnavailable: boolean;
}

export interface AuthenticatedUser {
  sub: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: string[];
  isAdmin: boolean;
}
