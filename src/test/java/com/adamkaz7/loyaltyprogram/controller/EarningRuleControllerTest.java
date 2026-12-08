package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.EarningRuleDTO;
import com.adamkaz7.loyaltyprogram.dto.EarningRuleRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.EarningRuleService;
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

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.EarningEventType.REVIEW;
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

@WebMvcTest(EarningRuleController.class)
public class EarningRuleControllerTest {
    private static final Long RULE_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private EarningRuleService earningRuleService;
    private EarningRuleDTO ruleDTO;
    private EarningRuleRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        requestDTO = new EarningRuleRequestDTO(
                "Purchase points",
                PURCHASE,
                10,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                true
        );
        ruleDTO = new EarningRuleDTO(
                RULE_ID,
                "Purchase points",
                PURCHASE,
                10,
                PROGRAM_ID,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                true
        );
    }

    @Test
    void addRule_ValidDto_ReturnsCreated() throws Exception {
        // given
        when(earningRuleService.addRule(PROGRAM_ID, requestDTO)).thenReturn(ruleDTO);
        // when & then
        mockMvc.perform(post("/programs/{programId}/earning-rules", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(requestDTO)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(RULE_ID),
                        jsonPath("$.eventType").value("PURCHASE"),
                        jsonPath("$.points").value(10),
                        jsonPath("$.programId").value(PROGRAM_ID),
                        jsonPath("$.active").value(true)
                );
        verify(earningRuleService).addRule(PROGRAM_ID, requestDTO);
    }

    @Test
    void getRulesByProgram_ProgramExists_ReturnsOk() throws Exception {
        // given
        when(earningRuleService.getRulesByProgram(eq(PROGRAM_ID), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(ruleDTO)));
        // when & then
        mockMvc.perform(get("/programs/{programId}/earning-rules", PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].eventType").value("PURCHASE")
                );
        verify(earningRuleService).getRulesByProgram(eq(PROGRAM_ID), any(Pageable.class));
    }

    @Test
    void getRuleById_RuleExists_ReturnsOk() throws Exception {
        // given
        when(earningRuleService.getRuleById(RULE_ID)).thenReturn(ruleDTO);
        // when & then
        mockMvc.perform(get("/earning-rules/{ruleId}", RULE_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(RULE_ID),
                        jsonPath("$.name").value("Purchase points")
                );
        verify(earningRuleService).getRuleById(RULE_ID);
    }

    @Test
    void updateRule_ValidDto_ReturnsOk() throws Exception {
        // given
        EarningRuleRequestDTO updatedRequestDTO = new EarningRuleRequestDTO(
                "Review points",
                REVIEW,
                20,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                false
        );
        EarningRuleDTO updatedRuleDTO = new EarningRuleDTO(
                RULE_ID,
                "Review points",
                REVIEW,
                20,
                PROGRAM_ID,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                false
        );
        when(earningRuleService.updateRule(RULE_ID, updatedRequestDTO)).thenReturn(updatedRuleDTO);
        // when & then
        mockMvc.perform(put("/earning-rules/{ruleId}", RULE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updatedRequestDTO)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.eventType").value("REVIEW"),
                        jsonPath("$.points").value(20),
                        jsonPath("$.active").value(false)
                );
        verify(earningRuleService).updateRule(RULE_ID, updatedRequestDTO);
    }

    @Test
    void deleteRule_RuleExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/earning-rules/{ruleId}", RULE_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(earningRuleService).deleteRule(RULE_ID);
    }

    @Test
    void addRule_ProgramDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(earningRuleService.addRule(PROGRAM_ID, requestDTO)).thenThrow(
                new NotFoundException("Program 10 not found")
        );
        // when & then
        mockMvc.perform(post("/programs/{programId}/earning-rules", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(requestDTO)))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 10 not found")
                );
        verify(earningRuleService).addRule(PROGRAM_ID, requestDTO);
    }

    @Test
    void addRule_EventTypeAlreadyExists_ReturnsConflict() throws Exception {
        // given
        when(earningRuleService.addRule(PROGRAM_ID, requestDTO)).thenThrow(
                new ConflictException("Earning rule for event PURCHASE already exists in program 10")
        );
        // when & then
        mockMvc.perform(post("/programs/{programId}/earning-rules", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(requestDTO)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("Earning rule for event PURCHASE already exists in program 10")
                );
        verify(earningRuleService).addRule(PROGRAM_ID, requestDTO);
    }

    @Test
    void addRule_PointsBelowMinimum_ReturnsBadRequest() throws Exception {
        // given
        EarningRuleRequestDTO invalidDTO = new EarningRuleRequestDTO(
                "Review points",
                PURCHASE,
                0,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                false
        );
        // when & then
        mockMvc.perform(post("/programs/{programId}/earning-rules", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidDTO)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value("Validation failed"),
                        jsonPath("$.errors.points").exists()
                );
        verify(earningRuleService, never()).addRule(any(), any());
    }
}
