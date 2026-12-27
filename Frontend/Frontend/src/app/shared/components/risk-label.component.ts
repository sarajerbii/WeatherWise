import { Component, Input } from '@angular/core';
import { RiskLevel } from '../../models/enums';
import { TranslatePipe } from '../pipes/translate.pipe';

@Component({
  selector: 'ww-risk-label',
  standalone: true,
  imports: [TranslatePipe],
  template: `
    <span
      class="inline-flex items-center gap-1.5 text-xs font-semibold"
      [class.text-emerald-300]="level === RiskLevel.LOW"
      [class.text-amber-300]="level === RiskLevel.MODERATE"
      [class.text-rose-300]="level === RiskLevel.HIGH"
    >
      @switch (level) {
        @case (RiskLevel.LOW) { {{ 'Faible' | t }} }
        @case (RiskLevel.MODERATE) { {{ 'Modéré' | t }} }
        @case (RiskLevel.HIGH) { {{ 'Élevé' | t }} }
        @default { — }
      }
    </span>
  `,
})
export class RiskLabelComponent {
  readonly RiskLevel = RiskLevel;
  @Input() level?: RiskLevel;
}
