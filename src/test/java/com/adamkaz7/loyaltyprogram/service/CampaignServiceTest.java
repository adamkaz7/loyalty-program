package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.CampaignDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.CampaignMapper;
import com.adamkaz7.loyaltyprogram.model.Campaign;
import com.adamkaz7.loyaltyprogram.repository.CampaignRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.EarningEventType.REVIEW;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CampaignServiceTest {
    private static final Long CAMPAIGN_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private CampaignRepository campaignRepository;
    private ProgramRepository programRepository;
    private CampaignMapper campaignMapper;
    private CampaignService campaignService;
    private Campaign campaign;
    private CampaignDTO campaignDTO;

    @BeforeEach
    void setUp() {
        campaignRepository = mock(CampaignRepository.class);
        programRepository = mock(ProgramRepository.class);
        campaignMapper = mock(CampaignMapper.class);
        campaignService = new CampaignService(campaignRepository, campaignMapper, programRepository);
        campaign = Campaign.builder()
                .id(CAMPAIGN_ID)
                .name("Christmas")
                .description("Double points")
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .multiplier(2.0)
                .extraPoints(50)
                .eventType(PURCHASE)
                .programId(PROGRAM_ID)
                .build();
        campaignDTO = new CampaignDTO(
                CAMPAIGN_ID,
                "Christmas",
                "Double points",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                2.0,
                50,
                PURCHASE,
                PROGRAM_ID
        );
    }

    @Test
    void addCampaign_ValidDto_ReturnsCampaignDTO() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(campaignMapper.toEntity(campaignDTO)).thenReturn(campaign);
        when(campaignRepository.save(campaign)).thenReturn(campaign);
        when(campaignMapper.toDto(campaign)).thenReturn(campaignDTO);
        // when
        CampaignDTO result = campaignService.addCampaign(campaignDTO);
        // then
        assertAll(
                () -> assertEquals(campaignDTO, result),
                () -> verify(campaignRepository).save(campaign)
        );
    }

    @Test
    void getAllCampaigns_ActiveFalse_ReturnsAllCampaigns() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(campaignRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(campaign)));
        when(campaignMapper.toDto(campaign)).thenReturn(campaignDTO);
        // when
        Page<CampaignDTO> result = campaignService.getAllCampaigns(false, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(campaignDTO), result.getContent()),
                () -> verify(campaignRepository).findAll(pageable)
        );
    }

    @Test
    void getAllCampaigns_ActiveTrue_ReturnsActiveCampaigns() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(campaignRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(
                any(LocalDate.class), any(LocalDate.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(campaign)));
        when(campaignMapper.toDto(campaign)).thenReturn(campaignDTO);
        // when
        Page<CampaignDTO> result = campaignService.getAllCampaigns(true, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(campaignDTO), result.getContent()),
                () -> verify(campaignRepository, never()).findAll(any(Pageable.class))
        );
    }

    @Test
    void getCampaignById_CampaignExists_ReturnsCampaignDTO() {
        // given
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
        when(campaignMapper.toDto(campaign)).thenReturn(campaignDTO);
        // when
        CampaignDTO result = campaignService.getCampaignById(CAMPAIGN_ID);
        // then
        assertEquals(campaignDTO, result);
    }

    @Test
    void updateCampaign_ValidDto_ReturnsUpdatedCampaignDTO() {
        // given
        CampaignDTO updateDto = new CampaignDTO(
                CAMPAIGN_ID,
                "New year",
                "Triple points",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                3.0,
                100,
                REVIEW,
                PROGRAM_ID
        );
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        when(campaignRepository.save(campaign)).thenReturn(campaign);
        when(campaignMapper.toDto(campaign)).thenReturn(updateDto);
        // when
        CampaignDTO result = campaignService.updateCampaign(CAMPAIGN_ID, updateDto);
        // then
        assertAll(
                () -> assertEquals(updateDto, result),
                () -> assertEquals("New year", campaign.getName()),
                () -> assertEquals(3.0, campaign.getMultiplier()),
                () -> assertEquals(REVIEW, campaign.getEventType()),
                () -> verify(campaignRepository).save(campaign)
        );
    }

    @Test
    void deleteCampaign_CampaignExists_DeletesCampaign() {
        // given
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
        // when
        campaignService.deleteCampaign(CAMPAIGN_ID);
        // then
        verify(campaignRepository).delete(campaign);
    }

    @Test
    void addCampaign_CampaignDoesNotExists_ThrowsNotFoundException() {
        // given
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(false);
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> campaignService.addCampaign(campaignDTO)
        );
        assertAll(
                () -> assertEquals("Program 10 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus()),
                () -> verify(campaignRepository, never()).save(any())
        );
    }

    @Test
    void addCampaign_EndDateBeforeStartDate_ThrowsBusinessException() {
        // given
        CampaignDTO invalidDTO = new CampaignDTO(
                CAMPAIGN_ID,
                "Christmas",
                "Double points",
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 12, 1),
                2.0,
                50,
                PURCHASE,
                PROGRAM_ID
        );
        when(programRepository.existsById(PROGRAM_ID)).thenReturn(true);
        // when & then
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> campaignService.addCampaign(invalidDTO)
        );
        assertAll(
                () -> assertEquals("End date cannot be before start date", exception.getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus()),
                () -> verify(campaignRepository, never()).save(any())
        );
    }

    @Test
    void getCampaignById_CampaignDoesNotExists_ThrowsNotFoundException() {
        // given
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> campaignService.getCampaignById(CAMPAIGN_ID)
        );
        assertAll(
                () -> assertEquals("Campaign 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }
}
