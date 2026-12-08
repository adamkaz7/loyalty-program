package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.dto.UserRegistrationDTO;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.UserMapper;
import com.adamkaz7.loyaltyprogram.model.User;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserServiceTest {
    private static final Long USER_ID = 1L;
    private static final Long PROGRAM_ID = 10L;
    private static final String EMAIL = "jan@example.com";

    private UserRepository userRepository;
    private UserMapper userMapper;
    private UserService userService;
    private MembershipService membershipService;
    private User user;
    private UserRegistrationDTO registrationDTO;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userMapper = mock(UserMapper.class);
        membershipService = mock(MembershipService.class);
        userService = new UserService(userRepository, userMapper, membershipService);
        user = User.builder()
                .id(USER_ID)
                .firstName("Jan")
                .lastName("Kowalski")
                .email(EMAIL)
                .registeredAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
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
    void addUser_ValidDto_ReturnsUserDTO() {
        // given
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(userMapper.toEntity(eq(registrationDTO), any(LocalDateTime.class))).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(userDTO);
        // when
        UserDTO result = userService.addUser(registrationDTO);
        // then
        assertAll(
                () -> assertEquals(userDTO, result),
                () -> verify(membershipService, never()).joinProgram(any(), any()),
                () -> verify(userRepository).save(user)
        );
    }

    @Test
    void addUser_ProgramIdGiven_JoinsProgram() {
        // given
        UserRegistrationDTO dtoWithProgram = new UserRegistrationDTO(
                "Jan",
                "Kowalski",
                EMAIL,
                PROGRAM_ID
        );
        UserDTO userWithProgramDTO = new UserDTO(
                USER_ID,
                "Jan",
                "Kowalski",
                EMAIL,
                LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of(PROGRAM_ID)
        );
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(userMapper.toEntity(eq(dtoWithProgram), any(LocalDateTime.class))).thenReturn(user);
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of(PROGRAM_ID));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toDto(user, List.of(PROGRAM_ID))).thenReturn(userWithProgramDTO);
        // when
        UserDTO result = userService.addUser(dtoWithProgram);
        // then
        assertAll(
                () -> assertEquals(userWithProgramDTO, result),
                () -> verify(membershipService).joinProgram(USER_ID, PROGRAM_ID)
        );
    }

    @Test
    void getAllUsers_EmailGiven_ReturnsUsersByEmail() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.findByEmail(EMAIL, pageable)).thenReturn(new PageImpl<>(List.of(user)));
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(userDTO);
        // when
        Page<UserDTO> result = userService.getAllUsers(null, EMAIL, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(userDTO), result.getContent()),
                () -> verify(userRepository).findByEmail(EMAIL, pageable),
                () -> verify(userRepository, never()).findByLastNameContainingIgnoreCase(any(), any()),
                () -> verify(userRepository, never()).findAll(any(Pageable.class))
        );
    }

    @Test
    void getAllUsers_LastNameGiven_ReturnsUsersByLastName() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.findByLastNameContainingIgnoreCase("Kowalski", pageable)).thenReturn(new PageImpl<>(List.of(user)));
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(userDTO);
        // when
        Page<UserDTO> result = userService.getAllUsers("Kowalski", null, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(userDTO), result.getContent()),
                () -> verify(userRepository).findByLastNameContainingIgnoreCase("Kowalski", pageable),
                () -> verify(userRepository, never()).findByEmail(any(), any()),
                () -> verify(userRepository, never()).findAll(any(Pageable.class))
        );
    }

    @Test
    void getAllUsers_NoFilters_ReturnsAllUsers() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(user)));
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(userDTO);
        // when
        Page<UserDTO> result = userService.getAllUsers(null, null, pageable);
        // then
        assertAll(
                () -> assertEquals(List.of(userDTO), result.getContent()),
                () -> verify(userRepository).findAll(pageable),
                () -> verify(userRepository, never()).findByEmail(any(), any())
        );
    }

    @Test
    void getUserById_UserExists_ReturnsUserDTO() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(userDTO);
        // when
        UserDTO result = userService.getUserById(USER_ID);
        // then
        assertEquals(userDTO, result);
    }

    @Test
    void updateUser_ValidDto_ReturnsUpdatedUserDTO() {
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
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("anna@example.com", USER_ID)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);
        when(membershipService.getProgramIds(USER_ID)).thenReturn(List.of());
        when(userMapper.toDto(user, List.of())).thenReturn(updatedUserDTO);
        // when
        UserDTO result = userService.updateUser(USER_ID, updatedRegistrationDTO);
        // then
        assertAll(
                () -> assertEquals(updatedUserDTO, result),
                () -> assertEquals("Nowak", user.getLastName()),
                () -> assertEquals("anna@example.com", user.getEmail()),
                () -> assertEquals("Anna", user.getFirstName()),
                () -> verify(userRepository).save(user)
        );
    }

    @Test
    void deleteUser_UserExists_DeletesUser() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        // when
        userService.deleteUser(USER_ID);
        // then
        verify(userRepository).delete(user);
    }

    @Test
    void addUser_EmailAlreadyExists_ThrowsConflictException() {
        // given
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> userService.addUser(registrationDTO)
        );
        assertAll(
                () -> assertEquals("User with email jan@example.com already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> verify(userRepository, never()).save(any())
        );
    }

    @Test
    void getUserById_UserDoesNotExist_ThrowsNotFoundException() {
        // given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());
        // when & then
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> userService.getUserById(USER_ID)
        );
        assertAll(
                () -> assertEquals("User 1 not found", exception.getMessage()),
                () -> assertEquals(HttpStatus.NOT_FOUND, exception.getStatus())
        );
    }

    @Test
    void updateUser_EmailTakenByOtherUser_ThrowsConflictException() {
        // given
        UserRegistrationDTO updatedRegistrationDTO = new UserRegistrationDTO(
                "Anna", "Nowak", "anna@example.com", null
        );
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("anna@example.com", USER_ID)).thenReturn(true);
        // when & then
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> userService.updateUser(USER_ID, updatedRegistrationDTO));
        assertAll(
                () -> assertEquals("User with email anna@example.com already exists", exception.getMessage()),
                () -> assertEquals(HttpStatus.CONFLICT, exception.getStatus()),
                () -> assertEquals(EMAIL, user.getEmail()),
                () -> verify(userRepository, never()).save(any())
        );
    }
}
