package com.adamkaz7.loyaltyprogram.dto;

import com.adamkaz7.loyaltyprogram.model.EarningEventType;
import jakarta.validation.constraints.NotNull;

public record EarnPointsRequestDTO(
        @NotNull EarningEventType eventType,
        Long programId,
        String description
) {
}
