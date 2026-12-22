package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.PlanStatus;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.service.INotificationChannel.Notification;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.Preference;

class TeamPlanningAndFinalizationTest {

    private final InMemoryTeams data = new InMemoryTeams();
    private final FormationAccess access = new FormationAccess(data);
    private final List<Notification> sent = new ArrayList<>();
    private final FormationRoundService rounds = new FormationRoundService(data, access);
    private final TeamRegistrationService registrations = new TeamRegistrationService(data, access, data,
            new StaticListableBeanFactory().getBeanProvider(TopicChoiceGateway.class));
    private final TeamPlanningService planning = new TeamPlanningService(data, access,
            new TeamMatching(new RuleBasedFitAnalyzer(), new CriteriaBasedMatching()), data);
    private final TeamFinalizationService finalization =
            new TeamFinalizationService(data, access, (planId, messages) -> sent.addAll(messages));

    @BeforeEach
    void setUp() {
        List.of("an", "binh", "mai", "huy", "lan").forEach(id -> data.addStudent(id, 0.5));
        data.addRound("r1", 2, -1, 7);
    }

    @Test
    @DisplayName("Đi hết luồng: đăng ký, ghép, sửa, chốt, chọn nhóm trưởng")
    void completesWholeFlow() {
        String application = registrations.createApplication(
                "u-an", "r1", Map.of("an", "Backend", "mai", "BA"), null, null).application().id();
        registerAll("binh", "huy", "lan");
        TeamPlan draft = planning.createDraft("ql", "r1");
        var edited = planning.adjust("ql", draft.id(), 0, Map.of(
                id("an"), "Nhóm A", id("mai"), "Nhóm A", id("binh"), "Nhóm B", id("huy"), "Nhóm B", id("lan"), ""));
        assertEquals(List.of(), edited.errors());

        List<ProjectTeam> teams = finalization.finalizeTeams("ql", draft.id(), 1);

        assertEquals(List.of("Nhóm A", "Nhóm B"), teams.stream().map(ProjectTeam::name).toList());
        assertEquals(application, teams.get(0).applicationId());
        String created = teams.get(1).applicationId();
        assertNull(data.applications.get(created).senderId());
        assertEquals(created, data.registrationOf("binh").applicationId());
        assertNull(data.registrationOf("lan").applicationId());
        assertEquals(PlanStatus.FINAL, data.plans.get(draft.id()).status());
        assertEquals(5, sent.size());
        assertTrue(sent.contains(new Notification("lan", "Bạn đang trong danh sách chờ xếp nhóm")));
        assertTrue(sent.contains(new Notification("an", "Bạn đã được xếp vào Nhóm A")));

        String teamId = teams.get(0).id();
        assertStatus(403, () -> finalization.assignLeader("u-binh", teamId, "an"));
        assertStatus(400, () -> finalization.assignLeader("u-mai", teamId, "binh"));
        finalization.assignLeader("u-mai", teamId, "an");
        assertTrue(data.teams.get(teamId).hasLeader());
        assertStatus(409, () -> finalization.assignLeader("u-an", teamId, "an"));
    }

    @Test
    @DisplayName("Chốt lại hoặc chốt sai phiên bản bị từ chối và không sinh nhóm trùng")
    void finalizesOnce() {
        registerAll("an", "binh");
        String plan = planning.createDraft("ql", "r1").id();
        planning.adjust("ql", plan, 0, Map.of());

        assertStatus(409, () -> finalization.finalizeTeams("ql", plan, 0));
        finalization.finalizeTeams("ql", plan, 1);
        assertStatus(409, () -> finalization.finalizeTeams("ql", plan, 1));
        assertStatus(409, () -> planning.createDraft("ql", "r1"));
        assertStatus(409, () -> planning.adjust("ql", plan, 1, Map.of()));
        assertStatus(409, () -> rounds.changeSize("ql", "r1", 3));

        assertEquals(1, data.teams.size());
        assertEquals(2, sent.size());
    }

    @Test
    @DisplayName("Dữ liệu thay đổi sau khi ghép thì không chốt được")
    void revalidatesOnFinalize() {
        registerAll("an", "binh");
        String plan = planning.createDraft("ql", "r1").id();
        registerAll("mai");

        assertStatus(409, () -> finalization.finalizeTeams("ql", plan, 0));
        assertTrue(data.teams.isEmpty());
        assertTrue(sent.isEmpty());
        assertEquals(PlanStatus.DRAFT, data.plans.get(plan).status());
    }

    @Test
    @DisplayName("Ghép lại thay bản nháp cũ, bản cũ không chốt được")
    void replacesDraft() {
        registerAll("an", "binh");
        String old = planning.createDraft("ql", "r1").id();
        planning.createDraft("ql", "r1");

        assertEquals(1, planning.list("ql", "r1").stream()
                .filter(p -> p.status() == PlanStatus.DRAFT).count());
        assertStatus(409, () -> finalization.finalizeTeams("ql", old, 0));
    }

    @Test
    @DisplayName("Đổi quy mô làm phương án cũ báo lỗi")
    void reportsErrorsAfterSizeChange() {
        registerAll("an", "binh");
        String plan = planning.createDraft("ql", "r1").id();
        rounds.changeSize("ql", "r1", 3);

        assertEquals(List.of("Nhóm 01 có 2 người, cần 3"), planning.view("ql", plan).errors());
    }

    @Test
    @DisplayName("Chỉ quản lý của học phần được mở đợt, xếp và chốt nhóm")
    void onlyManagerCanPlan() {
        registerAll("an", "binh");
        String plan = planning.createDraft("ql", "r1").id();
        Instant now = Instant.now();
        for (String user : List.of("u-an", "gv", "other")) {
            assertStatus(403, () -> rounds.open(user, "cs01", now, now.plusSeconds(60), 2));
            assertStatus(403, () -> rounds.changeSize(user, "r1", 3));
            assertStatus(403, () -> planning.createDraft(user, "r1"));
            assertStatus(403, () -> planning.list(user, "r1"));
            assertStatus(403, () -> planning.view(user, plan));
            assertStatus(403, () -> planning.adjust(user, plan, 0, new HashMap<>()));
            assertStatus(403, () -> finalization.finalizeTeams(user, plan, 0));
        }
        assertEquals(1, rounds.list("gv", "cs01").size());
        assertStatus(403, () -> rounds.view("other", "r1"));
    }

    @Test
    @DisplayName("Mở đợt kiểm tra thời gian, quy mô và học phần")
    void validatesRound() {
        Instant now = Instant.now();

        assertEquals(3, rounds.open("ql", "cs01", now, now.plusSeconds(60), 3).criteria().size());
        assertStatus(400, () -> rounds.open("ql", "cs01", now, now, 3));
        assertStatus(400, () -> rounds.open("ql", "cs01", null, now, 3));
        assertStatus(400, () -> rounds.open("ql", "cs01", now, now.plusSeconds(60), 1));
        assertStatus(404, () -> rounds.open("ql", "none", now, now.plusSeconds(60), 3));
        assertStatus(409, () -> planning.createDraft("ql", "r1"));
    }

    @Test
    @DisplayName("Chỉ thành viên đơn và quản lý xem được gợi ý ứng viên")
    void restrictsSuggestions() {
        String application = registrations.createApplication(
                "u-an", "r1", Map.of("an", "Backend"), null, null).application().id();
        registerAll("binh");

        assertEquals("binh", planning.suggest("u-an", application).getFirst().studentId());
        assertEquals(1, planning.suggest("ql", application).size());
        assertStatus(403, () -> planning.suggest("u-binh", application));
    }

    private void registerAll(String... students) {
        for (String student : students) {
            registrations.register("u-" + student, "r1", new Preference("Backend", null, null));
        }
    }

    private String id(String studentId) {
        return data.registrationOf(studentId).id();
    }

    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
}
