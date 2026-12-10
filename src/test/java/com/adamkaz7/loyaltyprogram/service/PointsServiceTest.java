package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.PointsTransactionMapper;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.PointsTransaction;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.PointsTransactionRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.adamkaz7.loyaltyprogram.model.TransactionType.EARN;
import static com.adamkaz7.loyaltyprogram.model.TransactionType.REDEEM;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PointsServiceTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final Long MEMBERSHIP_ID = 100L;
    private static final Long TRANSACTION_ID = 1000L;

    private PointsService pointsService;
    private PointsTransactionRepository pointsTransactionRepository;
    private MembershipRepository membershipRepository;
    private UserRepository userRepository;
    private ProgramRepository programRepository;
    private PointsTransactionMapper pointsTransactionMapper;
    private PointsTransactionDTO transactionDTO;
    private Membership membership;
    private LoyaltyProgram program;
    private PointsTransaction transaction;

    @BeforeEach
    void setUp() {
        pointsTransactionRepository = mock(PointsTransactionRepository.class);
        membershipRepository = mock(MembershipRepository.class);
        userRepository = mock(UserRepository.class);
        programRepository = mock(ProgramRepository.class);
        pointsTransactionMapper = mock(PointsTransactionMapper.class);
        pointsService = new PointsService(
                pointsTransactionRepository, membershipRepository, userRepository, programRepository, pointsTransactionMapper
        );
        membership = Membership.builder()
                .id(MEMBERSHIP_ID)
                .userId(USER_ID)
                .programId(PROGRAM_ID)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(100)
                .build();
        program = LoyaltyProgram.builder()
                .id(PROGRAM_ID)
                .name("Gold")
                .startDate(LocalDate.of(2026, 1, 1))
                .build();
        transaction = PointsTransaction.builder()
                .id(TRANSACTION_ID)
                .programId(PROGRAM_ID)
                .userId(USER_ID)
                .type(EARN)
                .points(50)
                .description("Purchase")
                .createdAt(LocalDateTime.of(2026, 1, 1, 10, 0))
                .balanceAfter(150)
                .build();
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
    }

    @Test
    void applyTransaction_Earn_IncreasesBalance() {
        // given
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        // when
        PointsTransaction result = pointsService.applyTransaction(membership, EARN, 50, "Purchase", null, null);
        // then
        assertAll(
                () -> assertEquals(transaction, result),
                () -> assertEquals(150, membership.getPointsBalance()),
                () -> verify(membershipRepository).save(membership),
                () -> verify(pointsTransactionRepository).save(any(PointsTransaction.class))
        );
    }

    @Test
    void applyTransaction_Redeem_DecreasesBalance() {
        // given
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        // when
        PointsTransaction result = pointsService.applyTransaction(membership, REDEEM, 30, "Reward", null, null);
        // then
        assertAll(
                () -> assertEquals(transaction, result),
                () -> assertEquals(70, membership.getPointsBalance()),
                () -> verify(membershipRepository).save(membership)
        );
    }

    @Test
    void getBalance_UserHasMembership_ReturnsSummary() {
        // given
        Membership otherMembership = Membership.builder()
                .id(200L)
                .userId(USER_ID)
                .programId(20L)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(50)
                .build();
        LoyaltyProgram otherProgram = LoyaltyProgram.builder()
                .id(20L)
                .name("Silver")
                .startDate(LocalDate.of(2026, 1, 1))
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserId(USER_ID)).thenReturn(List.of(membership, otherMembership));
        when(programRepository.findAllById(List.of(PROGRAM_ID, 20L))).thenReturn(List.of(program, otherProgram));
        // when
        PointsSummaryDTO result = pointsService.getBalance(USER_ID);
        // then
        assertAll(
                () -> assertEquals(150, result.total()),
                () -> assertEquals(2, result.programs().size()),
                () -> assertEquals("Gold", result.programs().getFirst().programName())
        );
    }

    @Test
    void getHistory_NoFilters_ReturnsAllTransactions() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(pointsTransactionRepository.findByUserIdOrderByCreatedAtDesc(USER_ID, pageable)).thenReturn(new PageImpl<>(List.of(transaction)));
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        Page<PointsTransactionDTO> result = pointsService.getHistory(USER_ID, null, null, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(transactionDTO), result.getContent()),
                () -> verify(pointsTransactionRepository).findByUserIdOrderByCreatedAtDesc(USER_ID, pageable)
        );
    }

    @Test
    void getHistory_ProgramIdAndTypeGiven_ReturnsFilteredTransactions() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(pointsTransactionRepository.findByUserIdAndProgramIdAndTypeOrderByCreatedAtDesc(USER_ID, PROGRAM_ID, EARN, pageable)).thenReturn(new PageImpl<>(List.of(transaction)));
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        Page<PointsTransactionDTO> result = pointsService.getHistory(USER_ID, PROGRAM_ID, EARN, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(transactionDTO), result.getContent()),
                () -> verify(pointsTransactionRepository, never()).findByUserIdOrderByCreatedAtDesc(any(), any())
        );
    }

    @Test
    void getBalance_UserDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> pointsService.getBalance(USER_ID)
        );
        assertAll(
                () -> assertEquals("User 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(membershipRepository, never()).findByUserId(any())
        );
    }

    @Test
    void getHistory_UserDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> pointsService.getHistory(USER_ID, null, null, PageRequest.of(0, 10))
        );
        assertAll(
                () -> assertEquals("User 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(pointsTransactionRepository, never()).findByUserIdOrderByCreatedAtDesc(any(), any())
        );
    }
}
