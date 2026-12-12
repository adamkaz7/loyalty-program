package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.EarnPointsRequestDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsBalanceDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.dto.RedeemRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.ForbiddenException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.PointsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.TransactionType.EARN;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PointsController.class)
public class PointsControllerTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final Long TRANSACTION_ID = 100L;
    private static final Long REWARD_ID = 15L;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PointsService pointsService;
    private PointsSummaryDTO summaryDTO;
    private PointsTransactionDTO transactionDTO;
    private EarnPointsRequestDTO earnRequest;
    private RedeemRequestDTO redeemRequest;
    @Autowired
    private JsonMapper jsonMapper;

    @BeforeEach
    void setUp() {
        summaryDTO = new PointsSummaryDTO(
                100,
                List.of(new PointsBalanceDTO(
                        PROGRAM_ID,
                        "Gold",
                        100
                ))
        );
        transactionDTO = new PointsTransactionDTO(
                TRANSACTION_ID,
                PROGRAM_ID,
                USER_ID,
                EARN,
                50,
                "Purchase",
                LocalDateTime.of(2026, 1, 1, 10, 0),
                150,
                null,
                null
        );
        earnRequest = new EarnPointsRequestDTO(
                PURCHASE,
                PROGRAM_ID,
                "Order 123"
        );
        redeemRequest = new RedeemRequestDTO(
                REWARD_ID
        );
    }

    @Test
    void getBalance_UserExists_ReturnsOk() throws Exception {
        // given
        when(pointsService.getBalance(USER_ID)).thenReturn(summaryDTO);
        // when & then
        mockMvc.perform(get("/users/{userId}/points", USER_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.total").value(100),
                        jsonPath("$.programs.length()").value(1),
                        jsonPath("$.programs[0].programName").value("Gold")
                );
        verify(pointsService).getBalance(USER_ID);
    }

    @Test
    void getHistory_NoFilters_ReturnsOk() throws Exception {
        // given
        when(pointsService.getHistory(eq(USER_ID), isNull(), isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(transactionDTO)));
        // when & then
        mockMvc.perform(get("/users/{userId}/points/history", USER_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].type").value("EARN")
                );
        verify(pointsService).getHistory(eq(USER_ID), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void getHistory_FiltersGiven_ReturnsOk() throws Exception {
        // given
        when(pointsService.getHistory(eq(USER_ID), eq(PROGRAM_ID), eq(EARN), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(transactionDTO)));
        // when & then
        mockMvc.perform(get("/users/{userId}/points/history", USER_ID)
                        .param("programId", "10")
                        .param("type", "EARN"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content[0].points").value(50)
                );
        verify(pointsService).getHistory(eq(USER_ID), eq(PROGRAM_ID), eq(EARN), any(Pageable.class));
    }

    @Test
    void earnPoints_ValidRequest_ReturnsOk() throws Exception {
        // given
        when(pointsService.earnPoints(USER_ID, earnRequest)).thenReturn(transactionDTO);
        // when & then
        mockMvc.perform(post("/users/{userId}/points/earn", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(earnRequest))
                )
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.points").value(50),
                        jsonPath("$.type").value("EARN")
                );
        verify(pointsService).earnPoints(USER_ID, earnRequest);
    }

    @Test
    void earnPoints_NoEventType_ReturnsBadRequest() throws Exception {
        // given
        EarnPointsRequestDTO invalidRequest = new EarnPointsRequestDTO(
                null,
                PROGRAM_ID,
                "Order 123"
        );
        // when & then
        mockMvc.perform(post("/users/{userId}/points/earn", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidRequest))
                )
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.errors.eventType").exists()
                );
        verify(pointsService, never()).earnPoints(any(), any());
    }

    @Test
    void earnPoints_RuleInactive_ReturnsConflict() throws Exception {
        // given
        when(pointsService.earnPoints(USER_ID, earnRequest)).thenThrow(new ConflictException("Rule Purchase is not active"));
        // when & then
        mockMvc.perform(post("/users/{userId}/points/earn", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(earnRequest))
                )
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("Rule Purchase is not active")
                );
        verify(pointsService).earnPoints(USER_ID, earnRequest);
    }

    @Test
    void getBalance_UserDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(pointsService.getBalance(USER_ID)).thenThrow(new NotFoundException("User 1 not found"));
        // when & then
        mockMvc.perform(get("/users/{userId}/points", USER_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("User 1 not found")
                );
        verify(pointsService).getBalance(USER_ID);
    }

    @Test
    void getHistory_InvalidType_ReturnsBadRequest() throws Exception {
        // when & then
        mockMvc.perform(get("/users/{userId}/points/history", USER_ID)
                        .param("type", "BONUS"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.detail").value("Invalid value for parameter type")
                );
        verify(pointsService, never()).getHistory(any(), any(), any(), any());
    }

    @Test
    void redeemReward_ValidRequest_ReturnsOk() throws Exception {
        // given
        when(pointsService.redeemReward(USER_ID, redeemRequest)).thenReturn(transactionDTO);
        // when & then
        mockMvc.perform(post("/users/{userId}/points/redeem", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(redeemRequest)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(100L),
                        jsonPath("$.points").value(50)
                );
        verify(pointsService).redeemReward(USER_ID, redeemRequest);
    }

    @Test
    void redeemReward_NoRewardId_ReturnsBadRequest() throws Exception {
        // given
        RedeemRequestDTO otherRedeemRequest = new RedeemRequestDTO(
                null
        );
        // when & then
        mockMvc.perform(post("/users/{userId}/points/redeem", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(otherRedeemRequest)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.errors.rewardId").exists()
                );
        verify(pointsService, never()).redeemReward(any(), any());
    }

    @Test
    void redeemReward_NotMember_ReturnsForbiddenException() throws Exception {
        // given
        when(pointsService.redeemReward(USER_ID, redeemRequest)).thenThrow(
                new ForbiddenException("User 1 is not a member of program 10"));
        // when & then
        mockMvc.perform(post("/users/{userId}/points/redeem", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(redeemRequest)))
                .andExpectAll(
                        status().isForbidden(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(403),
                        jsonPath("$.detail").value("User 1 is not a member of program 10")
                );
        verify(pointsService).redeemReward(USER_ID, redeemRequest);
    }
}
