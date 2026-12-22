package vn.edu.hust.projectmanagement.core.uc02formation.api;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.PlanStatus;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.Directory;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.IFormationDirectory.TopicWindow;
import vn.edu.hust.projectmanagement.core.uc02formation.service.FormationRoundService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamFinalizationService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamPlanningService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamPlanningService.PlanDetails;

/** Đợt phân nhóm, phương án và nhóm chính thức. */
@RestController
@RequestMapping("/api")
public class TeamFormationController {

    private final FormationRoundService rounds;
    private final TeamPlanningService planning;
    private final TeamFinalizationService finalization;
    private final IFormationDirectory directory;

    public TeamFormationController(FormationRoundService rounds, TeamPlanningService planning,
            TeamFinalizationService finalization, IFormationDirectory directory) {
        this.rounds = rounds;
        this.planning = planning;
        this.finalization = finalization;
        this.directory = directory;
    }

    public record RoundRequest(Instant from, Instant until, int size) {
    }

    public record RoundList(List<TeamFormationRound> formation, List<TopicWindow> topics) {
    }

    public record PlanSummary(String id, String roundId, int version, PlanStatus status, Instant finalizedAt) {

        static PlanSummary of(TeamPlan plan) {
            return new PlanSummary(plan.id(), plan.roundId(), plan.version(), plan.status(), plan.finalizedAt());
        }
    }

    public record PlanView(PlanSummary plan, List<TeamAllocation> allocations,
            List<ParticipationRegistration> registrations, List<String> errors) {

        static PlanView of(PlanDetails details) {
            return new PlanView(PlanSummary.of(details.plan()), details.plan().allocations(),
                    details.registrations(), details.errors());
        }
    }

    @PostMapping("/courses/{courseId}/rounds")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamFormationRound open(
            Principal principal, @PathVariable String courseId, @RequestBody RoundRequest body) {
        return rounds.open(CurrentUser.id(principal), courseId, body.from(), body.until(), body.size());
    }

    @GetMapping("/courses/{courseId}/rounds")
    public RoundList list(Principal principal, @PathVariable String courseId) {
        // rounds.list kiểm tra quyền trước khi đọc danh sách đợt đề tài.
        List<TeamFormationRound> formation = rounds.list(CurrentUser.id(principal), courseId);
        return new RoundList(formation, directory.findTopicWindows(courseId));
    }

    @PutMapping("/rounds/{roundId}/criteria")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeSize(Principal principal, @PathVariable String roundId, @RequestParam int size) {
        rounds.changeSize(CurrentUser.id(principal), roundId, size);
    }

    @GetMapping("/rounds/{roundId}/directory")
    public Directory directory(Principal principal, @PathVariable String roundId) {
        // rounds.view kiểm tra người xem thuộc học phần.
        return directory.load(rounds.view(CurrentUser.id(principal), roundId).id());
    }

    @PostMapping("/rounds/{roundId}/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanSummary createDraft(Principal principal, @PathVariable String roundId) {
        return PlanSummary.of(planning.createDraft(CurrentUser.id(principal), roundId));
    }

    @GetMapping("/rounds/{roundId}/plans")
    public List<PlanSummary> plans(Principal principal, @PathVariable String roundId) {
        return planning.list(CurrentUser.id(principal), roundId).stream().map(PlanSummary::of).toList();
    }

    @GetMapping("/plans/{planId}")
    public PlanView plan(Principal principal, @PathVariable String planId) {
        return PlanView.of(planning.view(CurrentUser.id(principal), planId));
    }

    @PatchMapping("/plans/{planId}")
    public PlanView adjust(Principal principal, @PathVariable String planId,
            @RequestParam int version, @RequestBody Map<String, String> teamsByRegistration) {
        return PlanView.of(planning.adjust(CurrentUser.id(principal), planId, version, teamsByRegistration));
    }

    @PostMapping("/plans/{planId}/finalize")
    public List<ProjectTeam> finalizeTeams(
            Principal principal, @PathVariable String planId, @RequestParam int version) {
        return finalization.finalizeTeams(CurrentUser.id(principal), planId, version);
    }

    @PostMapping("/teams/{teamId}/leader")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignLeader(Principal principal, @PathVariable String teamId, @RequestParam String student) {
        finalization.assignLeader(CurrentUser.id(principal), teamId, student);
    }
}
