package com.adamkaz7.loyaltyprogram.dto;

import com.adamkaz7.loyaltyprogram.model.EarningEventType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CampaignDTO(
        Long id,
        @NotBlank String name,
        String description,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @DecimalMin("1.0") Double multiplier,
        @Min(0) Integer extraPoints,
        EarningEventType eventType,
        Long programId
) {
    public CampaignDTO {
        if (multiplier == null) multiplier = 1.0;
        if (extraPoints == null) extraPoints = 0;
    }
}
