import { Pipe, PipeTransform, inject } from '@angular/core';
import { WindSpeedUnit } from '../../models/enums';
import { UserPreferencesService } from '../../services/user-preferences.service';

@Pipe({
  name: 'unitWind',
  standalone: true,
  pure: false,
})
export class UnitWindPipe implements PipeTransform {
  private readonly prefsService = inject(UserPreferencesService);

  transform(kmhValue: number | null | undefined, showUnit = true): string {
    if (kmhValue === null || kmhValue === undefined || Number.isNaN(kmhValue)) {
      return '—';
    }
    const unit = this.prefsService.preferences().windSpeedUnit;
    if (unit === WindSpeedUnit.M_S) {
      const ms = kmhValue / 3.6;
      return showUnit ? `${ms.toFixed(1)} m/s` : ms.toFixed(1);
    }
    if (unit === WindSpeedUnit.MPH) {
      const mph = kmhValue * 0.621371;
      return showUnit ? `${mph.toFixed(1)} mph` : mph.toFixed(1);
    }
    return showUnit ? `${kmhValue.toFixed(1)} km/h` : kmhValue.toFixed(1);
  }
}
