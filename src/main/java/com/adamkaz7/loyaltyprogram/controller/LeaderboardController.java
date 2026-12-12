package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.LeaderboardEntryDTO;
import com.adamkaz7.loyaltyprogram.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Leaderboard", description = "Users ranking by points")
@RestController
@RequiredArgsConstructor
public class LeaderboardController {
    private final LeaderboardService leaderboardService;

    @Operation(summary = "Get program leaderboard")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Program leaderboard"),
            @ApiResponse(responseCode = "400", description = "Invalid data",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Program not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/programs/{programId}/leaderboard")
    public List<LeaderboardEntryDTO> getProgramLeaderboard(
            @PathVariable Long programId,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int top
    ) {
        return leaderboardService.getProgramLeaderboard(programId, top);
    }

    @Operation(summary = "Get global leaderboard")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Global leaderboard"),
            @ApiResponse(responseCode = "400", description = "Invalid data",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/leaderboard")
    public List<LeaderboardEntryDTO> getGlobalLeaderboard(@RequestParam(defaultValue = "10") @Min(1) @Max(100) int top) {
        return leaderboardService.getGlobalLeaderboard(top);
    }
}
