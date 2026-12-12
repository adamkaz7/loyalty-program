package com.adamkaz7.loyaltyprogram.controller;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.service.MembershipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Memberships", description = "Memberships management")
@RestController
@RequiredArgsConstructor
public class MembershipController {
    private final MembershipService membershipService;

    @Operation(summary = "Add user to program")
    @ApiResponse(responseCode = "200", description = "Program joined")
    @PostMapping("/users/{userId}/programs/{programId}")
    public UserDTO joinProgram(@PathVariable Long userId, @PathVariable Long programId) {
        return membershipService.joinProgram(userId, programId);
    }

    @Operation(summary = "Get user's programs")
    @ApiResponse(responseCode = "200", description = "Memberships list")
    @GetMapping("/users/{userId}/programs")
    public List<ProgramDTO> getUsersPrograms(@PathVariable Long userId) {
        return membershipService.getUsersPrograms(userId);
    }

    @Operation(summary = "Get program's users")
    @ApiResponse(responseCode = "200", description = "Membership found")
    @GetMapping("/programs/{programId}/users")
    public List<UserDTO> getProgramUsers(@PathVariable Long programId) {
        return membershipService.getProgramUsers(programId);
    }

    @Operation(summary = "Remove user from program")
    @ApiResponse(responseCode = "204", description = "User removed from program")
    @DeleteMapping("/users/{userId}/programs/{programId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveProgram(@PathVariable Long userId, @PathVariable Long programId) {
        membershipService.leaveProgram(userId, programId);
    }
}
