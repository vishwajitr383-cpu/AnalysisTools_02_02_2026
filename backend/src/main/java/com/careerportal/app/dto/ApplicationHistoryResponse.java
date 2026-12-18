package com.careerportal.app.dto;

import com.careerportal.app.model.ApplicationStatusHistory;

import java.time.Instant;
import java.util.UUID;

public record ApplicationHistoryResponse(
        UUID id,
        String actorName,
        String previousStatus,
        String newStatus,
        String note,
        Instant changedAt
) {
    public static ApplicationHistoryResponse from(ApplicationStatusHistory history) {
        return new ApplicationHistoryResponse(
                history.getId(),
                history.getActor() == null ? null : history.getActor().getFullName(),
                history.getPreviousStatus(),
                history.getNewStatus(),
                history.getNote(),
                history.getChangedAt()
        );
    }
}
