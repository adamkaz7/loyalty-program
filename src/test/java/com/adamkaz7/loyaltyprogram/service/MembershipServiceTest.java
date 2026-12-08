package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.ProgramMapper;
import com.adamkaz7.loyaltyprogram.mapper.UserMapper;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.User;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MembershipServiceTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final Long MEMBERSHIP_ID = 100L;
    private static final String EMAIL = "jan@example.com";

    private MembershipService membershipService;
    private MembershipRepository membershipRepository;
    private UserRepository userRepository;
    private ProgramRepository programRepository;
    private UserMapper userMapper;
    private ProgramMapper programMapper;
    private User user;
    private LoyaltyProgram program;
    private Membership membership;
    private UserDTO userDTO;
    private ProgramDTO programDTO;

    @BeforeEach
    void setUp() {
        membershipRepository = mock(MembershipRepository.class);
        userRepository = mock(UserRepository.class);
        programRepository = mock(ProgramRepository.class);
        userMapper = mock(UserMapper.class);
        programMapper = mock(ProgramMapper.class);
        membershipService = new MembershipService(
                membershipRepository, userRepository, programRepository, userMapper, programMapper
        );
        user = User.builder()
                .id(USER_ID)
                .firstName("Jan")
                .lastName("Kowalski")
                .email(EMAIL)
                .registeredAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
        program = LoyaltyProgram.builder()
                .id(PROGRAM_ID)
                .name("Gold")
                .startDate(LocalDate.of(2026, 1, 1))
                .build();
        membership = Membership.builder()
                .id(MEMBERSHIP_ID)
                .userId(USER_ID)
                .programId(PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(0)
                .build();
        userDTO = new UserDTO(
                USER_ID,
                "Jan",
                "Kowalski",
                EMAIL,
                LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of(PROGRAM_ID)
        );
        programDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold",
                "desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void joinProgram_ValidData_ReturnsUserDTO() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(membershipRepository.existsByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(false);
        when(membershipRepository.findByUserId(USER_ID)).thenReturn(List.of(membership));
        when(userMapper.toDto(user, List.of(PROGRAM_ID))).thenReturn(userDTO);
        // when
        UserDTO result = membershipService.joinProgram(USER_ID, PROGRAM_ID);
        // then
        assertAll(
                () -> assertEquals(userDTO, result),
                () -> verify(membershipRepository).save(any(Membership.class))
        );
    }

    @Test
    void getUsersPrograms_UserExists_ReturnsProgramDTOList() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserId(USER_ID)).thenReturn(List.of(membership));
        when(programRepository.findAllById(List.of(PROGRAM_ID))).thenReturn(List.of(program));
        when(programMapper.toDto(program)).thenReturn(programDTO);
        // when
        List<ProgramDTO> result = membershipService.getUsersPrograms(USER_ID);
        // then
        assertEquals(List.of(programDTO), result);
    }

    @Test
    void getProgramUsers_ProgramExists_ReturnsUserDTOList() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(membershipRepository.findByProgramId(PROGRAM_ID)).thenReturn(List.of(membership));
        when(userRepository.findAllById(List.of(USER_ID))).thenReturn(List.of(user));
        when(membershipRepository.findByUserId(USER_ID)).thenReturn(List.of(membership));
        when(userMapper.toDto(user, List.of(PROGRAM_ID))).thenReturn(userDTO);
        // when
        List<UserDTO> result = membershipService.getProgramUsers(PROGRAM_ID);
        // then
        assertEquals(List.of(userDTO), result);
    }

    @Test
    void leaveProgram_UserIsMember_DeletesMembership() {
        // given
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        // when
        membershipService.leaveProgram(USER_ID, PROGRAM_ID);
        // then
        verify(membershipRepository).delete(membership);
    }

    @Test
    void joinProgram_UserDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> membershipService.joinProgram(USER_ID, PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("User 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(membershipRepository, never()).save(any())
        );
    }

    @Test
    void joinProgram_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> membershipService.joinProgram(USER_ID, PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("Program 10 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(membershipRepository, never()).save(any())
        );
    }

    @Test
    void joinProgram_ProgramNotActive_ThrowsBusinessException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        LoyaltyProgram expiredProgram = LoyaltyProgram.builder()
                .id(PROGRAM_ID)
                .name("Gold")
                .startDate(LocalDate.of(2020, 1, 1))
                .endDate(LocalDate.of(2020, 12, 31))
                .build();
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(expiredProgram));
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> membershipService.joinProgram(USER_ID, PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("Program 10 is not active", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(membershipRepository, never()).save(any())
        );
    }

    @Test
    void joinProgram_UserAlreadyMember_ThrowsConflictException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(membershipRepository.existsByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> membershipService.joinProgram(USER_ID, PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("User 1 is already a member of program 10", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(membershipRepository, never()).save(any())
        );
    }

    @Test
    void getUsersPrograms_UserDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> membershipService.getUsersPrograms(USER_ID)
        );
        assertAll(
                () -> assertEquals("User 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void leaveProgram_UserIsNotMember_ThrowsNotFoundException() {
        // given
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> membershipService.leaveProgram(USER_ID, PROGRAM_ID)
        );
        assertAll(
                () -> assertEquals("User 1 is not a member of program 10", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(membershipRepository, never()).delete(any())
        );
    }
}
