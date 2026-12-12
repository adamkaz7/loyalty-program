package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.RewardDTO;
import com.adamkaz7.loyaltyprogram.dto.RewardRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.RewardMapper;
import com.adamkaz7.loyaltyprogram.model.Reward;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.RewardRepository;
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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RewardServiceTest {
    private static final Long REWARD_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private RewardService rewardService;
    private ProgramRepository programRepository;
    private RewardRepository rewardRepository;
    private RewardMapper rewardMapper;
    private Reward reward;
    private RewardDTO rewardDTO;
    private RewardRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        programRepository = mock(ProgramRepository.class);
        rewardRepository = mock(RewardRepository.class);
        rewardMapper = mock(RewardMapper.class);
        rewardService = new RewardService(rewardRepository, rewardMapper, programRepository);
        reward = Reward.builder()
                .id(REWARD_ID)
                .name("Coffee")
                .description("Free coffee")
                .pointsCost(100)
                .programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(null)
                .active(true)
                .availableQuantity(5)
                .build();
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
    void addReward_ValidDto_ReturnsRewardDTO() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(rewardMapper.toEntity(requestDTO, PROGRAM_ID)).thenReturn(reward);
        when(rewardRepository.save(reward)).thenReturn(reward);
        when(rewardMapper.toDto(reward, true)).thenReturn(rewardDTO);
        // when
        RewardDTO result = rewardService.addReward(PROGRAM_ID, requestDTO);
        // then
        assertAll(
                () -> assertEquals(rewardDTO, result),
                () -> verify(rewardRepository).save(reward)
        );
    }

    @Test
    void getRewardsByProgram_ProgramExists_ReturnsRewards() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(rewardRepository.findByProgramId(PROGRAM_ID, pageable)).thenReturn(new PageImpl<>(List.of(reward)));
        when(rewardMapper.toDto(reward, true)).thenReturn(rewardDTO);
        // when
        Page<RewardDTO> result = rewardService.getRewardsByProgram(PROGRAM_ID, pageable);
        // then
        assertEquals(List.of(rewardDTO), result.getContent());
    }

    @Test
    void getRewardById_RewardExists_ReturnsRewardDTO() {
        // given
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(reward));
        when(rewardMapper.toDto(reward, true)).thenReturn(rewardDTO);
        // when
        RewardDTO result = rewardService.getRewardById(REWARD_ID);
        // then
        assertEquals(rewardDTO, result);
    }

    @Test
    void updateReward_ValidDto_ReturnsUpdatedRewardDTO() {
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
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(reward));
        when(rewardRepository.save(reward)).thenReturn(reward);
        when(rewardMapper.toDto(reward, false)).thenReturn(updatedRewardDTO);
        // when
        RewardDTO result = rewardService.updateReward(REWARD_ID, updatedRequestDTO);
        // then
        assertAll(
                () -> assertEquals(updatedRewardDTO, result),
                () -> assertEquals("Tea", reward.getName()),
                () -> assertEquals(50, reward.getPointsCost()),
                () -> assertFalse(reward.isActive()),
                () -> verify(rewardRepository).save(reward)
        );
    }

    @Test
    void deleteReward_RewardExists_DeletesReward() {
        // given
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(reward));
        // when
        rewardService.deleteReward(REWARD_ID);
        // then
        verify(rewardRepository).delete(reward);
    }

    @Test
    void addReward_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> rewardService.addReward(PROGRAM_ID, requestDTO)
        );
        assertAll(
                () -> assertEquals("Program 10 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(rewardRepository, never()).save(any())
        );
    }

    @Test
    void addReward_EndDateBeforeStartDate_ThrowsBusinessException() {
        // given
        RewardRequestDTO invalidDTO = new RewardRequestDTO(
                "Coffee",
                "Free coffee",
                100,
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 1, 1),
                true,
                5
        );
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> rewardService.addReward(PROGRAM_ID, invalidDTO)
        );
        assertAll(
                () -> assertEquals("End date cannot be before start date", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(rewardRepository, never()).save(any())
        );
    }

    @Test
    void getRewardById_RewardDoesNotExist_ThrowsNotFoundException() {
        // given
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> rewardService.getRewardById(REWARD_ID)
        );
        assertAll(
                () -> assertEquals("Reward 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }
}
