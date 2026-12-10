package com.adamkaz7.loyaltyprogram.dto;

public record PointsBalanceDTO(
        Long programId,
        String programName,
        Integer points
) {
}
