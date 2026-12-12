package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.RewardDTO;
import com.adamkaz7.loyaltyprogram.dto.RewardRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.RewardService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RewardController.class)
public class RewardControllerTest {
    private static final Long REWARD_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private RewardService rewardService;
    private RewardDTO rewardDTO;
    private RewardRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        requestDTO = new RewardRequestDTO(
                "Coffee",
                "Free coffee",
                100,
                LocalDate.of(2026, 1, 1),
                null,
                true,
                5
        );
        rewardDTO = new RewardDTO(
                REWARD_ID,
                "Coffee",
                "Free coffee",
                100,
                PROGRAM_ID,
                LocalDate.of(2026, 1, 1),
                null,
                true,
                5,
                true
        );
    }

    @Test
    void addReward_ValidDto_ReturnsCreated() throws Exception {
        // given
        when(rewardService.addReward(PROGRAM_ID, requestDTO)).thenReturn(rewardDTO);
        // when & then
        mockMvc.perform(post("/programs/{programId}/rewards", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(requestDTO)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(REWARD_ID),
                        jsonPath("$.name").value("Coffee"),
                        jsonPath("$.pointsCost").value(100),
                        jsonPath("$.programId").value(PROGRAM_ID),
                        jsonPath("$.available").value(true)
                );
        verify(rewardService).addReward(PROGRAM_ID, requestDTO);
    }

    @Test
    void getRewardsByProgram_ProgramExists_ReturnsOk() throws Exception {
        // given
        when(rewardService.getRewardsByProgram(eq(PROGRAM_ID), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(rewardDTO)));
        // when & then
        mockMvc.perform(get("/programs/{programId}/rewards", PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].name").value("Coffee")
                );
        verify(rewardService).getRewardsByProgram(eq(PROGRAM_ID), any(Pageable.class));
    }

    @Test
    void getRewardById_RewardExists_ReturnsOk() throws Exception {
        // given
        when(rewardService.getRewardById(REWARD_ID)).thenReturn(rewardDTO);
        // when & then
        mockMvc.perform(get("/rewards/{rewardId}", REWARD_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(REWARD_ID),
                        jsonPath("$.name").value("Coffee")
                );
        verify(rewardService).getRewardById(REWARD_ID);
    }

    @Test
    void updateReward_ValidDto_ReturnsOk() throws Exception {
        // given
        RewardRequestDTO updatedRequestDTO = new RewardRequestDTO(
                "Tea",
                "Free tea",
                50,
                LocalDate.of(2026, 1, 1),
                null,
                false,
                3
        );
        RewardDTO updatedRewardDTO = new RewardDTO(
                REWARD_ID,
                "Tea",
                "Free tea",
                50,
                PROGRAM_ID,
                LocalDate.of(2026, 1, 1),
                null,
                false,
                3,
                false
        );
        when(rewardService.updateReward(REWARD_ID, updatedRequestDTO)).thenReturn(updatedRewardDTO);
        // when & then
        mockMvc.perform(put("/rewards/{rewardId}", REWARD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updatedRequestDTO)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.name").value("Tea"),
                        jsonPath("$.pointsCost").value(50),
                        jsonPath("$.available").value(false)
                );
        verify(rewardService).updateReward(REWARD_ID, updatedRequestDTO);
    }

    @Test
    void deleteReward_RewardExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/rewards/{rewardId}", REWARD_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(rewardService).deleteReward(REWARD_ID);
    }

    @Test
    void addReward_ProgramDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(rewardService.addReward(PROGRAM_ID, requestDTO)).thenThrow(
                new NotFoundException("Program 10 not found")
        );
        // when & then
        mockMvc.perform(post("/programs/{programId}/rewards", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(requestDTO)))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 10 not found")
                );
        verify(rewardService).addReward(PROGRAM_ID, requestDTO);
    }

    @Test
    void getRewardById_RewardDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(rewardService.getRewardById(REWARD_ID)).thenThrow(
                new NotFoundException("Reward 1 not found")
        );
        // when & then
        mockMvc.perform(get("/rewards/{rewardId}", REWARD_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Reward 1 not found")
                );
        verify(rewardService).getRewardById(REWARD_ID);
    }

    @Test
    void addReward_NegativeQuantity_ReturnsBadRequest() throws Exception {
        // given
        RewardRequestDTO invalidDTO = new RewardRequestDTO(
                "Coffee",
                "Free coffee",
                100,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                true,
                -1
        );
        // when & then
        mockMvc.perform(post("/programs/{programId}/rewards", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidDTO)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.detail").value("Validation failed"),
                        jsonPath("$.status").value(400),
                        jsonPath("$.errors.availableQuantity").exists()
                );
        verify(rewardService, never()).addReward(any(), any());
    }
}
