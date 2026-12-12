package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.LeaderboardEntryDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.User;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class LeaderboardServiceTest {
    private static final Long PROGRAM_ID = 10L;
    private static final Long OTHER_PROGRAM_ID = 20L;
    private static final Long MEMBERSHIP_ID = 1000L;
    private static final Long OTHER_MEMBERSHIP_ID = 2000L;
    private static final Long JAN_ID = 1L;
    private static final Long ANNA_ID = 2L;
    private static final Long EWA_ID = 3L;

    private MembershipRepository membershipRepository;
    private UserRepository userRepository;
    private ProgramRepository programRepository;
    private LeaderboardService leaderboardService;
    private User anna;
    private User jan;
    private Membership janMembership;
    private Membership annaMembership;

    @BeforeEach
    void setUp() {
        membershipRepository = mock(MembershipRepository.class);
        userRepository = mock(UserRepository.class);
        programRepository = mock(ProgramRepository.class);
        leaderboardService = new LeaderboardService(membershipRepository, userRepository, programRepository);
        jan = User.builder()
                .id(JAN_ID)
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .registeredAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
        anna = User.builder()
                .id(ANNA_ID)
                .firstName("Anna")
                .lastName("Nowak")
                .email("anna@example.com")
                .registeredAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
        annaMembership = Membership.builder()
                .id(MEMBERSHIP_ID)
                .userId(ANNA_ID)
                .programId(PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(500)
                .build();
        janMembership = Membership.builder()
                .id(OTHER_MEMBERSHIP_ID)
                .userId(JAN_ID)
                .programId(PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(200)
                .build();
    }

    @Test
    void getProgramLeaderboard_ExistingProgram_ReturnsSortedEntries() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(membershipRepository.findByProgramIdOrderByPointsBalanceDesc(eq(PROGRAM_ID), any(Pageable.class)))
                .thenReturn(List.of(annaMembership, janMembership));
        when(userRepository.findAllById(any())).thenReturn(List.of(anna, jan));
        // when
        List<LeaderboardEntryDTO> result = leaderboardService.getProgramLeaderboard(PROGRAM_ID, 10);
        // then
        assertAll(
                () -> assertEquals(2, result.size()),
                () -> assertEquals(1, result.getFirst().position()),
                () -> assertEquals("Anna", result.getFirst().firstName()),
                () -> assertEquals(500, result.getFirst().points()),
                () -> assertEquals(2, result.get(1).position()),
                () -> assertEquals("Jan", result.get(1).firstName()),
                () -> assertEquals(200, result.get(1).points())
        );
    }

    @Test
    void getGlobalLeaderboard_MultipleMemberships_SumsPointsPerUser() {
        // given
        Membership otherAnnaMembership = Membership.builder()
                .id(3000L)
                .userId(ANNA_ID)
                .programId(OTHER_PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(10)
                .build();
        when(userRepository.findAllById(any())).thenReturn(List.of(anna, jan));
        when(membershipRepository.findAll()).thenReturn(List.of(otherAnnaMembership, janMembership, annaMembership));
        // when
        List<LeaderboardEntryDTO> result = leaderboardService.getGlobalLeaderboard(10);
        // then
        assertAll(
                () -> assertEquals(2, result.size()),
                () -> assertEquals(1, result.getFirst().position()),
                () -> assertEquals("Anna", result.getFirst().firstName()),
                () -> assertEquals(510, result.getFirst().points()),
                () -> assertEquals(2, result.get(1).position()),
                () -> assertEquals("Jan", result.get(1).firstName()),
                () -> assertEquals(200, result.get(1).points())
        );
    }

    @Test
    void getGlobalLeaderboard_TopLimit_ReturnsOnlyTopEntries() {
        // given
        User ewa = User.builder()
                .id(EWA_ID)
                .firstName("Ewa")
                .lastName("Kowalska")
                .email("ewa@example.com")
                .registeredAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
        Membership ewaMembership = Membership.builder()
                .id(100L)
                .userId(EWA_ID)
                .programId(OTHER_PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(300)
                .build();
        when(membershipRepository.findAll()).thenReturn(List.of(janMembership, annaMembership, ewaMembership));
        when(userRepository.findAllById(any())).thenReturn(List.of(anna, jan, ewa));
        // when
        List<LeaderboardEntryDTO> result = leaderboardService.getGlobalLeaderboard(2);
        // then
        assertAll(
                () -> assertEquals(2, result.size()),
                () -> assertEquals("Anna", result.getFirst().firstName()),
                () -> assertEquals(500, result.getFirst().points()),
                () -> assertEquals("Ewa", result.get(1).firstName()),
                () -> assertEquals(300, result.get(1).points())
        );
    }

    @Test
    void getProgramLeaderboard_ProgramDoesNotExist_ThrowsNotFoundException() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> leaderboardService.getProgramLeaderboard(PROGRAM_ID, 10)
        );
        assertAll(
                () -> assertEquals("Program 10 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(membershipRepository, never()).findByProgramIdOrderByPointsBalanceDesc(any(), any())
        );
    }
}
