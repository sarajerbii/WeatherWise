import { Language, TemperatureUnit, WindSpeedUnit } from './enums';

export interface UserPreference {
  id?: number;
  userId?: string;
  temperatureUnit: TemperatureUnit;
  windSpeedUnit: WindSpeedUnit;
  language: Language;
  notificationsEnabled: boolean;
  /** Choisie automatiquement au premier favori (événement favorite.added). */
  defaultCityId?: number | null;
}

export interface UpdateNotificationsRequest {
  notificationsEnabled: boolean;
}
