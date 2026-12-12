package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.EarnPointsRequestDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.dto.RedeemRequestDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.ForbiddenException;
import com.adamkaz7.loyaltyprogram.exception.InsufficientPointsException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.PointsTransactionMapper;
import com.adamkaz7.loyaltyprogram.model.Campaign;
import com.adamkaz7.loyaltyprogram.model.EarningRule;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.PointsTransaction;
import com.adamkaz7.loyaltyprogram.model.Reward;
import com.adamkaz7.loyaltyprogram.repository.EarningRuleRepository;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.PointsTransactionRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.RewardRepository;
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
import java.util.Optional;

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.TransactionType.EARN;
import static com.adamkaz7.loyaltyprogram.model.TransactionType.REDEEM;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PointsServiceTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final Long MEMBERSHIP_ID = 100L;
    private static final Long TRANSACTION_ID = 1000L;
    private static final Long RULE_ID = 5L;
    private static final Long CAMPAIGN_ID = 15L;
    private static final Long REWARD_ID = 20L;

    private PointsService pointsService;
    private CampaignService campaignService;
    private PointsTransactionRepository pointsTransactionRepository;
    private MembershipRepository membershipRepository;
    private UserRepository userRepository;
    private ProgramRepository programRepository;
    private EarningRuleRepository earningRuleRepository;
    private PointsTransactionMapper pointsTransactionMapper;
    private PointsTransactionDTO transactionDTO;
    private Membership membership;
    private LoyaltyProgram program;
    private PointsTransaction transaction;
    private EarningRule rule;
    private EarnPointsRequestDTO earnRequest;
    private Campaign campaign;
    private RewardRepository rewardRepository;
    private Reward reward;
    private RedeemRequestDTO redeemRequest;

    @BeforeEach
    void setUp() {
        pointsTransactionRepository = mock(PointsTransactionRepository.class);
        membershipRepository = mock(MembershipRepository.class);
        userRepository = mock(UserRepository.class);
        programRepository = mock(ProgramRepository.class);
        pointsTransactionMapper = mock(PointsTransactionMapper.class);
        earningRuleRepository = mock(EarningRuleRepository.class);
        campaignService = mock(CampaignService.class);
        rewardRepository = mock(RewardRepository.class);
        pointsService = new PointsService(
                pointsTransactionRepository, membershipRepository, userRepository, programRepository,
                pointsTransactionMapper, earningRuleRepository, campaignService, rewardRepository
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
        rule = EarningRule.builder()
                .id(RULE_ID)
                .name("Purchase")
                .eventType(PURCHASE)
                .points(7)
                .programId(PROGRAM_ID)
                .active(true)
                .build();
        earnRequest = new EarnPointsRequestDTO(
                PURCHASE,
                PROGRAM_ID,
                "Order 123"
        );
        campaign = Campaign.builder()
                .id(CAMPAIGN_ID)
                .name("Christmas")
                .description("Double points")
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .multiplier(1.5)
                .extraPoints(10)
                .eventType(PURCHASE)
                .programId(PROGRAM_ID)
                .build();
        reward = Reward.builder()
                .id(REWARD_ID)
                .name("Coffee")
                .description("Free coffee")
                .pointsCost(50)
                .programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(null)
                .active(true)
                .build();
        redeemRequest = new RedeemRequestDTO(
                REWARD_ID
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

    @Test
    void earnPoints_NoCampaign_AddsRulePoints() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(earningRuleRepository.findByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(Optional.of(rule));
        when(campaignService.findActiveCampaign(eq(PROGRAM_ID), eq(PURCHASE), any(LocalDate.class))).thenReturn(Optional.empty());
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        PointsTransactionDTO result = pointsService.earnPoints(USER_ID, earnRequest);
        // then
        assertAll(
                () -> assertEquals(transactionDTO, result),
                () -> assertEquals(107, membership.getPointsBalance()),
                () -> verify(pointsTransactionRepository).save(any(PointsTransaction.class))
        );
    }

    @Test
    void earnPoints_ActiveCampaign_AppliesMultiplierAndExtraPoints() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(earningRuleRepository.findByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(Optional.of(rule));
        when(campaignService.findActiveCampaign(eq(PROGRAM_ID), eq(PURCHASE), any(LocalDate.class))).thenReturn(Optional.of(campaign));
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        PointsTransactionDTO result = pointsService.earnPoints(USER_ID, earnRequest);
        // then
        assertAll(
                () -> assertEquals(transactionDTO, result),
                () -> assertEquals(121, membership.getPointsBalance())
        );
    }

    @Test
    void earnPoints_NoProgramIdAndTwoMemberships_ThrowsBusinessException() {
        // given
        EarnPointsRequestDTO request = new EarnPointsRequestDTO(
                PURCHASE,
                null,
                null
        );
        Membership otherMembership = Membership.builder()
                .id(200L)
                .userId(USER_ID)
                .programId(20L)
                .joinedAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .pointsBalance(100)
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserId(USER_ID)).thenReturn(List.of(membership, otherMembership));
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> pointsService.earnPoints(USER_ID, request)
        );
        assertAll(
                () -> assertEquals("User 1 has 2 memberships, programId is required", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }

    @Test
    void earnPoints_NoRule_ThrowsBusinessException() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(earningRuleRepository.findByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(Optional.empty());
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> pointsService.earnPoints(USER_ID, earnRequest)
        );
        assertAll(
                () -> assertEquals("No rule for event PURCHASE in program Gold", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }

    @Test
    void earnPoints_RuleInactive_ThrowsConflictException() {
        // given
        EarningRule inactive = EarningRule.builder()
                .id(RULE_ID)
                .name("Purchase")
                .eventType(PURCHASE)
                .points(7)
                .programId(PROGRAM_ID)
                .active(false)
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(earningRuleRepository.findByProgramIdAndEventType(PROGRAM_ID, PURCHASE)).thenReturn(Optional.of(inactive));
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> pointsService.earnPoints(USER_ID, earnRequest)
        );
        assertAll(
                () -> assertEquals("Rule Purchase is not active", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }

    @Test
    void redeemReward_EnoughPoints_DecreasesBalance() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(reward));
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        PointsTransactionDTO result = pointsService.redeemReward(USER_ID, redeemRequest);
        // then
        assertAll(
                () -> assertEquals(50, membership.getPointsBalance()),
                () -> assertEquals(transactionDTO, result),
                () -> verify(rewardRepository, never()).save(any())
        );
    }

    @Test
    void redeemReward_LimitedQuantity_DecreasesQuantity() {
        // given
        Reward otherReward = Reward.builder()
                .id(REWARD_ID)
                .name("Coffee")
                .description("Free coffee")
                .pointsCost(50)
                .programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .active(true)
                .availableQuantity(1)
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(otherReward));
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        when(pointsTransactionRepository.save(any(PointsTransaction.class))).thenReturn(transaction);
        when(pointsTransactionMapper.toDto(transaction)).thenReturn(transactionDTO);
        // when
        PointsTransactionDTO result = pointsService.redeemReward(USER_ID, redeemRequest);
        // then
        assertAll(
                () -> assertEquals(transactionDTO, result),
                () -> assertEquals(0, otherReward.getAvailableQuantity()),
                () -> verify(rewardRepository).save(otherReward)
        );
    }

    @Test
    void redeemReward_InsufficientPoints_ThrowsInsufficientPointsException() {
        // given
        Reward otherReward = Reward.builder()
                .id(REWARD_ID)
                .name("Coffee")
                .description("Free coffee")
                .pointsCost(150)
                .programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .active(true)
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(otherReward));
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        // when & then
        InsufficientPointsException exception = assertThrows(
                InsufficientPointsException.class,
                () -> pointsService.redeemReward(USER_ID, redeemRequest)
        );
        assertAll(
                () -> assertEquals("You have 100 points, 150 required", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> assertEquals(100, membership.getPointsBalance()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }

    @Test
    void redeemReward_NotMember_ThrowsForbiddenException() {
        // given
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(reward));
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.empty());
        // when & then
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> pointsService.redeemReward(USER_ID, redeemRequest)
        );
        assertAll(
                () -> assertEquals(HttpStatus.FORBIDDEN, exception.getStatus()),
                () -> assertEquals("User 1 is not a member of program 10", exception.getMessage()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }

    @Test
    void redeemReward_RewardNotAvailable_ThrowsConflictException() {
        // given
        Reward otherReward = Reward.builder()
                .id(REWARD_ID)
                .name("Coffee")
                .description("Free coffee")
                .pointsCost(50)
                .programId(PROGRAM_ID)
                .startDate(LocalDate.of(2026, 1, 1))
                .active(true)
                .availableQuantity(0)
                .build();
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rewardRepository.findById(REWARD_ID)).thenReturn(Optional.of(otherReward));
        when(membershipRepository.findByUserIdAndProgramId(USER_ID, PROGRAM_ID)).thenReturn(Optional.of(membership));
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(program));
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> pointsService.redeemReward(USER_ID, redeemRequest)
        );
        assertAll(
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> assertEquals("Reward Coffee is not available", exception.getMessage()),
                () -> verify(pointsTransactionRepository, never()).save(any())
        );
    }
}
