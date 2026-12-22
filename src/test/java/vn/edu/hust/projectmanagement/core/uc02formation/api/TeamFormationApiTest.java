package vn.edu.hust.projectmanagement.core.uc02formation.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.Principal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamMember;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.ApplicationEntry;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.Directory;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.Entry;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.TopicWindow;
import vn.edu.hust.projectmanagement.core.uc02formation.service.FormationRoundService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamFinalizationService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamPlanningService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamPlanningService.PlanDetails;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.ApplicationResult;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.Preference;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TopicChoiceGateway.TopicChoice;

class TeamFormationApiTest {

    private static final Principal MANAGER = () -> "ql";
    private static final Principal AN = () -> "u-an";
    private static final Instant FROM = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant UNTIL = Instant.parse("2026-12-10T00:00:00Z");
    private static final TeamFormationRound ROUND =
            new TeamFormationRound("r1", "cs01", FROM, UNTIL, new MatchingCriteria(2, List.of()));
    private static final ParticipationRegistration REGISTRATION =
            new ParticipationRegistration("g1", "r1", "an", "app", null, "c", "Backend", "Web");

    private final FormationRoundService rounds = mock(FormationRoundService.class);
    private final TeamPlanningService planning = mock(TeamPlanningService.class);
    private final TeamFinalizationService finalization = mock(TeamFinalizationService.class);
    private final TeamRegistrationService registrations = mock(TeamRegistrationService.class);
    private final IFormationDirectory directory = mock(IFormationDirectory.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new TeamFormationController(rounds, planning, finalization, directory),
            new TeamRegistrationController(registrations, planning)).build();

    @Test
    @DisplayName("Mở đợt nhận thời gian ISO và bỏ qua trường thừa giao diện gửi kèm")
    void opensRound() throws Exception {
        when(rounds.open("ql", "cs01", FROM, UNTIL, 2)).thenReturn(ROUND);

        mvc.perform(post("/api/courses/cs01/rounds").principal(MANAGER).contentType(APPLICATION_JSON)
                        .content("{\"from\":\"2026-12-01T00:00:00Z\",\"until\":\"2026-12-10T00:00:00Z\","
                                + "\"size\":2,\"allowProposals\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("r1"));
    }

    @Test
    @DisplayName("Danh sách đợt có đủ trường giao diện đọc")
    void listsRounds() throws Exception {
        when(rounds.list("u-an", "cs01")).thenReturn(List.of(ROUND));
        when(directory.findTopicWindows("cs01"))
                .thenReturn(List.of(new TopicWindow("tr", "r1", FROM, UNTIL, true)));

        mvc.perform(get("/api/courses/cs01/rounds").principal(AN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formation[0].openedAt").value("2026-12-01T00:00:00Z"))
                .andExpect(jsonPath("$.formation[0].criteria.size").value(2))
                .andExpect(jsonPath("$.topics[0].formationRoundId").value("r1"))
                .andExpect(jsonPath("$.topics[0].allowProposals").value(true));
    }

    @Test
    @DisplayName("Danh bạ dùng tên trường snake_case, người ngoài học phần không đọc được")
    void returnsDirectory() throws Exception {
        when(rounds.view("u-an", "r1")).thenReturn(ROUND);
        when(rounds.view("other", "r1")).thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));
        when(directory.load("r1")).thenReturn(new Directory(
                List.of(new Entry("an", "An", "app", "Backend", null, "Web", "m1", "LEADER")),
                List.of(new ApplicationEntry("app", "Nhóm 01", "an", "t1", "FINAL", "team", "p1",
                        "ACTIVE", null, null, null)), true));

        mvc.perform(get("/api/rounds/r1/directory").principal(() -> "other"))
                .andExpect(status().isForbidden());
        verify(directory, never()).load(any());
        mvc.perform(get("/api/rounds/r1/directory").principal(AN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalized").value(true))
                .andExpect(jsonPath("$.entries[0].student_id").value("an"))
                .andExpect(jsonPath("$.entries[0].preferred_role").value("Backend"))
                .andExpect(jsonPath("$.entries[0].team_role").value("LEADER"))
                .andExpect(jsonPath("$.applications[0].sender_id").value("an"))
                .andExpect(jsonPath("$.applications[0].project_status").value("ACTIVE"));
    }

    @Test
    @DisplayName("Đăng ký và lập đơn chuyển đúng dữ liệu cho dịch vụ")
    void registersAndApplies() throws Exception {
        when(registrations.register("u-an", "r1", new Preference("Backend", "Web", null)))
                .thenReturn(REGISTRATION);
        when(registrations.createApplication("u-an", "r1", Map.of("an", "Backend"), null,
                new TopicChoice("t1", null)))
                .thenReturn(new ApplicationResult(new TeamApplication("app", "r1", "an", null), null));

        mvc.perform(post("/api/rounds/r1/registration").principal(AN).contentType(APPLICATION_JSON)
                        .content("{\"role\":\"Backend\",\"preference\":\"Web\",\"topicId\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("g1"));
        mvc.perform(post("/api/rounds/r1/applications").principal(AN).contentType(APPLICATION_JSON)
                        .content("{\"roles\":{\"an\":\"Backend\"},\"choice\":{\"topicId\":\"t1\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.application.id").value("app"));
        mvc.perform(put("/api/rounds/r1/application/app2").principal(AN)).andExpect(status().isNoContent());
        verify(registrations).joinApplication("u-an", "r1", "app2");
    }

    @Test
    @DisplayName("Xem, sửa và chốt phương án; null chuyển sinh viên vào danh sách chờ")
    void managesPlan() throws Exception {
        TeamPlan plan = TeamPlan.draft("r1", List.of(new TeamAllocation("g1", null, "Backend")));
        PlanDetails details = new PlanDetails(plan, List.of(REGISTRATION), List.of("Phương án chưa có nhóm nào"));
        Map<String, String> changes = new HashMap<>();
        changes.put("g1", null);
        when(planning.view("ql", "p1")).thenReturn(details);
        when(planning.adjust("ql", "p1", 0, changes)).thenReturn(details);
        when(finalization.finalizeTeams("ql", "p1", 1)).thenReturn(List.of(new ProjectTeam("team", "r1", "p1",
                "app", "Nhóm 01", "ACTIVE", List.of(new TeamMember("m1", "an", "MEMBER", "Backend")))));

        mvc.perform(get("/api/plans/p1").principal(MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.version").value(0))
                .andExpect(jsonPath("$.plan.status").value("DRAFT"))
                .andExpect(jsonPath("$.allocations[0].registrationId").value("g1"))
                .andExpect(jsonPath("$.registrations[0].studentId").value("an"))
                .andExpect(jsonPath("$.errors[0]").exists());
        mvc.perform(patch("/api/plans/p1?version=0").principal(MANAGER).contentType(APPLICATION_JSON)
                        .content("{\"g1\":null}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/plans/p1/finalize?version=1").principal(MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Nhóm 01"))
                .andExpect(jsonPath("$[0].applicationId").value("app"));
        mvc.perform(post("/api/plans/p1/finalize").principal(MANAGER)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Ghi nhận nhóm trưởng theo tham số student")
    void assignsLeader() throws Exception {
        mvc.perform(post("/api/teams/team/leader?student=an").principal(AN)).andExpect(status().isNoContent());

        verify(finalization).assignLeader("u-an", "team", "an");
    }

    @Test
    @DisplayName("Chưa đăng nhập nhận 401")
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/rounds/r1/directory")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/rounds/r1/plans")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/applications/app/representative")).andExpect(status().isUnauthorized());
    }
}
