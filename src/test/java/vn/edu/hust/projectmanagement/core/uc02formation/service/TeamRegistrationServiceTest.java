package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ICompetencyReader.Competency;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.Preference;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TopicChoiceGateway.TopicChoice;

class TeamRegistrationServiceTest {

    private static final Preference BACKEND = new Preference("Backend", "Web", null);

    private final InMemoryTeams data = new InMemoryTeams();
    private final StaticListableBeanFactory beans = new StaticListableBeanFactory();
    private final TeamRegistrationService service = new TeamRegistrationService(
            data, new FormationAccess(data), data, beans.getBeanProvider(TopicChoiceGateway.class));

    @BeforeEach
    void setUp() {
        List.of("an", "binh", "mai", "huy").forEach(id -> data.addStudent(id, 0.5));
        data.addRound("r1", 2, -1, 7);
    }

    @Test
    @DisplayName("Đăng ký một lần, đổi nguyện vọng không tạo đăng ký thứ hai")
    void registersOnce() {
        var registration = service.register("u-an", "r1", BACKEND);
        assertEquals("c-an", registration.competencyId());
        assertStatus(409, () -> service.register("u-an", "r1", BACKEND));

        service.change("u-an", "r1", new Preference(" Frontend ", "AI", ""));

        assertEquals(1, data.registrations.size());
        assertEquals("Frontend", data.registrationOf("an").preferredRole());
        assertNull(data.registrationOf("an").preferredTopicId());
        assertStatus(404, () -> service.change("u-binh", "r1", BACKEND));
    }

    @Test
    @DisplayName("Không đăng ký được ngoài thời gian hoặc sau khi chốt")
    void rejectsClosedRounds() {
        data.addRound("closed", 2, -7, -1);
        data.addRound("future", 2, 1, 7);
        assertStatus(409, () -> service.register("u-an", "closed", BACKEND));
        assertStatus(409, () -> service.register("u-an", "future", BACKEND));
        assertStatus(404, () -> service.register("u-an", "none", BACKEND));

        TeamPlan plan = TeamPlan.draft("r1", List.of()).finalizeTeams(0, java.time.Instant.now());
        data.plans.put(plan.id(), plan);
        assertStatus(409, () -> service.register("u-an", "r1", BACKEND));
        assertTrue(data.registrations.isEmpty());
    }

    @Test
    @DisplayName("Hồ sơ chưa đủ điều kiện hoặc không thuộc học phần thì không đăng ký được")
    void requiresEligibleStudent() {
        data.competencies.put("an", new Competency("c-an", 0, false));
        data.competencies.remove("binh");

        assertStatus(409, () -> service.register("u-an", "r1", BACKEND));
        assertStatus(409, () -> service.register("u-binh", "r1", BACKEND));
        assertStatus(403, () -> service.register("ql", "r1", BACKEND));
    }

    @Test
    @DisplayName("Kiểm tra vai trò và đề tài quan tâm")
    void validatesPreference() {
        data.topics.add("t1");

        assertStatus(400, () -> service.register("u-an", "r1", new Preference(" ", null, null)));
        assertStatus(400, () -> service.register("u-an", "r1", new Preference("Backend", null, "other")));
        assertEquals("t1", service.register("u-an", "r1", new Preference("Backend", null, "t1"))
                .preferredTopicId());
    }

    @Test
    @DisplayName("Lập đơn tạo đăng ký còn thiếu và giữ nguyện vọng của đăng ký đã có")
    void createsApplication() {
        service.register("u-an", "r1", BACKEND);

        var result = service.createApplication("u-an", "r1", Map.of("an", "BA", "binh", "QA"), null, null);

        String id = result.application().id();
        assertEquals("an", result.application().senderId());
        assertEquals(id, data.registrationOf("an").applicationId());
        assertEquals("BA", data.registrationOf("an").preferredRole());
        assertEquals("Web", data.registrationOf("an").preference());
        assertEquals(id, data.registrationOf("binh").applicationId());
    }

    @Test
    @DisplayName("Từ chối đơn thiếu người gửi, quá đông, có người ngoài hoặc đã ở đơn khác")
    void rejectsInvalidApplications() {
        assertStatus(400, () -> create("u-an", Map.of("binh", "QA")));
        assertStatus(400, () -> create("u-an", Map.of("an", "BA", "binh", "QA", "mai", "BA")));
        assertStatus(400, () -> create("u-an", Map.of("an", "BA", "other", "QA")));
        data.applications.clear();
        data.registrations.clear();

        create("u-an", Map.of("an", "BA", "binh", "QA"));
        assertStatus(409, () -> create("u-mai", Map.of("mai", "BA", "binh", "QA")));
    }

    @Test
    @DisplayName("Lựa chọn đề tài được chuyển cho UC03, thiếu UC03 thì đơn vẫn được tạo")
    void forwardsTopicChoice() {
        var choice = new TopicChoice("t1", null);
        assertNull(service.createApplication("u-an", "r1", Map.of("an", "BA"), null, choice).choice());

        beans.addBean("topics", (TopicChoiceGateway) (application, student, c) ->
                Map.of("status", "FULL", "student", student, "topic", c.topicId()));
        assertEquals(Map.of("status", "FULL", "student", "mai", "topic", "t1"),
                service.createApplication("u-mai", "r1", Map.of("mai", "BA"), null, choice).choice());

        assertStatus(400, () -> service.createApplication(
                "u-huy", "r1", Map.of("huy", "BA"), null, new TopicChoice("t1", "Đề xuất")));
        assertStatus(400, () -> service.createApplication(
                "u-huy", "r1", Map.of("huy", "BA"), null, new TopicChoice(null, " ")));
    }

    @Test
    @DisplayName("Đại diện chuyển đơn thì chỉ thành viên còn lại nhận thay được")
    void replacesRepresentative() {
        String first = create("u-mai", Map.of("mai", "BA", "huy", "QA"));
        String second = create("u-an", Map.of("an", "Backend"));

        service.joinApplication("u-mai", "r1", second);

        assertNull(data.applications.get(first).senderId());
        assertEquals("an", data.applications.get(second).senderId());
        assertStatus(403, () -> service.becomeRepresentative("u-mai", first));
        service.becomeRepresentative("u-huy", first);
        assertEquals("huy", data.applications.get(first).senderId());
        assertStatus(409, () -> service.becomeRepresentative("u-huy", first));
    }

    @Test
    @DisplayName("Không vào được đơn đã đủ người, đơn trống, đơn của mình hoặc rời đơn đã chốt đề tài")
    void rejectsInvalidJoin() {
        String full = create("u-mai", Map.of("mai", "BA", "huy", "QA"));
        String own = create("u-an", Map.of("an", "Backend"));
        service.register("u-binh", "r1", BACKEND);

        assertStatus(409, () -> service.joinApplication("u-binh", "r1", full));
        assertStatus(409, () -> service.joinApplication("u-an", "r1", own));
        assertStatus(404, () -> service.joinApplication("u-binh", "r1", "none"));

        data.finalTopics.add(full);
        assertStatus(409, () -> service.joinApplication("u-mai", "r1", own));
        data.finalTopics.clear();
        service.joinApplication("u-mai", "r1", own);

        String empty = "empty";
        data.addApplication(new vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication(empty, "r1", null, null));
        assertStatus(409, () -> service.joinApplication("u-binh", "r1", empty));
    }

    private String create(String userId, Map<String, String> roles) {
        return service.createApplication(userId, "r1", roles, null, null).application().id();
    }

    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
}
