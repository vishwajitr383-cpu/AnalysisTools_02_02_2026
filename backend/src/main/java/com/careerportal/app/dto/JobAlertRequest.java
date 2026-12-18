package com.careerportal.app.dto;

import com.careerportal.app.model.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record JobAlertRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String keywords,
        @Size(max = 160) String location,
        WorkMode workMode,
        @DecimalMin("0.0") BigDecimal minSalaryLpa
) {
}
