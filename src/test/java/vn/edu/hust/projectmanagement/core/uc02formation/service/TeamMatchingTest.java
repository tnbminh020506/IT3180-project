package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.service.IFitAnalyzer.FitScore;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ITeamFormationStrategy.MatchingItem;

class TeamMatchingTest {

    private static final MatchingCriteria PAIRS = new MatchingCriteria(2, List.of());
    private final CriteriaBasedMatching strategy = new CriteriaBasedMatching();

    @Test
    @DisplayName("Ghép vai trò khác nhau và để người lẻ vào danh sách chờ")
    void combinesDifferentRoles() {
        var items = List.of(item("a", "Backend", null, null, 0.9), item("b", "Backend", null, null, 0.8),
                item("c", "Frontend", null, null, 0.2), item("d", "Frontend", null, null, 0.1),
                item("e", "Frontend", null, null, 0));

        var teams = teams(items, PAIRS);

        assertEquals(2, teams.size());
        teams.values().forEach(roles -> assertEquals(List.of("Backend", "Frontend"), roles));
    }

    @Test
    @DisplayName("Giữ nguyên các đơn và chỉ bổ sung người còn thiếu")
    void keepsApplications() {
        var criteria = new MatchingCriteria(3, List.of());
        var items = List.of(item("a", "Backend", "app", null, 0.5), item("b", "Frontend", "app", null, 0.5),
                item("c", "Backend", null, null, 0.9), item("d", "BA", null, null, 0.1));

        List<TeamAllocation> result = strategy.create(items, criteria);

        assertEquals("Nhóm 01", result.get(0).proposedTeam());
        assertEquals("Nhóm 01", result.get(1).proposedTeam());
        assertNull(result.get(2).proposedTeam());
        assertEquals("Nhóm 01", result.get(3).proposedTeam());
        assertEquals(List.of(), TeamPlan.draft("r", result)
                .validate(criteria, items.stream().map(MatchingItem::registration).toList()));
    }

    @Test
    @DisplayName("Đơn không đủ người bổ sung thì cả đơn vào danh sách chờ")
    void keepsIncompleteApplicationWaiting() {
        var items = List.of(item("a", "Backend", "app", null, 0.5));

        assertNull(strategy.create(items, PAIRS).getFirst().proposedTeam());
    }

    @Test
    @DisplayName("Vai trò bắt buộc được ưu tiên hơn đề tài và năng lực")
    void prefersRequiredRole() {
        var criteria = new MatchingCriteria(2, List.of("QA"));
        var items = List.of(item("a", "Backend", null, "t1", 0.9), item("b", "BA", null, "t1", 0.9),
                item("c", "QA", null, "t2", 0));

        var result = strategy.create(items, criteria);

        assertEquals("Nhóm 01", result.get(0).proposedTeam());
        assertNull(result.get(1).proposedTeam());
        assertEquals("Nhóm 01", result.get(2).proposedTeam());
    }

    @Test
    @DisplayName("Thứ tự đăng ký không làm đổi cách chia nhóm")
    void isDeterministic() {
        List<MatchingItem> items = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            items.add(item("s" + i, i % 2 == 0 ? "Backend" : "Frontend", null, null, i / 10.0));
        }
        Map<String, String> first = byId(strategy.create(items, PAIRS));

        assertEquals(first, byId(strategy.create(items.reversed(), PAIRS)));
    }

    @Test
    @DisplayName("Gợi ý người bổ sung vai trò trước, chỉ gồm người chưa có đơn")
    void suggestsCandidates() {
        var items = List.of(item("a", "Backend", "app", null, 0.5), item("b", "Backend", null, null, 1),
                item("c", "Frontend", null, null, 0.5), item("d", "QA", "other", null, 1));

        var result = new TeamMatching(new RuleBasedFitAnalyzer(), strategy)
                .suggestCandidates(new TeamApplication("app", "r", "a", null), PAIRS, items);

        assertEquals(List.of("c", "b"), result.stream().map(TeamMatching.Candidate::studentId).toList());
    }

    @Test
    @DisplayName("Phân tích lỗi hoặc trả mã lạ không làm hỏng gợi ý")
    void toleratesBrokenAnalyzer() {
        var application = new TeamApplication("app", "r", "a", null);
        var items = List.of(item("a", "Backend", "app", null, 0.5), item("b", "BA", null, null, 1));

        assertTrue(new TeamMatching(input -> {
            throw new IllegalStateException("LLM không phản hồi");
        }, strategy).suggestCandidates(application, PAIRS, items).isEmpty());
        assertEquals(1, new TeamMatching(input -> List.of(
                new FitScore("fake", 1, ""), new FitScore("r-b", 0.5, "")), strategy)
                .suggestCandidates(application, PAIRS, items).size());
    }

    /** Vai trò của các thành viên theo từng nhóm, đã sắp xếp. */
    private Map<String, List<String>> teams(List<MatchingItem> items, MatchingCriteria criteria) {
        return strategy.create(items, criteria).stream().filter(a -> !a.awaitingMatching())
                .collect(Collectors.groupingBy(TeamAllocation::proposedTeam, Collectors.mapping(
                        TeamAllocation::proposedRole,
                        Collectors.collectingAndThen(Collectors.toList(), l -> l.stream().sorted().toList()))));
    }

    private static Map<String, String> byId(List<TeamAllocation> allocations) {
        return allocations.stream().collect(Collectors.toMap(
                TeamAllocation::registrationId, a -> String.valueOf(a.proposedTeam())));
    }

    private static MatchingItem item(
            String student, String role, String applicationId, String topicId, double competency) {
        return new MatchingItem(new ParticipationRegistration(
                "r-" + student, "r", student, applicationId, topicId, "c", role, null), competency);
    }
}
