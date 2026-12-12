package com.adamkaz7.loyaltyprogram.dto;

import jakarta.validation.constraints.NotNull;

public record RedeemRequestDTO(
        @NotNull Long rewardId
) {
}
