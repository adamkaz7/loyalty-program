package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.EarningRuleDTO;
import com.adamkaz7.loyaltyprogram.dto.EarningRuleRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.EarningRuleMapper;
import com.adamkaz7.loyaltyprogram.model.EarningRule;
import com.adamkaz7.loyaltyprogram.repository.EarningRuleRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.EarningEventType.REVIEW;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class EarningRuleServiceTest {
    private static final Long RULE_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private EarningRuleRepository earningRuleRepository;
    private ProgramRepository programRepository;
    private EarningRuleMapper earningRuleMapper;
    private EarningRuleService earningRuleService;
    private EarningRule rule;
    private EarningRuleDTO ruleDTO;
    private EarningRuleRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        earningRuleRepository = mock(EarningRuleRepository.class);
        programRepository = mock(ProgramRepository.class);
        earningRuleMapper = mock(EarningRuleMapper.class);
        earningRuleService = new EarningRuleService(earningRuleRepository, earningRuleMapper, programRepository);
        rule = EarningRule.builder()
                .id(RULE_ID)
                .name("Purchase points").eventType(PURCHASE)
                .points(10).programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .active(true)
                .build();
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
    void addRule_ValidDto_ReturnsEarningRuleDTO() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(earningRuleRepository.existsByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(false);
        when(earningRuleMapper.toEntity(requestDTO, PROGRAM_ID)).thenReturn(rule);
        when(earningRuleRepository.save(rule)).thenReturn(rule);
        when(earningRuleMapper.toDto(rule)).thenReturn(ruleDTO);
        // when
        EarningRuleDTO result = earningRuleService.addRule(PROGRAM_ID, requestDTO);
        // then
        assertAll(
                () -> assertEquals(ruleDTO, result),
                () -> verify(earningRuleRepository).save(rule)
        );
    }

    @Test
    void getRulesByProgram_ProgramExists_ReturnsRules() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(earningRuleRepository.findByProgramId(PROGRAM_ID, pageable)).thenReturn(new PageImpl<>(List.of(rule)));
        when(earningRuleMapper.toDto(rule)).thenReturn(ruleDTO);
        // when
        Page<EarningRuleDTO> result = earningRuleService.getRulesByProgram(PROGRAM_ID, pageable);
        // then
        assertEquals(List.of(ruleDTO), result.getContent());
    }

    @Test
    void getRuleById_RuleExists_ReturnsEarningRuleDTO() {
        // given
        when(earningRuleRepository.findById(RULE_ID)).thenReturn(Optional.of(rule));
        when(earningRuleMapper.toDto(rule)).thenReturn(ruleDTO);
        // when
        EarningRuleDTO result = earningRuleService.getRuleById(RULE_ID);
        // then
        assertEquals(ruleDTO, result);
    }

    @Test
    void updateRule_ValidDto_ReturnsUpdatedEarningRuleDTO() {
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
        when(earningRuleRepository.findById(RULE_ID)).thenReturn(Optional.of(rule));
        when(earningRuleRepository.existsByProgramIdAndEventTypeAndIdNot(PROGRAM_ID, REVIEW, RULE_ID)).thenReturn(false);
        when(earningRuleRepository.save(rule)).thenReturn(rule);
        when(earningRuleMapper.toDto(rule)).thenReturn(updatedRuleDTO);
        // when
        EarningRuleDTO result = earningRuleService.updateRule(RULE_ID, updatedRequestDTO);
        // then
        assertAll(
                () -> assertEquals(updatedRuleDTO, result),
                () -> assertEquals(REVIEW, rule.getEventType()),
                () -> assertEquals(20, rule.getPoints()),
                () -> assertFalse(rule.isActive()),
                () -> verify(earningRuleRepository).save(rule)
        );
    }

    @Test
    void deleteRule_RuleExists_DeletesRule() {
        // given
        when(earningRuleRepository.findById(RULE_ID)).thenReturn(Optional.of(rule));
        // when
        earningRuleService.deleteRule(RULE_ID);
        // then
        verify(earningRuleRepository).delete(rule);
    }

    @Test
    void addRule_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> earningRuleService.addRule(PROGRAM_ID, requestDTO));
        assertAll(
                () -> assertEquals("Program 10 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(earningRuleRepository, never()).save(any())
        );
    }

    @Test
    void addRule_EventTypeAlreadyExists_ThrowsConflictException() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(earningRuleRepository.existsByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> earningRuleService.addRule(PROGRAM_ID, requestDTO)
        );
        assertAll(
                () -> assertEquals("Earning rule for event PURCHASE already exists in program 10", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(earningRuleRepository, never()).save(any())
        );
    }

    @Test
    void addRule_EndDateBeforeStartDate_ThrowsBusinessException() {
        // given
        EarningRuleRequestDTO invalidDTO = new EarningRuleRequestDTO(
                "Review points",
                PURCHASE,
                20,
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 1, 1),
                false
        );
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(earningRuleRepository.existsByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(false);
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> earningRuleService.addRule(PROGRAM_ID, invalidDTO)
        );
        assertAll(
                () -> assertEquals("End date cannot be before start date", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(earningRuleRepository, never()).save(any())
        );
    }

    @Test
    void getRuleById_RuleDoesNotExist_ThrowsNotFoundException() {
        // given
        when(earningRuleRepository.findById(RULE_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> earningRuleService.getRuleById(RULE_ID)
        );
        assertAll(
                () -> assertEquals("Earning rule Id 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void updateRule_EventTypeTakenByOtherRule_ThrowsConflictException() {
        // given
        EarningRuleRequestDTO updatedRequestDTO = new EarningRuleRequestDTO(
                "Review points",
                REVIEW,
                20,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                false
        );
        when(earningRuleRepository.findById(RULE_ID)).thenReturn(Optional.of(rule));
        when(earningRuleRepository.existsByProgramIdAndEventTypeAndIdNot(PROGRAM_ID, REVIEW, RULE_ID)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> earningRuleService.updateRule(RULE_ID, updatedRequestDTO)
        );
        assertAll(
                () -> assertEquals("Earning rule for event REVIEW already exists in program 10", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> assertEquals(PURCHASE, rule.getEventType()),
                () -> verify(earningRuleRepository, never()).save(any())
        );
    }
}
