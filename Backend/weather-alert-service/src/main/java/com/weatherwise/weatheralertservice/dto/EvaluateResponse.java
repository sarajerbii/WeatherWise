package com.weatherwise.weatheralertservice.dto;

import java.util.List;

public record EvaluateResponse(
        int rulesChecked,
        List<WeatherAlertResponse> triggeredAlerts,
        int skippedAlreadyActive
) {}
