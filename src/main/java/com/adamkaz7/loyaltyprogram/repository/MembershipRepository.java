package com.adamkaz7.loyaltyprogram.repository;

import com.adamkaz7.loyaltyprogram.model.Membership;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipRepository extends JpaRepository<Membership, Long> {
    List<Membership> findByUserId(Long userId);
    List<Membership> findByProgramId(Long programId);
    Optional<Membership> findByUserIdAndProgramId(Long userId, Long programId);
    boolean existsByUserIdAndProgramId(Long userId, Long programId);
    boolean existsByProgramId(Long programId);
    List<Membership> findByProgramIdOrderByPointsBalanceDesc(Long programId, Pageable pageable);
    List<Membership> findByUserIdIn(List<Long> userIds);
}
