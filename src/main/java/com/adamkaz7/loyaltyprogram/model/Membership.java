package com.adamkaz7.loyaltyprogram.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@ToString
@Entity
@Table(name = "MEMBERSHIPS", uniqueConstraints = @UniqueConstraint(columnNames = {"USER_ID", "PROGRAM_ID"}))
public class Membership {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "USER_ID", nullable = false)
    private Long userId;
    @Column(name = "PROGRAM_ID", nullable = false)
    private Long programId;
    @Column(nullable = false)
    private LocalDateTime joinedAt;
    @Column(nullable = false)
    private Integer pointsBalance;

    public void changeBalance(int points) {
        this.pointsBalance += points;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Membership membership)) return false;
        return id != null && id.equals(membership.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
