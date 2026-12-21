import {
  ActivityType,
  AlertStatus,
  ComparisonOperator,
  DeliveryStatus,
  Language,
  NotificationChannel,
  RecommendationCategory,
  RiskLevel,
  Role,
  Severity,
  TripStatus,
  WeatherParameter,
} from '../../models/enums';

const L = (lang: Language, fr: string, en: string, ar: string): string =>
  lang === Language.EN ? en : lang === Language.AR ? ar : fr;

export function formatWeatherParameter(param: WeatherParameter | string, lang: Language = Language.FR): string {
  switch (param) {
    case WeatherParameter.TEMPERATURE:
      return L(lang, 'Température (°C)', 'Temperature (°C)', 'درجة الحرارة (°C)');
    case WeatherParameter.WIND_SPEED:
      return L(lang, 'Vitesse du vent (km/h)', 'Wind speed (km/h)', 'سرعة الرياح (km/h)');
    case WeatherParameter.PRECIPITATION:
      return L(lang, 'Probabilité de pluie (%)', 'Rain probability (%)', 'احتمال المطر (%)');
    case WeatherParameter.HUMIDITY:
      return L(lang, 'Humidité (%)', 'Humidity (%)', 'الرطوبة (%)');
    case WeatherParameter.AIR_QUALITY_INDEX:
      return L(lang, 'Indice qualité de l’air (IQA)', 'Air Quality Index (AQI)', 'مؤشر جودة الهواء (AQI)');
    case WeatherParameter.PM25:
      return L(lang, 'Particules fines PM2,5 (µg/m³)', 'Fine particles PM2.5 (µg/m³)', 'الجسيمات الدقيقة PM2.5 (µg/m³)');
    case WeatherParameter.PM10:
      return L(lang, 'Particules PM10 (µg/m³)', 'Particles PM10 (µg/m³)', 'الجسيمات PM10 (µg/m³)');
    case WeatherParameter.O3:
      return L(lang, 'Ozone O₃ (µg/m³)', 'Ozone O₃ (µg/m³)', 'الأوزون O₃ (µg/m³)');
    case WeatherParameter.NO2:
      return L(lang, 'Dioxyde d’azote NO₂ (µg/m³)', 'Nitrogen dioxide NO₂ (µg/m³)', 'ثاني أكسيد النيتروجين NO₂ (µg/m³)');
    case WeatherParameter.SO2:
      return L(lang, 'Dioxyde de soufre SO₂ (µg/m³)', 'Sulfur dioxide SO₂ (µg/m³)', 'ثاني أكسيد الكبريت SO₂ (µg/m³)');
    case WeatherParameter.CO:
      return L(lang, 'Monoxyde de carbone CO (µg/m³)', 'Carbon monoxide CO (µg/m³)', 'أول أكسيد الكربون CO (µg/m³)');
    default:
      return param;
  }
}

export function formatComparisonOperator(op: ComparisonOperator | string, lang: Language = Language.FR): string {
  switch (op) {
    case ComparisonOperator.GREATER_THAN:
      return L(lang, 'Supérieur à (>)', 'Greater than (>)', 'أكبر من (>)');
    case ComparisonOperator.GREATER_OR_EQUAL:
      return L(lang, 'Supérieur ou égal à (≥)', 'Greater or equal (≥)', 'أكبر أو يساوي (≥)');
    case ComparisonOperator.LESS_THAN:
      return L(lang, 'Inférieur à (<)', 'Less than (<)', 'أصغر من (<)');
    case ComparisonOperator.LESS_OR_EQUAL:
      return L(lang, 'Inférieur ou égal à (≤)', 'Less or equal (≤)', 'أصغر أو يساوي (≤)');
    default:
      return op;
  }
}

export function formatOperatorSymbol(op: ComparisonOperator | string): string {
  switch (op) {
    case ComparisonOperator.GREATER_THAN:
      return '>';
    case ComparisonOperator.GREATER_OR_EQUAL:
      return '≥';
    case ComparisonOperator.LESS_THAN:
      return '<';
    case ComparisonOperator.LESS_OR_EQUAL:
      return '≤';
    default:
      return op;
  }
}

export function formatSeverity(sev: Severity | string, lang: Language = Language.FR): string {
  switch (sev) {
    case Severity.INFO:
      return L(lang, 'Information', 'Info', 'معلومة');
    case Severity.WARNING:
      return L(lang, 'Vigilance', 'Warning', 'تنبيه');
    case Severity.CRITICAL:
      return L(lang, 'Critique', 'Critical', 'حرج');
    default:
      return sev;
  }
}

export function formatAlertStatus(status: AlertStatus | string, lang: Language = Language.FR): string {
  switch (status) {
    case AlertStatus.ACTIVE:
      return L(lang, 'Nouvelle · Active', 'New · Active', 'جديد · نشط');
    case AlertStatus.RESOLVED:
      return L(lang, 'Traitée · Résolue', 'Handled · Resolved', 'معالج · محلول');
    case AlertStatus.EXPIRED:
      return L(lang, 'Expirée', 'Expired', 'منتهي الصلاحية');
    default:
      return status;
  }
}

export function formatDeliveryStatus(status: DeliveryStatus | string, lang: Language = Language.FR): string {
  switch (status) {
    case DeliveryStatus.PENDING:
      return L(lang, 'En cours d’envoi', 'Sending', 'قيد الإرسال');
    case DeliveryStatus.SENT:
      return L(lang, 'Envoyée', 'Sent', 'مرسل');
    case DeliveryStatus.FAILED:
      return L(lang, 'Échec d’envoi', 'Delivery failed', 'فشل الإرسال');
    default:
      return status;
  }
}

export function formatNotificationChannel(channel: NotificationChannel | string, lang: Language = Language.FR): string {
  switch (channel) {
    case NotificationChannel.EMAIL:
      return L(lang, 'Courrier électronique', 'Email', 'البريد الإلكتروني');
    case NotificationChannel.SMS:
      return L(lang, 'Message SMS', 'SMS message', 'رسالة SMS');
    case NotificationChannel.PUSH:
      return L(lang, 'Notification mobile', 'Mobile push', 'إشعار الهاتف');
    default:
      return channel;
  }
}

export function formatRecommendationCategory(category: RecommendationCategory | string, lang: Language = Language.FR): string {
  switch (category) {
    case RecommendationCategory.CLOTHING:
      return L(lang, 'Tenue vestimentaire', 'Clothing', 'الملابس المناسبة');
    case RecommendationCategory.UMBRELLA:
      return L(lang, 'Protection pluie', 'Rain protection', 'الحماية من المطر');
    case RecommendationCategory.ACTIVITY:
      return L(lang, 'Activité extérieure', 'Outdoor activity', 'الأنشطة الخارجية');
    case RecommendationCategory.HEALTH:
      return L(lang, 'Santé & bien-être', 'Health & wellness', 'الصحة والعافية');
    default:
      return category;
  }
}

export function formatTripStatus(status: TripStatus | string, lang: Language = Language.FR): string {
  switch (status) {
    case TripStatus.PLANNED:
      return L(lang, 'Planifié', 'Planned', 'مخططة');
    case TripStatus.ONGOING:
      return L(lang, 'En cours', 'Ongoing', 'جارية');
    case TripStatus.COMPLETED:
      return L(lang, 'Terminé', 'Completed', 'مكتملة');
    case TripStatus.CANCELLED:
      return L(lang, 'Annulé', 'Cancelled', 'ملغاة');
    default:
      return status;
  }
}

export function formatRiskLevel(level?: RiskLevel | string, lang: Language = Language.FR): string {
  switch (level) {
    case RiskLevel.LOW:
      return L(lang, 'Faible', 'Low', 'منخفض');
    case RiskLevel.MODERATE:
      return L(lang, 'Modéré', 'Moderate', 'متوسط');
    case RiskLevel.HIGH:
      return L(lang, 'Élevé', 'High', 'مرتفع');
    default:
      return '—';
  }
}

export function formatActivityType(activity: ActivityType | string, lang: Language = Language.FR): string {
  switch (activity) {
    case ActivityType.ALL:
      return L(lang, 'Toutes les activités', 'All activities', 'جميع الأنشطة');
    case ActivityType.WALK:
      return L(lang, 'Promenade en ville', 'City walk', 'نزهة في المدينة');
    case ActivityType.OUTDOOR_SPORT:
      return L(lang, 'Sport en extérieur', 'Outdoor sport', 'رياضة في الهواء الطلق');
    case ActivityType.COMMUTE:
      return L(lang, 'Trajet quotidien', 'Daily commute', 'التنقل اليومي');
    case ActivityType.TRAVEL:
      return L(lang, 'Voyage & excursion', 'Travel & excursion', 'السفر والرحلات');
    default:
      return activity;
  }
}

export function formatRoleLabel(role: Role | string, lang: Language = Language.FR): string {
  switch (role) {
    case Role.ADMIN:
      return L(lang, 'Administrateur', 'Administrator', 'مسؤول');
    case Role.USER:
      return L(lang, 'Utilisateur', 'User', 'مستخدم');
    default:
      return role;
  }
}

export function formatPollutantLabel(type: string, lang: Language = Language.FR): string {
  switch (type) {
    case 'PM2.5':
    case 'PM25':
      return L(lang, 'Particules fines PM2,5', 'Fine particles PM2.5', 'الجسيمات الدقيقة PM2.5');
    case 'PM10':
      return L(lang, 'Particules PM10', 'Particles PM10', 'الجسيمات PM10');
    case 'O3':
      return L(lang, 'Ozone (O₃)', 'Ozone (O₃)', 'الأوزون (O₃)');
    case 'NO2':
      return L(lang, 'Dioxyde d’azote (NO₂)', 'Nitrogen dioxide (NO₂)', 'ثاني أكسيد النيتروجين (NO₂)');
    case 'SO2':
      return L(lang, 'Dioxyde de soufre (SO₂)', 'Sulfur dioxide (SO₂)', 'ثاني أكسيد الكبريت (SO₂)');
    case 'CO':
      return L(lang, 'Monoxyde de carbone (CO)', 'Carbon monoxide (CO)', 'أول أكسيد الكربون (CO)');
    default:
      return type;
  }
}

export function resolveAqiDescription(
  aqi: number,
  lang: Language = Language.FR
): {
  label: string;
  tone: 'emerald' | 'sky' | 'amber' | 'orange' | 'rose';
} {
  if (aqi <= 25) return { label: L(lang, 'Excellente', 'Excellent', 'ممتازة'), tone: 'emerald' };
  if (aqi <= 50) return { label: L(lang, 'Bonne', 'Good', 'جيدة'), tone: 'sky' };
  if (aqi <= 75) return { label: L(lang, 'Modérée', 'Moderate', 'متوسطة'), tone: 'amber' };
  if (aqi <= 100) return { label: L(lang, 'Dégradée', 'Poor', 'متدهورة'), tone: 'orange' };
  return { label: L(lang, 'Mauvaise', 'Very poor', 'سيئة'), tone: 'rose' };
}
