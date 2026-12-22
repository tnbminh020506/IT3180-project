package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.PlanStatus;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamMember;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ICompetencyReader.Competency;

/** Kho dữ liệu trong bộ nhớ. Học phần cs01 do ql quản lý, gv phụ trách. Sinh viên sv có mã người dùng u-sv. */
class InMemoryTeams implements ITeamRepository, ICompetencyReader {

    final Set<String> students = new HashSet<>();
    final Map<String, Competency> competencies = new HashMap<>();
    final Map<String, TeamFormationRound> rounds = new LinkedHashMap<>();
    final Map<String, ParticipationRegistration> registrations = new LinkedHashMap<>();
    final Map<String, TeamApplication> applications = new LinkedHashMap<>();
    final Map<String, TeamPlan> plans = new LinkedHashMap<>();
    final Map<String, ProjectTeam> teams = new LinkedHashMap<>();
    final Set<String> finalTopics = new HashSet<>();
    final Set<String> topics = new HashSet<>();

    void addStudent(String id, double average) {
        students.add(id);
        competencies.put(id, new Competency("c-" + id, average, true));
    }

    /** openedDays và closedDays tính từ hiện tại. */
    void addRound(String id, int size, int openedDays, int closedDays) {
        Instant now = Instant.now();
        rounds.put(id, new TeamFormationRound(id, "cs01", now.plus(openedDays, ChronoUnit.DAYS),
                now.plus(closedDays, ChronoUnit.DAYS), new MatchingCriteria(size, List.of())));
    }

    ParticipationRegistration registrationOf(String studentId) {
        return registrations.values().stream()
                .filter(r -> r.studentId().equals(studentId)).findFirst().orElseThrow();
    }

    @Override
    public Optional<Competency> get(String studentId, String courseId) {
        return Optional.ofNullable(competencies.get(studentId));
    }

    @Override
    public Optional<String> findStudentId(String userId) {
        return students.stream().filter(id -> userId.equals("u-" + id)).findFirst();
    }

    @Override
    public Optional<CourseStaff> findCourseStaff(String courseId) {
        return courseId.equals("cs01") ? Optional.of(new CourseStaff("ql", "gv")) : Optional.empty();
    }

    @Override
    public boolean isEnrolled(String courseId, String studentId) {
        return courseId.equals("cs01") && students.contains(studentId);
    }

    @Override
    public void addRound(TeamFormationRound round) {
        rounds.put(round.id(), round);
    }

    @Override
    public List<TeamFormationRound> findRounds(String courseId) {
        return rounds.values().stream().filter(r -> r.courseId().equals(courseId)).toList();
    }

    @Override
    public Optional<TeamFormationRound> findRound(String roundId) {
        return Optional.ofNullable(rounds.get(roundId));
    }

    @Override
    public Optional<TeamFormationRound> lockRound(String roundId) {
        return findRound(roundId);
    }

    @Override
    public void saveCriteria(String roundId, MatchingCriteria criteria) {
        rounds.computeIfPresent(roundId, (id, r) -> new TeamFormationRound(
                id, r.courseId(), r.openedAt(), r.closedAt(), criteria));
    }

    @Override
    public boolean isFinalized(String roundId) {
        return findPlans(roundId).stream().anyMatch(p -> p.status() == PlanStatus.FINAL);
    }

    @Override
    public boolean topicBelongsToRound(String topicId, String roundId) {
        return topics.contains(topicId);
    }

    @Override
    public List<ParticipationRegistration> findRegistrations(String roundId) {
        return registrations.values().stream().filter(r -> r.roundId().equals(roundId)).toList();
    }

    @Override
    public void addRegistration(ParticipationRegistration registration) {
        registrations.put(registration.id(), registration);
    }

    @Override
    public void saveRegistration(ParticipationRegistration registration) {
        registrations.replace(registration.id(), registration);
    }

    @Override
    public Optional<TeamApplication> findApplication(String applicationId) {
        return Optional.ofNullable(applications.get(applicationId));
    }

    @Override
    public void addApplication(TeamApplication application) {
        applications.put(application.id(), application);
    }

    @Override
    public void saveSender(String applicationId, String senderId) {
        applications.computeIfPresent(applicationId, (id, a) ->
                new TeamApplication(id, a.roundId(), senderId, a.additionalCriteria()));
    }

    @Override
    public boolean hasFinalTopic(String applicationId) {
        return finalTopics.contains(applicationId);
    }

    @Override
    public List<TeamPlan> findPlans(String roundId) {
        return plans.values().stream().filter(p -> p.roundId().equals(roundId)).toList();
    }

    @Override
    public Optional<TeamPlan> findPlan(String planId) {
        return Optional.ofNullable(plans.get(planId));
    }

    @Override
    public void replaceDraft(TeamPlan plan) {
        plans.replaceAll((id, p) -> p.roundId().equals(plan.roundId()) && p.status() == PlanStatus.DRAFT
                ? new TeamPlan(id, p.roundId(), p.version(), PlanStatus.REPLACED, null, p.allocations()) : p);
        plans.put(plan.id(), plan);
    }

    @Override
    public void savePlan(TeamPlan plan) {
        plans.replace(plan.id(), plan);
    }

    @Override
    public void saveFinal(TeamPlan plan, List<ProjectTeam> finalTeams) {
        savePlan(plan);
        finalTeams.forEach(team -> teams.put(team.id(), team));
    }

    @Override
    public Optional<ProjectTeam> findTeam(String teamId) {
        return Optional.ofNullable(teams.get(teamId));
    }

    @Override
    public void saveLeader(String teamId, String studentId) {
        teams.computeIfPresent(teamId, (id, team) -> {
            List<TeamMember> members = new ArrayList<>(team.members());
            members.replaceAll(m -> m.studentId().equals(studentId)
                    ? new TeamMember(m.id(), m.studentId(), TeamMember.LEADER, m.specialty()) : m);
            return new ProjectTeam(id, team.roundId(), team.planId(), team.applicationId(),
                    team.name(), team.status(), members);
        });
    }
}
