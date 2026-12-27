import { City } from './city.model';

export interface Pollutant {
  type: 'PM2.5' | 'PM10' | 'O3' | 'NO2' | 'SO2' | 'CO' | string;
  value: number;
  unit: string;
}

export interface PollenIndex {
  grass: number;
  birch: number;
  olive: number;
  alder?: number;
  overallLevel: string;
}

export interface AirQualityObservation {
  id: number | string;
  cityId?: number;
  source?: string;
  /** Niveau de pollen global renvoyé par Air-Quality-Service (valeur numérique). */
  pollenLevel?: number | null;
  dominantPollutant?: string | null;
  observedAt: string;
  aqi: number;
  aqiCategory: string;
  healthAdvice: string;
  pollutants: Pollutant[];
  pollen?: PollenIndex;
  city?: City;
  cityName?: string;
}
