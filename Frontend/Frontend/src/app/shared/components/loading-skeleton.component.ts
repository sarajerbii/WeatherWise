import { Component, Input } from '@angular/core';
import { TranslatePipe } from '../pipes/translate.pipe';

@Component({
  selector: 'ww-loading-skeleton',
  standalone: true,
  imports: [TranslatePipe],
  template: `
    <div class="animate-pulse space-y-3" [attr.aria-label]="label | t">
      @for (row of rowsArray; track $index) {
        <div class="h-14 rounded-2xl border border-white/10 bg-gradient-to-r from-white/10 via-sky-300/15 to-white/10 backdrop-blur-xs"></div>
      }
    </div>
  `,
})
export class LoadingSkeletonComponent {
  @Input() rows = 3;
  @Input() label = 'Chargement des données...';

  get rowsArray(): number[] {
    return Array.from({ length: this.rows }, (_, i) => i);
  }
}
