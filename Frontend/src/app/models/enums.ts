export enum Role {
  USER = 'USER',
  ADMIN = 'ADMIN',
}

export enum TemperatureUnit {
  CELSIUS = 'CELSIUS',
  FAHRENHEIT = 'FAHRENHEIT',
}

export enum WindSpeedUnit {
  KM_H = 'KM_H',
  M_S = 'M_S',
  MPH = 'MPH',
}

export enum Language {
  FR = 'FR',
  EN = 'EN',
  AR = 'AR',
}

export enum NotificationChannel {
  EMAIL = 'EMAIL',
  SMS = 'SMS',
  PUSH = 'PUSH',
}

export enum TripStatus {
  PLANNED = 'PLANNED',
  ONGOING = 'ONGOING',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

export enum RiskLevel {
  LOW = 'LOW',
  MODERATE = 'MODERATE',
  HIGH = 'HIGH',
}

export enum Granularity {
  HOURLY = 'HOURLY',
  DAILY = 'DAILY',
}

export enum WeatherParameter {
  TEMPERATURE = 'TEMPERATURE',
  WIND_SPEED = 'WIND_SPEED',
  PRECIPITATION = 'PRECIPITATION',
  HUMIDITY = 'HUMIDITY',
  AIR_QUALITY_INDEX = 'AIR_QUALITY_INDEX',
  PM25 = 'PM25',
  PM10 = 'PM10',
  O3 = 'O3',
  NO2 = 'NO2',
  SO2 = 'SO2',
  CO = 'CO',
}

export enum ComparisonOperator {
  GREATER_THAN = 'GREATER_THAN',
  GREATER_OR_EQUAL = 'GREATER_OR_EQUAL',
  LESS_THAN = 'LESS_THAN',
  LESS_OR_EQUAL = 'LESS_OR_EQUAL',
}

export enum Severity {
  INFO = 'INFO',
  WARNING = 'WARNING',
  CRITICAL = 'CRITICAL',
}

export enum AlertStatus {
  ACTIVE = 'ACTIVE',
  RESOLVED = 'RESOLVED',
  EXPIRED = 'EXPIRED',
}

export enum DeliveryStatus {
  PENDING = 'PENDING',
  SENT = 'SENT',
  FAILED = 'FAILED',
}

export enum RecommendationCategory {
  CLOTHING = 'CLOTHING',
  UMBRELLA = 'UMBRELLA',
  ACTIVITY = 'ACTIVITY',
  HEALTH = 'HEALTH',
}
