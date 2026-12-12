package com.adamkaz7.loyaltyprogram.service;

import com.adamkaz7.loyaltyprogram.dto.LeaderboardEntryDTO;
import com.adamkaz7.loyaltyprogram.exception.NotFoundException;
import com.adamkaz7.loyaltyprogram.model.Membership;
import com.adamkaz7.loyaltyprogram.model.User;
import com.adamkaz7.loyaltyprogram.repository.MembershipRepository;
import com.adamkaz7.loyaltyprogram.repository.ProgramRepository;
import com.adamkaz7.loyaltyprogram.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LeaderboardService {
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final ProgramRepository programRepository;

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getProgramLeaderboard(Long programId, int top) {
        if (!programRepository.existsById(programId)) {
            throw new NotFoundException("Program " + programId + " not found");
        }
        List<Membership> memberships = membershipRepository.findByProgramIdOrderByPointsBalanceDesc(
                programId, PageRequest.of(0, top));
        List<Long> userIds = memberships.stream()
                .map(Membership::getUserId)
                .toList();
        Map<Long, Integer> pointsByUser = memberships.stream()
                .collect(Collectors.toMap(Membership::getUserId, Membership::getPointsBalance));
        return buildLeaderboard(userIds, pointsByUser);
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getGlobalLeaderboard(int top) {
        Map<Long, Integer> pointsByUser = membershipRepository.findAll().stream()
                .collect(Collectors.groupingBy(Membership::getUserId,
                        Collectors.summingInt(Membership::getPointsBalance)));
        List<Long> topUserIds = pointsByUser.keySet().stream()
                .sorted((a, b) -> Integer.compare(pointsByUser.get(b), pointsByUser.get(a)))
                .limit(top)
                .toList();
        return buildLeaderboard(topUserIds, pointsByUser);
    }

    private List<LeaderboardEntryDTO> buildLeaderboard(List<Long> userIds, Map<Long, Integer> pointsByUser) {
        Map<Long, User> userById = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        List<LeaderboardEntryDTO> result = new ArrayList<>();
        for (int i = 0; i < userIds.size(); i++) {
            Long userId = userIds.get(i);
            User user = userById.get(userId);
            result.add(toEntry(i + 1, user, pointsByUser.get(userId)));
        }
        return result;
    }

    private LeaderboardEntryDTO toEntry(int position, User user, int points) {
        return new LeaderboardEntryDTO(position, user.getId(), user.getFirstName(), user.getLastName(), points);
    }
}
