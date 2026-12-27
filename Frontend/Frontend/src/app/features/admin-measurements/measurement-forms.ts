import { AirQualityObservationDto, ForecastDto, WeatherObservationDto } from '../../core/api/api-dto';
import { MeasurementDto, MeasurementKind } from '../../services/measurements.service';

export interface FieldDef {
  key: string;
  label: string;
  type: 'number' | 'datetime' | 'select';
  required?: boolean;
  min?: number;
  max?: number;
  step?: number;
  options?: string[];
}

export interface MeasurementRow {
  id: string;
  date: string;
  cells: string[];
  source: MeasurementDto;
}

export type FormValue = Record<string, string | number | null>;

/** Descriptions connues de l'application : elles choisissent aussi l'ambiance affichée. */
const SKY = [
  'Ciel dégagé', 'Partiellement nuageux', 'Brouillard', 'Bruine', 'Pluie',
  'Averses', 'Neige', 'Averses de neige', 'Orage',
];

/** Polluants d'Air-Quality avec la valeur de référence du service (sert à trouver le polluant dominant). */
const POLLUTANTS = [
  { type: 'PM2_5', label: 'PM2.5 (µg/m³)', reference: 15 },
  { type: 'PM10', label: 'PM10 (µg/m³)', reference: 45 },
  { type: 'O3', label: 'O₃ (µg/m³)', reference: 100 },
  { type: 'NO2', label: 'NO₂ (µg/m³)', reference: 25 },
  { type: 'SO2', label: 'SO₂ (µg/m³)', reference: 40 },
  { type: 'CO', label: 'CO (µg/m³)', reference: 4000 },
];

/** Champs des formulaires, avec les mêmes limites que les services. */
export const FIELDS: Record<MeasurementKind, FieldDef[]> = {
  observations: [
    { key: 'observedAt', label: 'Date de la mesure', type: 'datetime', required: true },
    { key: 'description', label: 'Ciel', type: 'select', options: SKY },
    { key: 'temperature', label: 'Température (°C)', type: 'number', required: true, min: -90, max: 60, step: 0.1 },
    { key: 'humidity', label: 'Humidité (%)', type: 'number', required: true, min: 0, max: 100, step: 1 },
    { key: 'pressure', label: 'Pression (hPa)', type: 'number', required: true, min: 1, step: 0.1 },
    { key: 'windSpeed', label: 'Vent (km/h)', type: 'number', required: true, min: 0, step: 0.1 },
    { key: 'windDirection', label: 'Direction du vent (°)', type: 'number', min: 0, max: 360, step: 1 },
  ],
  forecasts: [
    { key: 'startTime', label: 'Début', type: 'datetime', required: true },
    { key: 'endTime', label: 'Fin', type: 'datetime', required: true },
    { key: 'temperatureMin', label: 'Température min (°C)', type: 'number', required: true, step: 0.1 },
    { key: 'temperatureMax', label: 'Température max (°C)', type: 'number', required: true, step: 0.1 },
    { key: 'precipitationProbability', label: 'Probabilité pluie (%)', type: 'number', min: 0, max: 100, step: 1 },
    { key: 'precipitationAmount', label: 'Pluie (mm)', type: 'number', min: 0, step: 0.1 },
    { key: 'windSpeed', label: 'Vent (km/h)', type: 'number', min: 0, step: 0.1 },
    { key: 'condition', label: 'Ciel', type: 'select', options: SKY },
  ],
  air: [
    { key: 'observedAt', label: 'Date de la mesure', type: 'datetime', required: true },
    { key: 'aqiValue', label: 'Indice de qualité (IQA)', type: 'number', required: true, min: 0, max: 500, step: 1 },
    ...POLLUTANTS.map((p): FieldDef => ({
      key: p.type, label: p.label, type: 'number', required: p.type === 'PM2_5', min: 0, step: 0.1,
    })),
  ],
};

export const COLUMNS: Record<MeasurementKind, string[]> = {
  observations: ['Température (°C)', 'Humidité (%)', 'Vent (km/h)', 'Ciel'],
  forecasts: ['Min / Max', 'Pluie (%)', 'Vent (km/h)', 'Ciel'],
  air: ['IQA', 'Qualité', 'PM2.5 (µg/m³)', 'PM10 (µg/m³)'],
};

/** Air-Quality enregistre une heure UTC sans fuseau. */
const airInstant = (value: string) => (/Z|[+-]\d{2}:\d{2}$/.test(value) ? value : `${value}Z`);

/** Instant du service -> valeur d'un champ datetime-local (heure locale, à la minute). */
export function toLocalInput(iso: string): string {
  const d = new Date(iso);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

/** L'heure d'origine garde ses secondes si l'administrateur n'a pas changé la date. */
function toInstant(input: string, original?: string): string {
  return original && toLocalInput(original) === input ? original : new Date(input).toISOString();
}

export function toRow(kind: MeasurementKind, dto: MeasurementDto): MeasurementRow {
  const text = (v: unknown) => (v === null || v === undefined || v === '' ? '—' : String(v));
  if (kind === 'observations') {
    const o = dto as WeatherObservationDto;
    return { id: o.id, date: o.observedAt, source: dto, cells: [o.temperature, o.humidity, o.windSpeed, o.description].map(text) };
  }
  if (kind === 'forecasts') {
    const f = dto as ForecastDto;
    return {
      id: f.id, date: f.period.startTime, source: dto,
      cells: [`${f.temperatureMin} / ${f.temperatureMax}`, f.precipitationProbability, f.windSpeed, f.condition].map(text),
    };
  }
  const a = dto as AirQualityObservationDto;
  const pollutant = (type: string) => a.pollutants?.find((p) => p.type === type)?.value;
  const aqi = a.airQualityIndex?.aqiValue;
  return {
    id: a.id, date: airInstant(a.observedAt), source: dto,
    cells: [aqi, aqi == null ? null : aqiCategory(aqi), pollutant('PM2_5'), pollutant('PM10')].map(text),
  };
}

/** Mesure existante -> valeurs du formulaire. */
export function toForm(kind: MeasurementKind, dto: MeasurementDto): FormValue {
  if (kind === 'forecasts') {
    const f = dto as ForecastDto;
    return { ...pick(kind, f), startTime: toLocalInput(f.period.startTime), endTime: toLocalInput(f.period.endTime) };
  }
  if (kind === 'observations') {
    const o = dto as WeatherObservationDto;
    return { ...pick(kind, o), observedAt: toLocalInput(o.observedAt) };
  }
  const a = dto as AirQualityObservationDto;
  return {
    observedAt: toLocalInput(airInstant(a.observedAt)),
    aqiValue: a.airQualityIndex?.aqiValue ?? null,
    ...Object.fromEntries(POLLUTANTS.map(({ type }) => [type, a.pollutants?.find((p) => p.type === type)?.value ?? null])),
  };
}

/** Formulaire -> corps JSON attendu par le service. `existing` est la mesure modifiée. */
export function toBody(
  kind: MeasurementKind,
  v: FormValue,
  city: { id: number; name: string },
  granularity: 'HOURLY' | 'DAILY',
  existing?: MeasurementDto
): object {
  if (kind === 'observations') {
    const old = existing as WeatherObservationDto | undefined;
    return { ...v, cityId: city.id, observedAt: toInstant(String(v['observedAt']), old?.observedAt) };
  }
  if (kind === 'forecasts') {
    const old = existing as ForecastDto | undefined;
    const { startTime, endTime, ...values } = v;
    return {
      ...values,
      cityId: city.id,
      period: {
        startTime: toInstant(String(startTime), old?.period.startTime),
        endTime: toInstant(String(endTime), old?.period.endTime),
        granularity: old?.period.granularity ?? granularity,
      },
    };
  }
  const old = existing as AirQualityObservationDto | undefined;
  const filled = POLLUTANTS.filter((p) => v[p.type] !== null && v[p.type] !== '').map((p) => ({ ...p, value: Number(v[p.type]) }));
  const dominant = filled.reduce<(typeof filled)[number] | null>(
    (max, p) => (p.value > 0 && (!max || p.value / p.reference > max.value / max.reference) ? p : max), null);
  const others = (old?.pollutants ?? []).filter((p) => !POLLUTANTS.some((known) => known.type === p.type));
  return {
    cityId: city.id,
    cityName: old?.cityName ?? city.name,
    observedAt: toInstant(String(v['observedAt']), old && airInstant(old.observedAt)).replace(/Z$/, ''),
    source: old?.source ?? 'Saisie manuelle',
    pollenLevel: old?.pollenLevel ?? null,
    pollutants: [...filled.map((p) => ({ type: p.type, value: p.value, unit: 'µg/m³' })), ...others],
    airQualityIndex: {
      aqiValue: v['aqiValue'],
      category: aqiCategory(Number(v['aqiValue'])),
      dominantPollutant: dominant?.type ?? null,
    },
  };
}

function pick(kind: MeasurementKind, dto: object): FormValue {
  const source = dto as Record<string, string | number | null>;
  return Object.fromEntries(FIELDS[kind].map(({ key }) => [key, source[key] ?? null]));
}

/** Mêmes seuils que Air-Quality-Service. */
function aqiCategory(aqi: number): string {
  if (aqi <= 50) return 'GOOD';
  if (aqi <= 100) return 'MODERATE';
  if (aqi <= 150) return 'UNHEALTHY_SENSITIVE';
  if (aqi <= 200) return 'UNHEALTHY';
  if (aqi <= 300) return 'VERY_UNHEALTHY';
  return 'HAZARDOUS';
}
