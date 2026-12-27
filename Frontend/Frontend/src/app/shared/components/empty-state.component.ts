import { Component, EventEmitter, Input, Output } from '@angular/core';
import { LucideAngularModule, Inbox } from 'lucide-angular';
import { TranslatePipe } from '../pipes/translate.pipe';

@Component({
  selector: 'ww-empty-state',
  standalone: true,
  imports: [TranslatePipe, LucideAngularModule],
  template: `
    <div class="ww-glass-panel rounded-3xl p-10 text-center text-white">
      <div class="mx-auto mb-3 flex h-11 w-11 items-center justify-center rounded-xl border border-sky-300/25 bg-sky-400/15 text-sky-200">
        <lucide-icon [img]="InboxIcon" class="h-5 w-5"></lucide-icon>
      </div>
      <h3 class="text-base font-semibold text-white">{{ title | t }}</h3>
      <p class="mx-auto mt-1 max-w-md text-sm text-sky-100/75">{{ description | t }}</p>
      @if (actionLabel) {
        <button
          type="button"
          (click)="actionClick.emit()"
          class="mt-5 inline-flex items-center justify-center rounded-xl bg-gradient-to-r from-sky-400 to-blue-600 px-4 py-2 text-sm font-semibold text-white shadow-md transition-all hover:brightness-110"
        >
          {{ actionLabel }}
        </button>
      }
    </div>
  `,
})
export class EmptyStateComponent {
  readonly InboxIcon = Inbox;
  @Input() title = 'Aucune donnée disponible';
  @Input() description = 'Aucun élément ne correspond à votre sélection actuelle.';
  @Input() actionLabel?: string;
  @Output() actionClick = new EventEmitter<void>();
}
