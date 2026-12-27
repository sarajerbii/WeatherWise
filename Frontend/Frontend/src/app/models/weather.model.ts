import { City } from './city.model';

export interface WeatherObservation {
  id: number | string;
  cityId?: number;
  observedAt: string; // LocalDateTime ISO-8601
  temperature: number;
  feelsLike?: number; // Optionnel si calculé/retourné par le backend ou Weather-Insights-Service
  humidity: number;
  pressure: number;
  windSpeed: number;
  windDirection: number;
  description: string;
  city?: City;
  cityName?: string;
}

export interface RefreshResponse {
  status?: string;
  message?: string;
  acceptedAt?: string;
}
