/**
 * Formes JSON réellement renvoyées par les microservices WeatherWise.
 * Chaque type est la copie fidèle d'un record Java (ou d'un sérialiseur Django) du dépôt.
 */

/** Spring Data PagedModel (Weather-Data-Service, Spring Boot 4). */
export interface PagedModelDto<T> {
  content: T[];
  page?: { size: number; number: number; totalElements: number; totalPages: number };
}

/** tn.esprit.weatherdataservice.dto.WeatherObservationResponse */
export interface WeatherObservationDto {
  id: string;
  cityId: number;
  observedAt: string;
  temperature: number;
  humidity: number;
  pressure: number;
  windSpeed: number;
  windDirection: number | null;
  description: string | null;
}

/** tn.esprit.weatherdataservice.dto.ForecastResponse */
export interface ForecastDto {
  id: string;
  cityId: number;
  period: { startTime: string; endTime: string; granularity: 'HOURLY' | 'DAILY' };
  temperatureMin: number;
  temperatureMax: number;
  precipitationProbability: number | null;
  precipitationAmount: number | null;
  windSpeed: number | null;
  condition: string | null;
}

/** Air-Quality-Service : GET /api/air-quality/city/{cityId}/current (contrat utilisé par Weather-Alert). */
export interface AirQualityObservationDto {
  id: string;
  cityId: number;
  cityName?: string | null;
  observedAt: string;
  source?: string | null;
  pollenLevel?: number | null;
  pollutants?: { type: string; value: number; unit?: string | null }[] | null;
  airQualityIndex?: { aqiValue?: number | null; category?: string | null; dominantPollutant?: string | null } | null;
}
