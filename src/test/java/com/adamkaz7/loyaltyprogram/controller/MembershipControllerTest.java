package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.service.MembershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MembershipController.class)
public class MembershipControllerTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final Long MEMBERSHIP_ID = 100L;

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private MembershipService membershipService;
    private UserDTO userDTO;
    private ProgramDTO programDTO;

    @BeforeEach
    void setUp() {
        userDTO = new UserDTO(
                USER_ID,
                "Jan",
                "Kowalski",
                "jan@example.com",
                LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of(PROGRAM_ID)
        );
        programDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold",
                "desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void joinProgram_ValidData_ReturnsOk() throws Exception {
        // given
        when(membershipService.joinProgram(USER_ID, PROGRAM_ID)).thenReturn(userDTO);
        // when & then
        mockMvc.perform(post("/users/{userId}/programs/{programId}", USER_ID, PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(1),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.programIds[0]").value(10)
                );
        verify(membershipService).joinProgram(USER_ID, PROGRAM_ID);
    }

    @Test
    void getUsersPrograms_UserExists_ReturnsOk() throws Exception {
        // given
        when(membershipService.getUsersPrograms(USER_ID)).thenReturn(List.of(programDTO));
        // when & then
        mockMvc.perform(get("/users/{userId}/programs", USER_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$[0].name").value("Gold")
                );
        verify(membershipService).getUsersPrograms(USER_ID);
    }

    @Test
    void getProgramUsers_ProgramExists_ReturnsOk() throws Exception {
        // given
        when(membershipService.getProgramUsers(PROGRAM_ID)).thenReturn(List.of(userDTO));
        // when & then
        mockMvc.perform(get("/programs/{programId}/users", PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$[0].email").value("jan@example.com")
                );
        verify(membershipService).getProgramUsers(PROGRAM_ID);
    }

    @Test
    void leaveProgram_UserIsMember_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/users/{userId}/programs/{programId}", USER_ID, PROGRAM_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(membershipService).leaveProgram(USER_ID, PROGRAM_ID);
    }

    @Test
    void joinProgram_UserAlreadyMember_ReturnsConflict() throws Exception {
        // given
        when(membershipService.joinProgram(USER_ID, PROGRAM_ID)).thenThrow(
                new ConflictException("User 1 is already a member of program 10")
        );
        // when & then
        mockMvc.perform(post("/users/{userId}/programs/{programId}", USER_ID, PROGRAM_ID))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("User 1 is already a member of program 10")
                );
        verify(membershipService).joinProgram(USER_ID, PROGRAM_ID);
    }
}
