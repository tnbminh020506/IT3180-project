package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.PlanStatus;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ICompetencyReader.Competency;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ITeamFormationStrategy.MatchingItem;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamMatching.Candidate;

@Service
@Transactional
public class TeamPlanningService {

    private final ITeamRepository teams;
    private final FormationAccess access;
    private final TeamMatching matching;
    private final ICompetencyReader competencyReader;

    public TeamPlanningService(ITeamRepository teams, FormationAccess access,
            TeamMatching matching, ICompetencyReader competencyReader) {
        this.teams = teams;
        this.access = access;
        this.matching = matching;
        this.competencyReader = competencyReader;
    }

    /** errors là các lỗi khiến phương án chưa chốt được. */
    public record PlanDetails(
            TeamPlan plan, List<ParticipationRegistration> registrations, List<String> errors) {
    }

    public TeamPlan createDraft(String userId, String roundId) {
        access.requireManager(userId, access.findRound(roundId).courseId());
        TeamFormationRound round = access.lockUnfinalized(roundId);
        List<MatchingItem> items = items(round);
        if (items.isEmpty()) {
            throw new ResponseStatusException(CONFLICT, "Chưa có sinh viên đăng ký");
        }
        TeamPlan plan = matching.createPlan(roundId, items, round.criteria());
        teams.replaceDraft(plan);
        return plan;
    }

    @Transactional(readOnly = true)
    public List<TeamPlan> list(String userId, String roundId) {
        access.requireManager(userId, access.findRound(roundId).courseId());
        return teams.findPlans(roundId);
    }

    @Transactional(readOnly = true)
    public PlanDetails view(String userId, String planId) {
        TeamPlan plan = findPlan(planId);
        TeamFormationRound round = access.findRound(plan.roundId());
        access.requireManager(userId, round.courseId());
        return details(plan, round);
    }

    public PlanDetails adjust(String userId, String planId, int version, Map<String, String> changes) {
        String roundId = findPlan(planId).roundId();
        access.requireManager(userId, access.findRound(roundId).courseId());
        TeamFormationRound round = access.lockUnfinalized(roundId);
        // Đọc lại sau khi khóa để so sánh với phiên bản mới nhất.
        TeamPlan plan = findPlan(planId).adjust(version, changes);
        teams.savePlan(plan);
        return details(plan, round);
    }

    @Transactional(readOnly = true)
    public List<Candidate> suggest(String userId, String applicationId) {
        TeamApplication application = teams.findApplication(applicationId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy đơn nhóm"));
        TeamFormationRound round = access.findRound(application.roundId());
        List<MatchingItem> items = items(round);
        boolean member = teams.findStudentId(userId)
                .filter(id -> items.stream().map(MatchingItem::registration)
                        .anyMatch(r -> r.studentId().equals(id) && applicationId.equals(r.applicationId())))
                .isPresent();
        if (!member) {
            access.requireManager(userId, round.courseId());
        }
        return matching.suggestCandidates(application, round.criteria(), items);
    }

    private PlanDetails details(TeamPlan plan, TeamFormationRound round) {
        List<ParticipationRegistration> registrations = teams.findRegistrations(round.id());
        List<String> errors = plan.status() == PlanStatus.DRAFT
                ? plan.validate(round.criteria(), registrations) : List.of();
        return new PlanDetails(plan, registrations, errors);
    }

    private List<MatchingItem> items(TeamFormationRound round) {
        return teams.findRegistrations(round.id()).stream()
                .map(r -> new MatchingItem(r, competencyReader.get(r.studentId(), round.courseId())
                        .map(Competency::average).orElse(0.0)))
                .toList();
    }

    private TeamPlan findPlan(String planId) {
        return teams.findPlan(planId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy phương án"));
    }
}
