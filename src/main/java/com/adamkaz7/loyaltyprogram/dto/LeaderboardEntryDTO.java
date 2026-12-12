package com.adamkaz7.loyaltyprogram.dto;

public record LeaderboardEntryDTO(
        Integer position,
        Long userId,
        String firstName,
        String lastName,
        Integer points
) {
}
