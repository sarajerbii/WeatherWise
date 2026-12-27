package com.weatherwise.airquality.event;

/**
 * Événement PUBLIÉ à chaque nouvelle mesure, consommé par le Trip-Planner-Service.
 * Routing key : air.quality.updated  (exchange : weatherwise.environment.exchange)
 * À ne pas confondre avec AirQualityEvent (airquality.degraded), destiné au Weather-Alert-Service.
 */
public record AirQualityUpdatedEvent(
        String eventType,
        String city,
        Integer aqi,
        String category,
        String riskLevel,
        String timestamp
) {
    public static final String EVENT_TYPE = "AirQualityUpdated";
    private static final int AQI_MAX = 500;   // au-delà, Trip-Planner refuse le message

    public static AirQualityUpdatedEvent of(String city, int aqi, String category, String timestamp) {
        return new AirQualityUpdatedEvent(EVENT_TYPE, city, Math.min(aqi, AQI_MAX), category,
                riskLevel(aqi), timestamp);
    }

    /** Mêmes seuils que le Weather-Insights-Service. */
    private static String riskLevel(int aqi) {
        if (aqi <= 100) {
            return "LOW";
        }
        return aqi <= 150 ? "MODERATE" : "HIGH";
    }
}
