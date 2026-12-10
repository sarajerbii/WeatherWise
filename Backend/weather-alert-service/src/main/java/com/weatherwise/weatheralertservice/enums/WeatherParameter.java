package com.weatherwise.weatheralertservice.enums;

public enum WeatherParameter {
    TEMPERATURE,
    WIND_SPEED,
    PRECIPITATION,
    HUMIDITY,
    AIR_QUALITY_INDEX,
    PM25,
    PM10,
    O3,
    NO2,
    SO2,
    CO;

    public boolean isAirQuality() {
        return switch (this) {
            case AIR_QUALITY_INDEX, PM25, PM10, O3, NO2, SO2, CO -> true;
            default -> false;
        };
    }
}
