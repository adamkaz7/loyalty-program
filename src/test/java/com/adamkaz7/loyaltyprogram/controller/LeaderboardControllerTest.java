package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.LeaderboardEntryDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.LeaderboardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LeaderboardController.class)
public class LeaderboardControllerTest {
    private static final Long PROGRAM_ID = 10L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LeaderboardService leaderboardService;

    private List<LeaderboardEntryDTO> entries;

    @BeforeEach
    void setUp() {
        entries = List.of(
                new LeaderboardEntryDTO(1, 1L, "Anna", "Nowak", 510),
                new LeaderboardEntryDTO(2, 2L, "Jan", "Kowalski", 200));
    }

    @Test
    void getProgramLeaderboard_ExistingProgram_ReturnsOk() throws Exception {
        // given
        when(leaderboardService.getProgramLeaderboard(PROGRAM_ID, 10)).thenReturn(entries);
        // when & then
        mockMvc.perform(get("/programs/{programId}/leaderboard", PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].position").value(1),
                        jsonPath("$[0].firstName").value("Anna"),
                        jsonPath("$[0].points").value(510)
                );
        verify(leaderboardService).getProgramLeaderboard(PROGRAM_ID, 10);
    }

    @Test
    void getGlobalLeaderboard_NoTop_UsesDefaultTen() throws Exception {
        // given
        when(leaderboardService.getGlobalLeaderboard(10)).thenReturn(entries);
        // when & then
        mockMvc.perform(get("/leaderboard"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[1].firstName").value("Jan")
                );
        verify(leaderboardService).getGlobalLeaderboard(10);
    }

    @Test
    void getGlobalLeaderboard_TopTooHigh_ReturnsBadRequest() throws Exception {
        // when & then
        mockMvc.perform(get("/leaderboard")
                        .param("top", "500"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value("Invalid request parameter")
                );
        verify(leaderboardService, never()).getGlobalLeaderboard(anyInt());
    }

    @Test
    void getProgramLeaderboard_ProgramNotFound_ReturnsNotFound() throws Exception {
        // given
        when(leaderboardService.getProgramLeaderboard(PROGRAM_ID, 10)).thenThrow(new NotFoundException("Program 10 not found"));
        // when & then
        mockMvc.perform(get("/programs/{programId}/leaderboard", PROGRAM_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 10 not found")
                );
        verify(leaderboardService).getProgramLeaderboard(PROGRAM_ID, 10);
    }
}
