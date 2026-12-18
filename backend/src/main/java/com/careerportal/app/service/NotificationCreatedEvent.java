package com.careerportal.app.service;

import java.util.UUID;

public record NotificationCreatedEvent(
        UUID userId,
        String email,
        String title,
        String body
) {
}
