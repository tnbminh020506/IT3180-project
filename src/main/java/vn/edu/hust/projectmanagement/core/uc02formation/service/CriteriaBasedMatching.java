package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;

/** Bổ sung người cho các đơn trước, rồi ghép người còn lại. Cùng dữ liệu luôn cho cùng kết quả. */
@Component
public class CriteriaBasedMatching implements ITeamFormationStrategy {

    private static final double REQUIRED_ROLE = 4;
    private static final double NEW_ROLE = 2;

    @Override
    public List<TeamAllocation> create(List<MatchingItem> items, MatchingCriteria criteria) {
        double average = items.stream().mapToDouble(MatchingItem::competency).average().orElse(0);
        Map<String, List<MatchingItem>> applications = new TreeMap<>();
        List<MatchingItem> free = new ArrayList<>();
        for (MatchingItem item : items) {
            String applicationId = item.registration().applicationId();
            if (applicationId == null) {
                free.add(item);
            } else {
                applications.computeIfAbsent(applicationId, id -> new ArrayList<>()).add(item);
            }
        }
        free.sort(Comparator.comparingDouble(MatchingItem::competency).reversed()
                .thenComparing(item -> item.registration().studentId()));

        List<List<MatchingItem>> teams = new ArrayList<>();
        List<List<MatchingItem>> seeds = new ArrayList<>(applications.values());
        // Đơn gần đủ người được bổ sung trước để có nhiều nhóm hoàn chỉnh nhất.
        seeds.sort(Comparator.<List<MatchingItem>>comparingInt(List::size).reversed());
        for (List<MatchingItem> seed : seeds) {
            // Đơn quá quy mô vẫn giữ nguyên để bước kiểm tra báo lỗi cho quản lý.
            if (criteria.size() - seed.size() <= free.size()) {
                fill(seed, free, criteria, average);
                teams.add(seed);
            }
        }
        while (free.size() >= criteria.size()) {
            List<MatchingItem> team = new ArrayList<>(List.of(free.removeFirst()));
            fill(team, free, criteria, average);
            teams.add(team);
        }
        return allocate(items, teams);
    }

    private static List<TeamAllocation> allocate(List<MatchingItem> items, List<List<MatchingItem>> teams) {
        return items.stream().map(item -> {
            String name = null;
            for (int i = 0; i < teams.size(); i++) {
                if (teams.get(i).contains(item)) {
                    name = "Nhóm %02d".formatted(i + 1);
                }
            }
            return new TeamAllocation(item.registration().id(), name, item.registration().preferredRole());
        }).toList();
    }

    private static void fill(
            List<MatchingItem> team, List<MatchingItem> free, MatchingCriteria criteria, double average) {
        while (team.size() < criteria.size()) {
            MatchingItem best = free.getFirst();
            for (MatchingItem candidate : free) {
                if (fit(team, candidate, criteria, average) > fit(team, best, criteria, average)) {
                    best = candidate;
                }
            }
            team.add(best);
            free.remove(best);
        }
    }

    /** Đề tài và độ lệch năng lực cộng lại không vượt quá một vai trò mới, nên vai trò luôn được ưu tiên. */
    private static double fit(
            List<MatchingItem> team, MatchingItem candidate, MatchingCriteria criteria, double average) {
        String role = candidate.registration().preferredRole();
        double score = 0;
        if (team.stream().noneMatch(member -> member.registration().preferredRole().equals(role))) {
            score += criteria.requiredRoles().contains(role) ? REQUIRED_ROLE : NEW_ROLE;
        }
        score += topicFit(team, candidate.registration().preferredTopicId());
        double total = team.stream().mapToDouble(MatchingItem::competency).sum() + candidate.competency();
        return score - Math.abs(total / (team.size() + 1) - average);
    }

    private static double topicFit(List<MatchingItem> team, String topicId) {
        List<String> topics = team.stream().map(member -> member.registration().preferredTopicId())
                .filter(Objects::nonNull).toList();
        if (topicId == null || topics.isEmpty()) {
            return 0.5;
        }
        return topics.contains(topicId) ? 1 : 0;
    }
}
