package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.CampaignDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.CampaignMapper;
import com.adamkaz7.loyaltyprogram.model.Campaign;
import com.adamkaz7.loyaltyprogram.model.EarningEventType;
import com.adamkaz7.loyaltyprogram.repository.CampaignRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CampaignService {
    private final CampaignRepository campaignRepository;
    private final CampaignMapper campaignMapper;
    private final ProgramRepository programRepository;

    @Transactional
    public CampaignDTO addCampaign(CampaignDTO dto) {
        validateProgram(dto.programId());
        validateDates(dto.startDate(), dto.endDate());
        Campaign campaign = campaignMapper.toEntity(dto);
        campaign = campaignRepository.save(campaign);
        return campaignMapper.toDto(campaign);
    }

    @Transactional(readOnly = true)
    public Page<CampaignDTO> getAllCampaigns(boolean active, Pageable pageable) {
        Page<Campaign> campaigns = active
                ? campaignRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate.now(), LocalDate.now(), pageable)
                : campaignRepository.findAll(pageable);
        return campaigns.map(campaignMapper::toDto);
    }

    @Transactional(readOnly = true)
    public CampaignDTO getCampaignById(Long campaignId) {
        Campaign campaign = findCampaignById(campaignId);
        return campaignMapper.toDto(campaign);
    }

    @Transactional(readOnly = true)
    public Optional<Campaign> findActiveCampaign(Long programId, EarningEventType eventType, LocalDate date) {
        return campaignRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date).stream()
                .filter(campaign -> campaign.appliesTo(programId, eventType))
                .max(Comparator.comparing(Campaign::getMultiplier));
    }

    @Transactional
    public CampaignDTO updateCampaign(Long campaignId, CampaignDTO dto) {
        Campaign campaign = findCampaignById(campaignId);
        validateProgram(dto.programId());
        validateDates(dto.startDate(), dto.endDate());
        campaign.updateCampaign(dto);
        campaign = campaignRepository.save(campaign);
        return campaignMapper.toDto(campaign);
    }

    @Transactional
    public void deleteCampaign(Long campaignId) {
        Campaign campaign = findCampaignById(campaignId);
        campaignRepository.delete(campaign);
    }

    private void validateProgram(Long programId) {
        if (programId != null && !programRepository.existsById(programId)) {
            throw new NotFoundException("Program " + programId + " not found");
        }
    }

    private Campaign findCampaignById(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NotFoundException("Campaign " + campaignId + " not found"));
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException("End date cannot be before start date");
        }
    }
}
