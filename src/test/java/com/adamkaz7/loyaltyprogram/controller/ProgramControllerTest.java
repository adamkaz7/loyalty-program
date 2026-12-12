package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.ProgramService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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

@WebMvcTest(ProgramController.class)
public class ProgramControllerTest {
    private static final Long PROGRAM_ID = 1L;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private ProgramService programService;
    private ProgramDTO programDTO;

    @BeforeEach
    void setUp() {
        programDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold",
                "desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void addProgram_ValidDto_ReturnsCreated() throws Exception {
        // given
        when(programService.addProgram(programDTO)).thenReturn(programDTO);
        // when & then
        mockMvc.perform(post("/programs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(programDTO)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(PROGRAM_ID),
                        jsonPath("$.name").value("Gold"),
                        jsonPath("$.startDate").value("2026-01-01")
                );
        verify(programService).addProgram(programDTO);
    }

    @Test
    void getAllPrograms_ProgramsExist_ReturnsOk() throws Exception {
        // given
        when(programService.getAllPrograms(eq(false), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(programDTO)));
        // when & then
        mockMvc.perform(get("/programs"))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].id").value(PROGRAM_ID),
                        jsonPath("$.content[0].name").value("Gold")
                );
        verify(programService).getAllPrograms(eq(false), any(Pageable.class));
    }

    @Test
    void getProgramById_ProgramExists_ReturnsOk() throws Exception {
        // given
        when(programService.getProgramById(PROGRAM_ID)).thenReturn(programDTO);
        // when & then
        mockMvc.perform(get("/programs/{programId}", PROGRAM_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(PROGRAM_ID),
                        jsonPath("$.name").value("Gold"),
                        jsonPath("$.startDate").value("2026-01-01")
                );
        verify(programService).getProgramById(PROGRAM_ID);
    }

    @Test
    void updateProgram_ValidDto_ReturnsOk() throws Exception {
        // given
        ProgramDTO updatedDTO = new ProgramDTO(
                PROGRAM_ID,
                "Gold Plus",
                "new desc",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(programService.updateProgram(PROGRAM_ID, updatedDTO)).thenReturn(updatedDTO);
        // when & then
        mockMvc.perform(put("/programs/{programId}", PROGRAM_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updatedDTO)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.name").value("Gold Plus"),
                        jsonPath("$.description").value("new desc")
                );
        verify(programService).updateProgram(PROGRAM_ID, updatedDTO);
    }

    @Test
    void deleteProgram_ProgramExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/programs/{programId}", PROGRAM_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(programService).deleteProgram(PROGRAM_ID);
    }

    @Test
    void addProgram_NameAlreadyExists_ReturnsConflict() throws Exception {
        // given
        when(programService.addProgram(programDTO)).thenThrow(
                new ConflictException("Program with name Gold already exists"));
        // when & then
        mockMvc.perform(post("/programs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(programDTO)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("Program with name Gold already exists")
                );
        verify(programService).addProgram(programDTO);
    }

    @Test
    void addProgram_BlankName_ReturnsBadRequest() throws Exception {
        // given
        ProgramDTO invalidDTO = new ProgramDTO(null, "", "desc", LocalDate.of(2026, 1, 1), null);
        // when & then
        mockMvc.perform(post("/programs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidDTO)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value("Validation failed"),
                        jsonPath("$.errors.name").exists()
                );
        verify(programService, never()).addProgram(any());
    }

    @Test
    void getProgramById_ProgramDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(programService.getProgramById(PROGRAM_ID)).thenThrow(new NotFoundException("Program 1 not found"));
        // when & then
        mockMvc.perform(get("/programs/{programId}", PROGRAM_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 1 not found")
                );
        verify(programService).getProgramById(PROGRAM_ID);
    }

    @Test
    void deleteProgram_ProgramDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        doThrow(new NotFoundException("Program 1 not found")).when(programService).deleteProgram(PROGRAM_ID);
        // when & then
        mockMvc.perform(delete("/programs/{programId}", PROGRAM_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Program 1 not found")
                );
        verify(programService).deleteProgram(PROGRAM_ID);
    }

    @Test
    void getAllPrograms_UnexpectedError_ReturnsInternalServerError() throws Exception {
        // given
        when(programService.getAllPrograms(eq(false), any(Pageable.class))).thenThrow(
                new RuntimeException("Database connection failed"));
        // when & then
        mockMvc.perform(get("/programs"))
                .andExpectAll(
                        status().isInternalServerError(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(500),
                        jsonPath("$.detail").value("Unknown error")
                );
        verify(programService).getAllPrograms(eq(false), any(Pageable.class));
    }
}
