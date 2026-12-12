package com.adamkaz7.loyaltyprogram.model;

import com.adamkaz7.loyaltyprogram.dto.CampaignDTO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@ToString
@Entity
@Table(name = "CAMPAIGNS")
public class Campaign {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    private String description;
    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;
    @Column(nullable = false)
    private Double multiplier;
    @Column(nullable = false)
    private Integer extraPoints;
    @Enumerated(EnumType.STRING)
    private EarningEventType eventType;
    private Long programId;

    public void updateCampaign(CampaignDTO dto) {
        this.name = dto.name();
        this.description = dto.description();
        this.startDate = dto.startDate();
        this.endDate = dto.endDate();
        this.multiplier = dto.multiplier();
        this.extraPoints = dto.extraPoints();
        this.eventType = dto.eventType();
        this.programId = dto.programId();
    }

    public boolean appliesTo(Long programId, EarningEventType eventType) {
        return (this.programId == null || this.programId.equals(programId)) &&
                (this.eventType == null || this.eventType == eventType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Campaign campaign)) return false;
        return id != null && id.equals(campaign.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
