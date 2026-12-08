package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.CampaignDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.CampaignService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static com.adamkaz7.loyaltyprogram.model.EarningEventType.PURCHASE;
import static com.adamkaz7.loyaltyprogram.model.EarningEventType.REVIEW;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CampaignController.class)
public class CampaignControllerTest {
    private static final Long CAMPAIGN_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private CampaignService campaignService;
    private CampaignDTO campaignDTO;

    @BeforeEach
    void setUp() {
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
    void addCampaign_ValidDto_ReturnsCreated() throws Exception {
        // given
        when(campaignService.addCampaign(campaignDTO)).thenReturn(campaignDTO);
        // when & then
        mockMvc.perform(post("/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(campaignDTO)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(CAMPAIGN_ID),
                        jsonPath("$.name").value("Christmas"),
                        jsonPath("$.multiplier").value(2.0),
                        jsonPath("$.eventType").value("PURCHASE"),
                        jsonPath("$.programId").value(PROGRAM_ID)
                );
        verify(campaignService).addCampaign(campaignDTO);
    }

    @Test
    void getAllCampaigns_CampaignsExist_ReturnsOk() throws Exception {
        // given
        when(campaignService.getAllCampaigns(eq(false), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(campaignDTO)));
        // when & then
        mockMvc.perform(get("/campaigns"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].name").value("Christmas")
                );
        verify(campaignService).getAllCampaigns(eq(false), any(Pageable.class));
    }

    @Test
    void getCampaignById_CampaignExists_ReturnsOk() throws Exception {
        // given
        when(campaignService.getCampaignById(CAMPAIGN_ID)).thenReturn(campaignDTO);
        // when & then
        mockMvc.perform(get("/campaigns/{campaignId}", CAMPAIGN_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(CAMPAIGN_ID),
                        jsonPath("$.name").value("Christmas")
                );
        verify(campaignService).getCampaignById(CAMPAIGN_ID);
    }

    @Test
    void updateCampaign_ValidDto_ReturnsOk() throws Exception {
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
        when(campaignService.updateCampaign(CAMPAIGN_ID, updateDto)).thenReturn(updateDto);
        // when & then
        mockMvc.perform(put("/campaigns/{campaignId}", CAMPAIGN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateDto)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.name").value("New year"),
                        jsonPath("$.multiplier").value(3.0)
                );
        verify(campaignService).updateCampaign(CAMPAIGN_ID, updateDto);
    }

    @Test
    void deleteCampaign_CampaignExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/campaigns/{campaignId}", CAMPAIGN_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(campaignService).deleteCampaign(CAMPAIGN_ID);
    }

    @Test
    void addCampaign_ProgramDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(campaignService.addCampaign(campaignDTO)).thenThrow(
                new NotFoundException("Program 10 not found")
        );
        // when & then
        mockMvc.perform(post("/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(campaignDTO)))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 10 not found")
                );
        verify(campaignService).addCampaign(campaignDTO);
    }

    @Test
    void getCampaignById_CampaignDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(campaignService.getCampaignById(CAMPAIGN_ID)).thenThrow(
                new NotFoundException("Campaign 1 not found")
        );
        // when & then
        mockMvc.perform(get("/campaigns/{campaignId}", CAMPAIGN_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Campaign 1 not found")
                );
        verify(campaignService).getCampaignById(CAMPAIGN_ID);
    }

    @Test
    void addCampaign_MultiplierBelowMinimum_ReturnsBadRequest() throws Exception {
        // given
        CampaignDTO invalidDTO = new CampaignDTO(
                CAMPAIGN_ID,
                "Christmas",
                "Double points",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                0.5,
                50,
                REVIEW,
                PROGRAM_ID
        );
        // when & then
        mockMvc.perform(post("/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidDTO)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value("Validation failed"),
                        jsonPath("$.errors.multiplier").exists()
                );
        verify(campaignService, never()).addCampaign(any());
    }
}
