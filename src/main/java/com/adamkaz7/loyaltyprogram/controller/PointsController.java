package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.EarnPointsRequestDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.dto.RedeemRequestDTO;
import com.adamkaz7.loyaltyprogram.model.TransactionType;
import com.adamkaz7.loyaltyprogram.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Points", description = "Points Transactions")
@RestController
@RequestMapping("/users/{userId}/points")
@RequiredArgsConstructor
public class PointsController {
    private final PointsService pointsService;

    @Operation(summary = "Get balance")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Balance"),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public PointsSummaryDTO getBalance(@PathVariable Long userId) {
        return pointsService.getBalance(userId);
    }

    @Operation(summary = "Get points history")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Points history"),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "400", description = "Invalid filter parameter",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/history")
    public Page<PointsTransactionDTO> getHistory(
            @PathVariable Long userId,
            Long programId,
            TransactionType type,
            Pageable pageable
    ) {
        return pointsService.getHistory(userId, programId, type, pageable);
    }

    @Operation(summary = "Earn points")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Points earned"),
            @ApiResponse(responseCode = "400", description = "Invalid request, no earning rule for event or membership not resolved",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Program expired or earning rule not active",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/earn")
    public PointsTransactionDTO earnPoints(@PathVariable Long userId, @Valid @RequestBody EarnPointsRequestDTO request) {
        return pointsService.earnPoints(userId, request);
    }

    @Operation(summary = "Redeem reward")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reward redeemed"),
            @ApiResponse(responseCode = "400", description = "Invalid request or insufficient points",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "User is not a member of reward's program",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "User or reward not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Program expired or reward not available",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/redeem")
    public PointsTransactionDTO redeemReward(@PathVariable Long userId, @Valid @RequestBody RedeemRequestDTO request) {
        return pointsService.redeemReward(userId, request);
    }
}
