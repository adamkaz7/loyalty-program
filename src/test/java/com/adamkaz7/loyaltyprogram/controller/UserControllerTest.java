package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.dto.UserRegistrationDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.service.UserService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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

@WebMvcTest(UserController.class)
public class UserControllerTest {
    private static final Long USER_ID = 1L;
    private static final String EMAIL = "jan@example.com";
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @MockitoBean
    private UserService userService;
    private UserRegistrationDTO registrationDTO;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        registrationDTO = new UserRegistrationDTO("Jan", "Kowalski", EMAIL, null);
        userDTO = new UserDTO(
                USER_ID,
                "Jan",
                "Kowalski",
                EMAIL,
                LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of()
        );
    }

    @Test
    void addUser_ValidDto_ReturnsCreated() throws Exception {
        // given
        when(userService.addUser(registrationDTO)).thenReturn(userDTO);
        // when & then
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(registrationDTO)))
                .andExpectAll(
                        status().isCreated(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(USER_ID),
                        jsonPath("$.firstName").value("Jan"),
                        jsonPath("$.email").value(EMAIL),
                        jsonPath("$.registeredAt").exists()
                );
        verify(userService).addUser(registrationDTO);
    }

    @Test
    void getAllUsers_EmailGiven_ReturnsOk() throws Exception {
        // given
        when(userService.getAllUsers(isNull(), eq(EMAIL), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(userDTO)));
        // when & then
        mockMvc.perform(get("/users")
                        .param("email", EMAIL))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].email").value(EMAIL)
                );
        verify(userService).getAllUsers(isNull(), eq(EMAIL), any(Pageable.class));
    }

    @Test
    void getUserById_UserExists_ReturnsOk() throws Exception {
        // given
        when(userService.getUserById(USER_ID)).thenReturn(userDTO);
        // when & then
        mockMvc.perform(get("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(USER_ID),
                        jsonPath("$.email").value(EMAIL)
                );
        verify(userService).getUserById(USER_ID);
    }

    @Test
    void updateUser_ValidDto_ReturnsOk() throws Exception {
        // given
        UserRegistrationDTO updatedRegistrationDTO = new UserRegistrationDTO("Anna", "Nowak", "anna@example.com", null);
        UserDTO updatedUserDTO = new UserDTO(
                USER_ID,
                "Anna",
                "Nowak",
                "anna@example.com",
                LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of()
        );
        when(userService.updateUser(USER_ID, updatedRegistrationDTO)).thenReturn(updatedUserDTO);
        // when & then
        mockMvc.perform(put("/users/{userId}", USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updatedRegistrationDTO)))
                .andExpectAll(
                        status().isOk(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON),
                        jsonPath("$.lastName").value("Nowak"),
                        jsonPath("$.email").value("anna@example.com")
                );
        verify(userService).updateUser(USER_ID, updatedRegistrationDTO);
    }

    @Test
    void deleteUser_UserExists_ReturnsNoContent() throws Exception {
        // when & then
        mockMvc.perform(delete("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isNoContent(),
                        content().string("")
                );
        verify(userService).deleteUser(USER_ID);
    }

    @Test
    void addUser_EmailAlreadyExists_ReturnsConflict() throws Exception {
        // given
        when(userService.addUser(registrationDTO)).thenThrow(
                new ConflictException("User with email jan@example.com already exists")
        );
        // when & then
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(registrationDTO)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("User with email jan@example.com already exists")
                );
        verify(userService).addUser(registrationDTO);
    }

    @Test
    void addUser_InvalidEmail_ReturnsBadRequest() throws Exception {
        // given
        UserRegistrationDTO invalidDTO = new UserRegistrationDTO("Jan", "Kowalski", "not-an-email", null);
        // when & then
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidDTO)))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(400),
                        jsonPath("$.detail").value("Validation failed"),
                        jsonPath("$.errors.email").exists()
                );
        verify(userService, never()).addUser(any());
    }

    @Test
    void getUserById_UserDoesNotExist_ReturnsNotFound() throws Exception {
        // given
        when(userService.getUserById(USER_ID)).thenThrow(new NotFoundException("User 1 not found"));
        // when & then
        mockMvc.perform(get("/users/{userId}", USER_ID))
                .andExpectAll(
                        status().isNotFound(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("User 1 not found")
                );
        verify(userService).getUserById(USER_ID);
    }
}
