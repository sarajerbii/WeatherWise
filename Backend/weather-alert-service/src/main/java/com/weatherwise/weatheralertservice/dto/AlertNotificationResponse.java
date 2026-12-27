package com.weatherwise.weatheralertservice.dto;

import com.weatherwise.weatheralertservice.enums.DeliveryStatus;
import com.weatherwise.weatheralertservice.enums.NotificationChannel;
import com.weatherwise.weatheralertservice.model.AlertNotification;

import java.time.LocalDateTime;

public record AlertNotificationResponse(
        Long id,
        Long alertId,
        NotificationChannel channel,
        String recipient,
        DeliveryStatus status,
        Integer attempts,
        String errorMessage,
        LocalDateTime sentAt,
        LocalDateTime createdAt
) {
    public static AlertNotificationResponse from(AlertNotification n) {
        return new AlertNotificationResponse(n.getId(), n.getAlert().getId(), n.getChannel(),
                n.getRecipient(), n.getStatus(), n.getAttempts(), n.getErrorMessage(),
                n.getSentAt(), n.getCreatedAt());
    }
}
