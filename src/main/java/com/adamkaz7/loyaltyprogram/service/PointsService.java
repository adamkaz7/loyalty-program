package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.EarnPointsRequestDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsBalanceDTO;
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
import com.adamkaz7.loyaltyprogram.model.TransactionType;
import com.adamkaz7.loyaltyprogram.repository.EarningRuleRepository;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.PointsTransactionRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.RewardRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.adamkaz7.loyaltyprogram.model.TransactionType.EARN;
import static com.adamkaz7.loyaltyprogram.model.TransactionType.REDEEM;

@Service
@RequiredArgsConstructor
public class PointsService {
    private final PointsTransactionRepository pointsTransactionRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final ProgramRepository programRepository;
    private final PointsTransactionMapper pointsTransactionMapper;
    private final EarningRuleRepository earningRuleRepository;
    private final CampaignService campaignService;
    private final RewardRepository rewardRepository;

    @Transactional
    public PointsTransaction applyTransaction(
            Membership membership,
            TransactionType type,
            int points,
            String description,
            Long earningRuleId,
            Long rewardId
    ) {
        int signedPoints = type == REDEEM ? -points : points;
        membership.changeBalance(signedPoints);
        membershipRepository.save(membership);
        PointsTransaction transaction = PointsTransaction.builder()
                .programId(membership.getProgramId())
                .userId(membership.getUserId())
                .type(type)
                .points(signedPoints)
                .description(description)
                .createdAt(LocalDateTime.now())
                .balanceAfter(membership.getPointsBalance())
                .earningRuleId(earningRuleId)
                .rewardId(rewardId)
                .build();
        return pointsTransactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public PointsSummaryDTO getBalance(Long userId) {
        checkUserExists(userId);
        List<Membership> memberships = membershipRepository.findByUserId(userId);
        List<Long> programIds = memberships.stream()
                .map(Membership::getProgramId)
                .toList();
        Map<Long, String> programNames = programRepository.findAllById(programIds).stream()
                .collect(Collectors.toMap(LoyaltyProgram::getId, LoyaltyProgram::getName));
        List<PointsBalanceDTO> programs = memberships.stream()
                .map(membership -> new PointsBalanceDTO(
                        membership.getProgramId(),
                        programNames.get(membership.getProgramId()),
                        membership.getPointsBalance()))
                .toList();
        int total = programs.stream()
                .mapToInt(PointsBalanceDTO::points)
                .sum();
        return new PointsSummaryDTO(total, programs);
    }

    @Transactional(readOnly = true)
    public Page<PointsTransactionDTO> getHistory(Long userId, Long programId, TransactionType type, Pageable pageable) {
        checkUserExists(userId);
        Page<PointsTransaction> transactions;
        if (programId != null && type != null) {
            transactions = pointsTransactionRepository.findByUserIdAndProgramIdAndTypeOrderByCreatedAtDesc(userId, programId, type, pageable);
        } else if (programId != null) {
            transactions = pointsTransactionRepository.findByUserIdAndProgramIdOrderByCreatedAtDesc(userId, programId, pageable);
        } else if (type != null) {
            transactions = pointsTransactionRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type, pageable);
        } else {
            transactions = pointsTransactionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }
        return transactions.map(pointsTransactionMapper::toDto);
    }

    @Transactional
    public PointsTransactionDTO earnPoints(Long userId, EarnPointsRequestDTO request) {
        LocalDate today = LocalDate.now();
        checkUserExists(userId);
        Membership membership = resolveMembership(userId, request.programId());
        Long programId = membership.getProgramId();
        LoyaltyProgram program = findActiveProgram(programId, today);
        EarningRule rule = findApplicableRule(request, programId, program, today);
        int points = rule.getPoints();
        String description = rule.getName() + (request.description() != null ? ": " + request.description() : "");
        Optional<Campaign> campaign = campaignService.findActiveCampaign(programId, request.eventType(), today);
        if (campaign.isPresent()) {
            Campaign active = campaign.get();
            points = (int) Math.round(rule.getPoints() * active.getMultiplier()) + active.getExtraPoints();
            description += " (campaign: " + active.getName() + " x" + active.getMultiplier() + ")";
        }
        PointsTransaction transaction = applyTransaction(membership, EARN, points, description, rule.getId(), null);
        return pointsTransactionMapper.toDto(transaction);
    }

    @Transactional
    public PointsTransactionDTO redeemReward(Long userId, RedeemRequestDTO request) {
        LocalDate today = LocalDate.now();
        checkUserExists(userId);
        Reward reward = rewardRepository.findById(request.rewardId()).orElseThrow(
                () -> new NotFoundException("Reward " + request.rewardId() + " not found")
        );
        Membership membership = membershipRepository.findByUserIdAndProgramId(userId, reward.getProgramId()).orElseThrow(
                () -> new ForbiddenException("User " + userId + " is not a member of program " + reward.getProgramId())
        );
        findActiveProgram(reward.getProgramId(), today);
        if (!reward.isAvailableOn(today)) {
            throw new ConflictException("Reward " + reward.getName() + " is not available");
        }
        if (membership.getPointsBalance() < reward.getPointsCost()) {
            throw new InsufficientPointsException("You have " + membership.getPointsBalance() + " points, " + reward.getPointsCost() + " required");
        }
        PointsTransaction transaction = applyTransaction(membership, REDEEM, reward.getPointsCost(), "Redeemed: " + reward.getName(), null, reward.getId());
        if (reward.getAvailableQuantity() != null) {
            reward.decreaseQuantity();
            rewardRepository.save(reward);
        }
        return pointsTransactionMapper.toDto(transaction);
    }

    private void checkUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User " + userId + " not found");
        }
    }

    private LoyaltyProgram findActiveProgram(Long programId, LocalDate today) {
        LoyaltyProgram program = programRepository.findById(programId).orElseThrow(
                () -> new NotFoundException("Program " + programId + " not found")
        );
        if (!program.isActiveOn(today)) {
            throw new ConflictException("Program " + program.getName() + " expired");
        }
        return program;
    }

    private EarningRule findApplicableRule(EarnPointsRequestDTO request, Long programId, LoyaltyProgram program, LocalDate today) {
        EarningRule rule = earningRuleRepository.findByProgramIdAndEventType(programId, request.eventType()).orElseThrow(
                () -> new BusinessException("No rule for event " + request.eventType() + " in program " + program.getName())
        );
        if (!rule.isApplicableOn(today)) {
            throw new ConflictException("Rule " + rule.getName() + " is not active");
        }
        return rule;
    }

    private Membership resolveMembership(Long userId, Long programId) {
        if (programId != null) {
            return membershipRepository.findByUserIdAndProgramId(userId, programId).orElseThrow(
                    () -> new BusinessException("User " + userId + " is not a member of program " + programId));
        }
        List<Membership> memberships = membershipRepository.findByUserId(userId);
        if (memberships.size() != 1) {
            throw new BusinessException("User " + userId + " has " + memberships.size() + " memberships, programId is required");
        }
        return memberships.getFirst();
    }
}
