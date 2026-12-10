package com.adamkaz7.loyaltyprogram.dto;

import com.adamkaz7.loyaltyprogram.model.TransactionType;

import java.time.LocalDateTime;

public record PointsTransactionDTO(
        Long id,
        Long programId,
        Long userId,
        TransactionType type,
        Integer points,
        String description,
        LocalDateTime createdAt,
        Integer balanceAfter,
        Long earningRuleId,
        Long rewardId
) {
}
