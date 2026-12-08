package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.ProgramMapper;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ProgramServiceTest {
    private static final Long PROGRAM_ID = 1L;
    private static final String NAME = "Gold";
    private ProgramRepository programRepository;
    private ProgramMapper programMapper;
    private ProgramService programService;
    private LoyaltyProgram program;
    private ProgramDTO programDTO;

    @BeforeEach
    void setUp() {
        programRepository = mock(ProgramRepository.class);
        programMapper = mock(ProgramMapper.class);
        programService = new ProgramService(programRepository, programMapper);
        program = LoyaltyProgram.builder()
                .id(PROGRAM_ID)
                .name(NAME)
                .description("desc")
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .build();
        programDTO = new ProgramDTO(
                PROGRAM_ID,
                NAME,
                "desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void addProgram_ValidDto_ReturnsProgramDTO() {
        // given
        when(programRepository.existsByName(NAME)).thenReturn(false);
        when(programMapper.toEntity(programDTO)).thenReturn(program);
        when(programRepository.save(program)).thenReturn(program);
        when(programMapper.toDto(program)).thenReturn(programDTO);
        // when
        ProgramDTO result = programService.addProgram(programDTO);
        // then
        assertAll(
                () -> assertEquals(programDTO, result),
                () -> verify(programRepository).save(program)
        );
    }

    @Test
    void getAllPrograms_ActiveFalse_ReturnsAllPrograms() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(programRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(program)));
        when(programMapper.toDto(program)).thenReturn(programDTO);
        // when
        Page<ProgramDTO> result = programService.getAllPrograms(false, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(programDTO), result.getContent()),
                () -> assertEquals(1, result.getTotalElements()),
                () -> verify(programRepository).findAll(pageable),
                () -> verify(programRepository, never()).findActiveOn(any(), any())
        );
    }

    @Test
    void getAllPrograms_ActiveTrue_ReturnsActivePrograms() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(programRepository.findActiveOn(any(LocalDate.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(program)));
        when(programMapper.toDto(program)).thenReturn(programDTO);
        // when
        Page<ProgramDTO> result = programService.getAllPrograms(true, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(programDTO), result.getContent()),
                () -> assertEquals(1, result.getTotalElements()),
                () -> verify(programRepository, never()).findAll(any(Pageable.class))
        );
    }

    @Test
    void getProgramById_ProgramExists_ReturnsProgramDTO() {
        // given
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(programMapper.toDto(program)).thenReturn(programDTO);
        // when
        ProgramDTO result = programService.getProgramById(PROGRAM_ID);
        // then
        assertEquals(programDTO, result);
    }

    @Test
    void updateProgram_ValidDto_ReturnsUpdatedProgramDTO() {
        // given
        ProgramDTO updatedDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold Plus",
                "new desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(programRepository.existsByNameAndIdNot("Gold Plus", PROGRAM_ID)).thenReturn(false);
        when(programRepository.save(program)).thenReturn(program);
        when(programMapper.toDto(program)).thenReturn(updatedDTO);
        // when
        ProgramDTO result = programService.updateProgram(PROGRAM_ID, updatedDTO);
        // then
        assertAll(
                () -> assertEquals(updatedDTO, result),
                () -> assertEquals("Gold Plus", program.getName()),
                () -> assertEquals("new desc", program.getDescription()),
                () -> verify(programRepository).save(program)
        );
    }

    @Test
    void deleteProgram_ProgramExists_DeletesProgram() {
        // given
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        // when
        programService.deleteProgram(PROGRAM_ID);
        // then
        verify(programRepository).delete(program);
    }

    @Test
    void updateProgram_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> programService.updateProgram(PROGRAM_ID, programDTO));
        assertAll(
                () -> assertEquals("Program 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(programRepository, never()).save(any())
        );
    }

    @Test
    void updateProgram_NameTakenByOtherProgram_ThrowsConflictException() {
        // given
        ProgramDTO updatedDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold Plus",
                "new desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(programRepository.existsByNameAndIdNot("Gold Plus", PROGRAM_ID)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> programService.updateProgram(PROGRAM_ID, updatedDTO)
        );
        assertAll(
                () -> assertEquals("Program with name Gold Plus already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> assertEquals(NAME, program.getName()),
                () -> verify(programRepository, never()).save(any())
        );
    }

    @Test
    void deleteProgram_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> programService.deleteProgram(PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("Program 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(programRepository, never()).delete(any())
        );
    }

    @Test
    void getProgramById_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> programService.getProgramById(PROGRAM_ID));
        assertAll(
                () -> assertEquals("Program 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void addProgram_NameAlreadyExists_ThrowsConflictException() {
        // given
        when(programRepository.existsByName(NAME)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> programService.addProgram(programDTO));
        assertAll(
                () -> assertEquals("Program with name Gold already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(programRepository, never()).save(any())
        );
    }

    @Test
    void addProgram_EndDateBeforeStartDate_ThrowsBusinessException() {
        // given
        ProgramDTO invalidDto = new ProgramDTO(
                PROGRAM_ID,
                NAME,
                "desc",
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 1, 1)
        );
        when(programRepository.existsByName(NAME)).thenReturn(false);
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> programService.addProgram(invalidDto));
        assertAll(
                () -> assertEquals("End date cannot be before start date", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(programRepository, never()).save(any())
        );
    }
}
