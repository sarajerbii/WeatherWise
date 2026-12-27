import { Injectable, signal } from '@angular/core';

export interface ToastMessage {
  id: number;
  type: 'info' | 'success' | 'warning' | 'error';
  title: string;
  detail?: string;
}

@Injectable({
  providedIn: 'root',
})
export class NotificationToastService {
  private nextId = 1;
  private readonly _toasts = signal<ToastMessage[]>([]);
  readonly toasts = this._toasts.asReadonly();

  show(type: ToastMessage['type'], title: string, detail?: string, durationMs = 5000): void {
    const id = this.nextId++;
    this._toasts.update((list) => [...list, { id, type, title, detail }]);

    if (durationMs > 0) {
      setTimeout(() => this.dismiss(id), durationMs);
    }
  }

  success(title: string, detail?: string): void {
    this.show('success', title, detail);
  }

  error(title: string, detail?: string): void {
    this.show('error', title, detail, 7000);
  }

  warning(title: string, detail?: string): void {
    this.show('warning', title, detail, 6000);
  }

  info(title: string, detail?: string): void {
    this.show('info', title, detail);
  }

  dismiss(id: number): void {
    this._toasts.update((list) => list.filter((t) => t.id !== id));
  }
}
