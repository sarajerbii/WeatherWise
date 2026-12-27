import { Pipe, PipeTransform, inject } from '@angular/core';
import { TemperatureUnit } from '../../models/enums';
import { UserPreferencesService } from '../../services/user-preferences.service';

@Pipe({
  name: 'unitTemp',
  standalone: true,
  pure: false,
})
export class UnitTempPipe implements PipeTransform {
  private readonly prefsService = inject(UserPreferencesService);

  transform(celsiusValue: number | null | undefined, showUnit = true): string {
    if (celsiusValue === null || celsiusValue === undefined || Number.isNaN(celsiusValue)) {
      return '—';
    }
    const unit = this.prefsService.preferences().temperatureUnit;
    if (unit === TemperatureUnit.FAHRENHEIT) {
      const f = (celsiusValue * 9) / 5 + 32;
      return showUnit ? `${f.toFixed(1)} °F` : f.toFixed(1);
    }
    return showUnit ? `${celsiusValue.toFixed(1)} °C` : celsiusValue.toFixed(1);
  }
}
