import { Component, EventEmitter, Input, Output } from '@angular/core';
import { LucideAngularModule, AlertTriangle, RefreshCw } from 'lucide-angular';
import { TranslatePipe } from '../pipes/translate.pipe';

@Component({
  selector: 'ww-error-state',
  standalone: true,
  imports: [TranslatePipe, LucideAngularModule],
  template: `
    <div class="rounded-3xl border border-rose-400/35 bg-rose-950/55 p-6 text-rose-50 backdrop-blur-md shadow-lg">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
        <div class="flex items-start gap-3">
          <div class="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-rose-500/25 text-rose-200 ring-1 ring-rose-400/35">
            <lucide-icon [img]="AlertIcon" class="h-5 w-5"></lucide-icon>
          </div>
          <div>
            <h3 class="text-sm font-semibold text-white">{{ title | t }}</h3>
            <p class="mt-1 text-sm text-rose-100/90">{{ message | t }}</p>
            @if (hint) {
              <p class="mt-1.5 text-xs text-rose-200/80">{{ hint }}</p>
            }
          </div>
        </div>
        @if (retryable) {
          <button
            type="button"
            (click)="retry.emit()"
            class="inline-flex shrink-0 items-center gap-2 rounded-xl border border-rose-300/40 bg-rose-500/25 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-rose-500/40"
          >
            <lucide-icon [img]="RefreshIcon" class="h-3.5 w-3.5"></lucide-icon>
            {{ 'Réessayer' | t }}
          </button>
        }
      </div>
    </div>
  `,
})
export class ErrorStateComponent {
  readonly AlertIcon = AlertTriangle;
  readonly RefreshIcon = RefreshCw;

  @Input() title = 'Service momentanément indisponible';
  @Input() message = 'Impossible d’afficher ces données pour le moment.';
  @Input() hint?: string;
  @Input() retryable = true;
  @Output() retry = new EventEmitter<void>();
}
