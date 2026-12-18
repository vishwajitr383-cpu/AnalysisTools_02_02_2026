package com.careerportal.app.dto;

import java.util.UUID;

public record ApplyRequest(UUID resumeId, UUID analysisId) {
}
