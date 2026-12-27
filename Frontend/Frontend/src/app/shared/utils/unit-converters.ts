import { TemperatureUnit, WindSpeedUnit } from '../../models/enums';

export function convertTemperature(celsius: number, unit: TemperatureUnit): number {
  if (unit === TemperatureUnit.FAHRENHEIT) {
    return Number(((celsius * 9) / 5 + 32).toFixed(1));
  }
  return Number(celsius.toFixed(1));
}

export function temperatureUnitSuffix(unit: TemperatureUnit): string {
  return unit === TemperatureUnit.FAHRENHEIT ? '°F' : '°C';
}

export function convertWindSpeed(kmh: number, unit: WindSpeedUnit): number {
  if (unit === WindSpeedUnit.M_S) {
    return Number((kmh / 3.6).toFixed(1));
  }
  if (unit === WindSpeedUnit.MPH) {
    return Number((kmh * 0.621371).toFixed(1));
  }
  return Number(kmh.toFixed(1));
}

export function windSpeedUnitSuffix(unit: WindSpeedUnit): string {
  if (unit === WindSpeedUnit.M_S) return 'm/s';
  if (unit === WindSpeedUnit.MPH) return 'mph';
  return 'km/h';
}
