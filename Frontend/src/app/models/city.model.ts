import { Severity } from './enums';

export interface City {
  id: number;
  name: string;
  country: string;
  latitude: number;
  longitude: number;
  timezone: string;
}

/** Alerte meteo active sur la ville, recopie de city_alert_status (city-favorites-service). */
export interface ActiveAlert {
  alertId: number;
  severity: Severity;
  message: string;
  expiresAt?: string; // LocalDateTime ISO-8601
}

export interface FavoriteCity {
  id: number;
  addedAt: string; // LocalDateTime ISO-8601
  alias?: string;
  city: City;
  activeAlert?: ActiveAlert | null;
}

export interface AddFavoriteRequest {
  cityId: number;
  alias?: string;
}

/** Corps de POST /api/cities et PUT /api/cities/{id} */
export interface CityRequest {
  name: string;
  country: string;
  latitude: number;
  longitude: number;
  timezone?: string;
}
