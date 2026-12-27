import { AirQualityObservation, Pollutant } from '../../models/air-quality.model';
import { City } from '../../models/city.model';
import { Forecast } from '../../models/forecast.model';
import { WeatherObservation } from '../../models/weather.model';
import { AirQualityObservationDto, ForecastDto, WeatherObservationDto } from './api-dto';

/** "2026-12-21" -> instant ISO UTC attendu par Weather-Data (DateTimeFormat.ISO.DATE_TIME). */
export function toInstantParam(value: string, endOfDay = false): string {
  const v = (value ?? '').trim();
  if (/^\d{4}-\d{2}-\d{2}$/.test(v)) {
    return endOfDay ? `${v}T23:59:59Z` : `${v}T00:00:00Z`;
  }
  // date-heure saisie à l'écran : heure locale, convertie en UTC pour le backend
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2}(\.\d+)?)?$/.test(v)) {
    return new Date(v).toISOString();
  }
  return v;
}

/** Valeur d'un champ datetime-local (heure locale) : maintenant, décalé de `offsetMs`. */
export function localInputValue(offsetMs = 0): string {
  const d = new Date(Date.now() + offsetMs);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

export function mapObservation(dto: WeatherObservationDto, city?: City): WeatherObservation {
  return {
    id: dto.id,
    cityId: dto.cityId,
    observedAt: dto.observedAt,
    temperature: dto.temperature,
    humidity: dto.humidity,
    pressure: dto.pressure,
    windSpeed: dto.windSpeed,
    windDirection: dto.windDirection ?? 0,
    description: dto.description ?? '',
    city,
    cityName: city?.name,
  };
}

export function mapForecast(dto: ForecastDto, city?: City): Forecast {
  return {
    id: dto.id,
    cityId: dto.cityId,
    temperatureMin: dto.temperatureMin,
    temperatureMax: dto.temperatureMax,
    precipitationProbability: dto.precipitationProbability ?? 0,
    precipitationAmount: dto.precipitationAmount ?? 0,
    windSpeed: dto.windSpeed ?? 0,
    condition: dto.condition ?? '',
    period: {
      startTime: dto.period.startTime,
      endTime: dto.period.endTime,
      granularity: dto.period.granularity as Forecast['period']['granularity'],
    },
    city,
    cityName: city?.name,
  };
}

/** Air-Quality-Service écrit PM2_5 ; le front affiche PM2.5. */
export function normalizePollutantType(type: string): string {
  const t = (type ?? '').trim();
  return t.toUpperCase() === 'PM2_5' || t.toUpperCase() === 'PM25' ? 'PM2.5' : t;
}

export function aqiCategoryLabel(aqi: number): string {
  if (aqi <= 50) return 'Bon';
  if (aqi <= 100) return 'Modéré';
  if (aqi <= 150) return 'Mauvais pour les groupes sensibles';
  if (aqi <= 200) return 'Mauvais';
  if (aqi <= 300) return 'Très mauvais';
  return 'Dangereux';
}

export function aqiHealthAdvice(aqi: number): string {
  if (aqi <= 50) return 'Qualité de l’air satisfaisante : aucune précaution particulière.';
  if (aqi <= 100) return 'Acceptable. Les personnes très sensibles peuvent limiter les efforts prolongés en plein air.';
  if (aqi <= 150) return 'Les personnes sensibles (asthme, enfants, seniors) devraient limiter les efforts en extérieur.';
  if (aqi <= 200) return 'Réduisez les activités physiques intenses en extérieur.';
  if (aqi <= 300) return 'Évitez les efforts en extérieur ; les personnes sensibles doivent rester à l’intérieur.';
  return 'Restez à l’intérieur et évitez toute activité physique en extérieur.';
}

export function mapAirQuality(dto: AirQualityObservationDto, city?: City): AirQualityObservation {
  const aqi = dto.airQualityIndex?.aqiValue ?? 0;
  const pollutants: Pollutant[] = (dto.pollutants ?? []).map((p) => ({
    type: normalizePollutantType(p.type),
    value: p.value,
    unit: p.unit ?? 'µg/m³',
  }));
  return {
    id: dto.id,
    cityId: dto.cityId,
    // Air-Quality renvoie une heure UTC sans fuseau (LocalDateTime)
    observedAt: /Z|[+-]\d{2}:\d{2}$/.test(dto.observedAt) ? dto.observedAt : `${dto.observedAt}Z`,
    aqi,
    aqiCategory: dto.airQualityIndex?.category ?? aqiCategoryLabel(aqi),
    healthAdvice: aqiHealthAdvice(aqi),
    pollutants,
    source: dto.source ?? undefined,
    pollenLevel: dto.pollenLevel ?? null,
    dominantPollutant: dto.airQualityIndex?.dominantPollutant ?? null,
    city,
    cityName: dto.cityName ?? city?.name,
  };
}

/** Erreur HTTP 404 « métier » homogène avec celles du backend ({status, error}). */
export function notFoundError(message: string): never {
  throw Object.assign(new Error(message), {
    status: 404,
    error: { status: 404, error: message, message },
  });
}
