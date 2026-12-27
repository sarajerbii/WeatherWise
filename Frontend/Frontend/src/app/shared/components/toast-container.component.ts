import { Component, inject } from '@angular/core';
import { LucideAngularModule, X, CheckCircle2, AlertCircle, Info, AlertTriangle } from 'lucide-angular';
import { NotificationToastService } from '../../core/services/notification-toast.service';
import { TranslatePipe } from '../pipes/translate.pipe';

@Component({
  selector: 'ww-toast-container',
  standalone: true,
  imports: [TranslatePipe, LucideAngularModule],
  template: `
    <div class="fixed bottom-4 right-4 z-50 flex w-full max-w-sm flex-col gap-2.5 px-4 sm:px-0" aria-live="polite">
      @for (toast of toastService.toasts(); track toast.id) {
        <div
          class="ww-page-enter flex items-start gap-3 rounded-2xl border bg-slate-950/85 p-4 text-white shadow-2xl backdrop-blur-xl transition-all"
          [class]="toast.type === 'success' ? 'border-emerald-400/40' : toast.type === 'error' ? 'border-rose-400/45' : toast.type === 'warning' ? 'border-amber-400/45' : 'border-sky-400/40'"
        >
          <div class="mt-0.5 shrink-0">
            @switch (toast.type) {
              @case ('success') {
                <lucide-icon [img]="SuccessIcon" class="h-4 w-4 text-emerald-300"></lucide-icon>
              }
              @case ('error') {
                <lucide-icon [img]="ErrorIcon" class="h-4 w-4 text-rose-300"></lucide-icon>
              }
              @case ('warning') {
                <lucide-icon [img]="WarnIcon" class="h-4 w-4 text-amber-300"></lucide-icon>
              }
              @default {
                <lucide-icon [img]="InfoIcon" class="h-4 w-4 text-sky-300"></lucide-icon>
              }
            }
          </div>
          <div class="min-w-0 flex-1">
            <p class="text-sm font-semibold text-white">{{ toast.title | t }}</p>
            @if (toast.detail) {
              <p class="mt-0.5 text-xs text-sky-100/80">{{ toast.detail | t }}</p>
            }
          </div>
          <button
            type="button"
            (click)="toastService.dismiss(toast.id)"
            class="shrink-0 rounded-lg p-1 text-slate-300 hover:bg-white/10 hover:text-white"
            [attr.aria-label]="'Fermer la notification' | t"
          >
            <lucide-icon [img]="CloseIcon" class="h-3.5 w-3.5"></lucide-icon>
          </button>
        </div>
      }
    </div>
  `,
})
export class ToastContainerComponent {
  readonly toastService = inject(NotificationToastService);
  readonly CloseIcon = X;
  readonly SuccessIcon = CheckCircle2;
  readonly ErrorIcon = AlertCircle;
  readonly WarnIcon = AlertTriangle;
  readonly InfoIcon = Info;
}
