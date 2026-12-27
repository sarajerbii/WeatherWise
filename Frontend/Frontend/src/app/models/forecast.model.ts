import { City } from './city.model';
import { Granularity } from './enums';

export interface ForecastPeriod {
  id?: number;
  startTime: string; // LocalDateTime ISO-8601
  endTime: string; // LocalDateTime ISO-8601
  granularity: Granularity;
}

export interface Forecast {
  id: number | string;
  cityId?: number;
  temperatureMin: number;
  temperatureMax: number;
  precipitationProbability: number;
  precipitationAmount: number;
  windSpeed: number;
  condition: string;
  period: ForecastPeriod;
  city?: City;
  cityName?: string;
}

export interface ForecastComparison {
  city: string;
  periodA: string;
  periodB: string;
  forecastsA: Forecast[];
  forecastsB: Forecast[];
  averageTempDiff?: number;
  maxTempDiff?: number;
  precipitationDiff?: number;
}
