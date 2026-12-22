package vn.edu.hust.projectmanagement.core.uc02formation.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TeamPlanTest {

    private static final MatchingCriteria PAIRS = new MatchingCriteria(2, List.of());
    private final List<ParticipationRegistration> registrations = List.of(
            registration("r1", "Backend", null), registration("r2", "Frontend", null),
            registration("r3", "Backend", null));

    @Test
    @DisplayName("Phương án đúng quy mô, có người chờ là hợp lệ")
    void acceptsCompleteTeamsWithWaitingStudents() {
        assertEquals(List.of(), plan("A", "A", null).validate(PAIRS, registrations));
    }

    @Test
    @DisplayName("Báo nhóm sai quy mô và phương án không có nhóm")
    void reportsWrongSize() {
        assertEquals(List.of("A có 3 người, cần 2"), plan("A", "A", "A").validate(PAIRS, registrations));
        assertEquals(List.of("Phương án chưa có nhóm nào"),
                plan(null, null, null).validate(PAIRS, registrations));
    }

    @Test
    @DisplayName("Báo nhóm thiếu vai trò bắt buộc")
    void reportsMissingRole() {
        var criteria = new MatchingCriteria(2, List.of("Frontend"));

        assertEquals(List.of("A thiếu vai trò Frontend"), plan("A", null, "A").validate(criteria, registrations));
    }

    @Test
    @DisplayName("Không được tách một đơn hoặc gộp hai đơn")
    void keepsApplicationsTogether() {
        var sameApplication = List.of(registration("r1", "Backend", "app1"),
                registration("r2", "Frontend", "app1"), registration("r3", "Backend", null));
        assertEquals(List.of("Thành viên cùng một đơn phải ở cùng nhóm"),
                plan("A", null, "A").validate(PAIRS, sameApplication));

        var twoApplications = List.of(registration("r1", "Backend", "app1"),
                registration("r2", "Frontend", "app2"), registration("r3", "Backend", null));
        assertEquals(List.of("A gộp nhiều đơn nhóm khác nhau"),
                plan("A", "A", null).validate(PAIRS, twoApplications));
    }

    @Test
    @DisplayName("Đăng ký thêm sau khi ghép thì phải ghép lại")
    void detectsNewRegistrations() {
        var outdated = TeamPlan.draft("round", List.of(new TeamAllocation("r1", "A", "Backend")));

        assertEquals(1, outdated.validate(PAIRS, registrations).size());
    }

    @Test
    @DisplayName("Sửa phương án tăng phiên bản, giữ phần không sửa, tên trống là chờ ghép")
    void adjustsAllocations() {
        TeamPlan adjusted = plan("A", "A", null).adjust(0, Map.of("r3", " B ", "r1", " "));

        assertEquals(1, adjusted.version());
        assertNull(adjusted.allocations().get(0).proposedTeam());
        assertEquals("A", adjusted.allocations().get(1).proposedTeam());
        assertEquals("B", adjusted.allocations().get(2).proposedTeam());
        assertNull(adjusted.adjust(1, Collections.singletonMap("r3", null))
                .allocations().get(2).proposedTeam());
    }

    @Test
    @DisplayName("Từ chối phiên bản cũ, đăng ký lạ và phương án đã chốt")
    void rejectsInvalidChanges() {
        assertStatus(409, () -> plan("A", "A", null).adjust(1, Map.of()));
        assertStatus(400, () -> plan("A", "A", null).adjust(0, Map.of("other", "A")));
        TeamPlan done = plan("A", "A", null).finalizeTeams(0, Instant.EPOCH);
        assertStatus(409, () -> done.adjust(0, Map.of()));
        assertStatus(409, () -> done.finalizeTeams(0, Instant.EPOCH));
    }

    @Test
    @DisplayName("Đợt mở từ lúc bắt đầu đến ngay trước lúc kết thúc")
    void checksRoundWindow() {
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant until = Instant.parse("2026-12-10T00:00:00Z");
        var round = new TeamFormationRound("round", "cs01", from, until, PAIRS);

        assertTrue(round.isOpen(from));
        assertFalse(round.isOpen(until));
        assertFalse(round.isOpen(from.minusMillis(1)));
    }

    private static TeamPlan plan(String first, String second, String third) {
        return TeamPlan.draft("round", List.of(new TeamAllocation("r1", first, "Backend"),
                new TeamAllocation("r2", second, "Frontend"), new TeamAllocation("r3", third, "Backend")));
    }

    private static ParticipationRegistration registration(String id, String role, String applicationId) {
        return new ParticipationRegistration(id, "round", "s-" + id, applicationId, null, "c", role, null);
    }

    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
}
