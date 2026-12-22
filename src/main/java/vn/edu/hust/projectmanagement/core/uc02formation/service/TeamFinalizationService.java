package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamMember;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;
import vn.edu.hust.projectmanagement.core.uc02formation.service.INotificationChannel.Notification;

@Service
@Transactional
public class TeamFinalizationService {

    private final ITeamRepository teams;
    private final FormationAccess access;
    private final INotificationChannel notifications;
    private final Clock clock = Clock.systemUTC();

    public TeamFinalizationService(
            ITeamRepository teams, FormationAccess access, INotificationChannel notifications) {
        this.teams = teams;
        this.access = access;
        this.notifications = notifications;
    }

    /** Khóa đợt, kiểm tra lại trên dữ liệu mới nhất rồi ghi phương án, nhóm và thông báo trong một giao dịch. */
    public List<ProjectTeam> finalizeTeams(String userId, String planId, int version) {
        String roundId = findPlan(planId).roundId();
        access.requireManager(userId, access.findRound(roundId).courseId());
        TeamFormationRound round = access.lockUnfinalized(roundId);
        TeamPlan plan = findPlan(planId).finalizeTeams(version, clock.instant());
        List<ParticipationRegistration> registrations = teams.findRegistrations(roundId);
        List<String> errors = plan.validate(round.criteria(), registrations);
        if (!errors.isEmpty()) {
            throw new ResponseStatusException(CONFLICT, String.join(". ", errors));
        }

        Map<String, ParticipationRegistration> byId = registrations.stream()
                .collect(Collectors.toMap(ParticipationRegistration::id, Function.identity()));
        Map<String, List<TeamAllocation>> byTeam = plan.allocations().stream()
                .filter(allocation -> !allocation.awaitingMatching())
                .collect(Collectors.groupingBy(TeamAllocation::proposedTeam, TreeMap::new, Collectors.toList()));
        List<ProjectTeam> result = new ArrayList<>();
        byTeam.forEach((name, allocations) -> result.add(createTeam(plan, name, allocations, byId)));
        teams.saveFinal(plan, result);
        notifications.send(planId, messages(plan, byId));
        return result;
    }

    /** Thành viên ghi nhận nhóm trưởng một lần sau khi chốt. */
    public void assignLeader(String userId, String teamId, String studentId) {
        ProjectTeam found = findTeam(teamId);
        String courseId = access.findRound(found.roundId()).courseId();
        if (!found.hasMember(access.requireStudent(userId, courseId))) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không thuộc nhóm này");
        }
        if (!found.hasMember(studentId)) {
            throw new ResponseStatusException(BAD_REQUEST, "Nhóm trưởng phải là thành viên của nhóm");
        }
        teams.lockRound(found.roundId());
        if (findTeam(teamId).hasLeader()) {
            throw new ResponseStatusException(CONFLICT, "Nhóm đã có nhóm trưởng");
        }
        teams.saveLeader(teamId, studentId);
    }

    private ProjectTeam createTeam(TeamPlan plan, String name, List<TeamAllocation> allocations,
            Map<String, ParticipationRegistration> registrations) {
        List<ParticipationRegistration> people = allocations.stream()
                .map(allocation -> registrations.get(allocation.registrationId())).toList();
        String applicationId = people.stream().map(ParticipationRegistration::applicationId)
                .filter(Objects::nonNull).findFirst()
                .orElseGet(() -> addApplication(plan.roundId()));
        people.stream().filter(person -> person.applicationId() == null)
                .forEach(person -> teams.saveRegistration(person.withApplication(applicationId)));
        return new ProjectTeam(newId(), plan.roundId(), plan.id(), applicationId, name, ProjectTeam.ACTIVE,
                people.stream().map(person -> new TeamMember(
                        newId(), person.studentId(), TeamMember.MEMBER, person.preferredRole())).toList());
    }

    /** UC03 đăng ký đề tài theo đơn, nên nhóm được ghép tự động cũng cần một đơn. */
    private String addApplication(String roundId) {
        TeamApplication application = new TeamApplication(newId(), roundId, null, null);
        teams.addApplication(application);
        return application.id();
    }

    private static List<Notification> messages(
            TeamPlan plan, Map<String, ParticipationRegistration> registrations) {
        return plan.allocations().stream()
                .map(allocation -> new Notification(
                        registrations.get(allocation.registrationId()).studentId(),
                        allocation.awaitingMatching()
                                ? "Bạn đang trong danh sách chờ xếp nhóm"
                                : "Bạn đã được xếp vào " + allocation.proposedTeam()))
                .toList();
    }

    private TeamPlan findPlan(String planId) {
        return teams.findPlan(planId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy phương án"));
    }

    private ProjectTeam findTeam(String teamId) {
        return teams.findTeam(teamId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy nhóm"));
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
