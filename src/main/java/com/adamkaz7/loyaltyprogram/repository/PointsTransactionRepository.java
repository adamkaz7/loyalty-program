package com.adamkaz7.loyaltyprogram.repository;

import com.adamkaz7.loyaltyprogram.model.PointsTransaction;
import com.adamkaz7.loyaltyprogram.model.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsTransactionRepository extends JpaRepository<PointsTransaction, Long> {
    Page<PointsTransaction> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    Page<PointsTransaction> findByUserIdAndProgramIdOrderByCreatedAtDesc(Long userId, Long programId, Pageable pageable);
    Page<PointsTransaction> findByUserIdAndTypeOrderByCreatedAtDesc(Long userId, TransactionType type, Pageable pageable);
    Page<PointsTransaction> findByUserIdAndProgramIdAndTypeOrderByCreatedAtDesc(Long userId, Long programId, TransactionType type, Pageable pageable);
}
