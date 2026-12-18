package com.careerportal.app.dto;

import com.careerportal.app.model.UserNotification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String type,
        String title,
        String body,
        String payloadJson,
        Instant createdAt,
        Instant readAt,
        boolean unread
) {
    public static NotificationResponse from(UserNotification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getBody(),
                notification.getPayloadJson(),
                notification.getCreatedAt(),
                notification.getReadAt(),
                notification.getReadAt() == null
        );
    }
}
