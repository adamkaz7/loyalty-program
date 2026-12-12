package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.ProgramDTO;
import com.adamkaz7.loyaltyprogram.dto.UserDTO;
import com.adamkaz7.loyaltyprogram.exception.BusinessException;
import com.adamkaz7.loyaltyprogram.exception.ConflictException;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.mapper.ProgramMapper;
import com.adamkaz7.loyaltyprogram.mapper.UserMapper;
import com.adamkaz7.loyaltyprogram.model.LoyaltyProgram;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.User;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MembershipService {
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final ProgramRepository programRepository;
    private final UserMapper userMapper;
    private final ProgramMapper programMapper;

    @Transactional
    public UserDTO joinProgram(Long userId, Long programId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
        LoyaltyProgram program  = programRepository.findById(programId)
                .orElseThrow(() -> new NotFoundException("Program " + programId + " not found"));
        if (!program.isActiveOn(LocalDate.now())) {
            throw new BusinessException("Program " + programId + " is not active");
        }
        if (membershipRepository.existsByUserIdAndProgramId(userId, programId)) {
            throw new ConflictException("User " + userId + " is already a member of program " + programId);
        }
        Membership membership = Membership.builder()
                .userId(userId)
                .programId(programId)
                .joinedAt(LocalDateTime.now())
                .pointsBalance(0)
                .build();
        membershipRepository.save(membership);
        return userMapper.toDto(user, getProgramIds(userId));
    }

    @Transactional(readOnly = true)
    public List<Long> getProgramIds(Long userId) {
        return membershipRepository.findByUserId(userId).stream()
                .map(Membership::getProgramId)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProgramDTO> getUsersPrograms(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("User " + userId + " not found");
        }
        List<Long> programIds = getProgramIds(userId);
        return programRepository.findAllById(programIds).stream()
                .map(programMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserDTO> getProgramUsers(Long programId) {
        if (!programRepository.existsById(programId)) {
            throw new NotFoundException("Program " + programId + " not found");
        }
        List<Long> userIds = membershipRepository.findByProgramId(programId).stream()
                .map(Membership::getUserId)
                .toList();
        Map<Long, List<Long>> programIdsByUser = membershipRepository.findByUserIdIn(userIds).stream()
                .collect(Collectors.groupingBy(
                        Membership::getUserId, Collectors.mapping(Membership::getProgramId, Collectors.toList())));
        return userRepository.findAllById(userIds).stream()
                .map(user -> userMapper.toDto(user, programIdsByUser.get(user.getId())))
                .toList();
    }

    @Transactional
    public void leaveProgram(Long userId, Long programId) {
        Membership membership = membershipRepository.findByUserIdAndProgramId(userId, programId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " is not a member of program " + programId));
        membershipRepository.delete(membership);
    }
}
