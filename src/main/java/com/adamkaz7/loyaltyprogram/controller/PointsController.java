package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.model.TransactionType;
import com.adamkaz7.loyaltyprogram.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Points", description = "Points Transactions")
@RestController
@RequestMapping("/users/{userId}/points")
@RequiredArgsConstructor
public class PointsController {
    private final PointsService pointsService;

    @Operation(summary = "Get balance")
    @ApiResponse(responseCode = "200", description = "Balance")
    @GetMapping
    public PointsSummaryDTO getBalance(@PathVariable Long userId) {
        return pointsService.getBalance(userId);
    }

    @Operation(summary = "Get points history")
    @ApiResponse(responseCode = "200", description = "Balance history")
    @GetMapping("/history")
    public Page<PointsTransactionDTO> getHistory(
            @PathVariable Long userId,
            Long programId,
            TransactionType type,
            Pageable pageable
    ) {
        return pointsService.getHistory(userId, programId, type, pageable);
    }
}
