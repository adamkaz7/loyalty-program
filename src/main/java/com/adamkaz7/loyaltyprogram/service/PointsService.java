package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.PointsBalanceDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsSummaryDTO;
import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.PointsTransactionMapper;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.PointsTransaction;
import com.adamkaz7.loyaltyprogram.model.TransactionType;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.PointsTransactionRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PointsService {
    private final PointsTransactionRepository pointsTransactionRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final ProgramRepository programRepository;
    private final PointsTransactionMapper pointsTransactionMapper;

    @Transactional
    public PointsTransaction applyTransaction(
            Membership membership,
            TransactionType type,
            int points,
            String description,
            Long earningRuleId,
            Long rewardId
    ) {
        int signedPoints = type == TransactionType.REDEEM ? -points : points;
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
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User " + userId + " not found");
        }
        List<Membership> memberships = membershipRepository.findByUserId(userId);
        List<Long> programIds = memberships.stream()
                .map(Membership::getProgramId)
                .toList();
        Map<Long, String> programNames = programRepository.findAllById(programIds).stream()
                .collect(Collectors.toMap(LoyaltyProgram::getId, LoyaltyProgram::getName));
        List<PointsBalanceDTO> programs = memberships.stream()
                .map(m -> new PointsBalanceDTO(
                        m.getProgramId(),
                        programNames.get(m.getProgramId()),
                        m.getPointsBalance()))
                .toList();
        int total = programs.stream()
                .mapToInt(PointsBalanceDTO::points)
                .sum();
        return new PointsSummaryDTO(total, programs);
    }

    @Transactional(readOnly = true)
    public Page<PointsTransactionDTO> getHistory(Long userId, Long programId, TransactionType type, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User " + userId + " not found");
        }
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
}
