import { City } from './city.model';
import {
  ComparisonOperator,
  RecommendationCategory,
  RiskLevel,
  WeatherParameter,
} from './enums';

export interface RecommendationRule {
  id: number;
  name: string;
  parameter: WeatherParameter;
  operator: ComparisonOperator;
  threshold: number;
  category: RecommendationCategory;
  message: string;
  active: boolean;
}

export interface RecommendationRuleRequest {
  name: string;
  parameter: WeatherParameter;
  operator: ComparisonOperator;
  threshold: number;
  category: RecommendationCategory;
  message: string;
  active: boolean;
}

export interface Recommendation {
  id?: number;
  generatedAt: string; // LocalDateTime ISO-8601
  category: RecommendationCategory;
  message: string;
  comfortIndex: number;
  riskLevel: RiskLevel;
  city?: City;
  cityName?: string;
}

export interface WeatherMetricsInput {
  temperature: number;
  humidity: number;
  windSpeed: number;
  precipitationProbability?: number;
  precipitationAmount?: number;
}

export interface ComfortIndexResponse {
  comfortIndex: number; // Température ressentie / indice calculé
  label?: string;
}

/** Réponse de POST /api/insights/analyze */
export interface AnalyzeResponse extends ComfortIndexResponse, RiskAssessmentResponse {
  recommendations: Recommendation[];
}

export interface RiskAssessmentResponse {
  riskLevel: RiskLevel;
  reasons?: string[];
}
