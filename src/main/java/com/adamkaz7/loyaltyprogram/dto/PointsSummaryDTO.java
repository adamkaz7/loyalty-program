package com.adamkaz7.loyaltyprogram.dto;

import java.util.List;

public record PointsSummaryDTO(
        Integer total,
        List<PointsBalanceDTO> programs
) {
}
