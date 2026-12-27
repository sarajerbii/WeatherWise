import { Injectable, signal } from '@angular/core';
import { ApiErrorInfo } from '../../models/api-error.model';

@Injectable({
  providedIn: 'root',
})
export class GatewayStatusService {
  private readonly _gatewayUnreachable = signal<boolean>(false);
  private readonly _lastError = signal<ApiErrorInfo | null>(null);

  readonly gatewayUnreachable = this._gatewayUnreachable.asReadonly();
  readonly lastError = this._lastError.asReadonly();

  markHealthy(): void {
    this._gatewayUnreachable.set(false);
    this._lastError.set(null);
  }

  reportError(error: ApiErrorInfo): void {
    this._lastError.set(error);
    if (error.isGatewayUnavailable) {
      this._gatewayUnreachable.set(true);
    }
  }

  clearError(): void {
    this._lastError.set(null);
    this._gatewayUnreachable.set(false);
  }
}
