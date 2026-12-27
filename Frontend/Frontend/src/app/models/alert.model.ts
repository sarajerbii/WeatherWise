import { City } from './city.model';
import {
  AlertStatus,
  ComparisonOperator,
  DeliveryStatus,
  NotificationChannel,
  Severity,
  WeatherParameter,
} from './enums';

export interface AlertRule {
  id: number;
  name: string;
  parameter: WeatherParameter;
  operator: ComparisonOperator;
  threshold: number;
  severity: Severity;
  active: boolean;
  city?: City;
  cityId?: number;
  cityName?: string;
}

export interface AlertRuleRequest {
  name: string;
  parameter: WeatherParameter;
  operator: ComparisonOperator;
  threshold: number;
  severity: Severity;
  active: boolean;
  cityId?: number;
  cityName?: string;
}

export interface WeatherAlert {
  id: number;
  triggeredAt: string; // LocalDateTime ISO-8601
  measuredValue: number;
  severity: Severity;
  status: AlertStatus;
  message: string;
  expiresAt?: string;
  rule?: AlertRule;
  city?: City;
  cityName?: string;
  userId?: string;
  ruleName?: string;
  parameter?: WeatherParameter;
}

export interface AlertNotification {
  id: number;
  sentAt: string; // LocalDateTime ISO-8601
  channel: NotificationChannel;
  status: DeliveryStatus;
  attempts: number;
  errorMessage?: string | null;
  alert?: WeatherAlert;
}
