import { Language, NotificationChannel, TemperatureUnit, WindSpeedUnit } from './enums';

export interface UserPreference {
  id?: number;
  userId?: string;
  temperatureUnit: TemperatureUnit;
  windSpeedUnit: WindSpeedUnit;
  language: Language;
  notificationChannel: NotificationChannel;
  notificationsEnabled: boolean;
}

export interface UpdateNotificationsRequest {
  notificationsEnabled: boolean;
}
