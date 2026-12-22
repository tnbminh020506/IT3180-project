package vn.edu.hust.projectmanagement.core.uc02formation.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.PlanStatus;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamMember;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;

@Repository
public class SqlTeamRepository implements ITeamRepository {

    private static final String SELECT_ROUND =
            "select id, course_id, opened_at, closed_at, criteria from tm_team_formation_round ";
    private static final String SELECT_PLAN =
            "select id, round_id, version, status, finalized_at from tm_team_plan ";

    private final JdbcClient jdbc;
    private final JsonMapper json;

    public SqlTeamRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<String> findStudentId(String userId) {
        return jdbc.sql("select id from tm_student where user_id = :userId")
                .param("userId", userId).query(String.class).optional();
    }

    @Override
    public Optional<CourseStaff> findCourseStaff(String courseId) {
        return jdbc.sql("select manager_id, instructor_id from tm_course where id = :courseId")
                .param("courseId", courseId)
                .query((rs, row) -> new CourseStaff(rs.getString("manager_id"), rs.getString("instructor_id")))
                .optional();
    }

    @Override
    public boolean isEnrolled(String courseId, String studentId) {
        return jdbc.sql("""
                        select exists (select 1 from tm_enrollment
                                       where course_id = :courseId and student_id = :studentId)
                        """)
                .param("courseId", courseId).param("studentId", studentId)
                .query(Boolean.class).single();
    }

    @Override
    public void addRound(TeamFormationRound round) {
        jdbc.sql("""
                        insert into tm_team_formation_round (id, course_id, opened_at, closed_at, criteria)
                        values (:id, :courseId, :openedAt, :closedAt, cast(:criteria as jsonb))
                        """)
                .param("id", round.id())
                .param("courseId", round.courseId())
                .param("openedAt", utc(round.openedAt()))
                .param("closedAt", utc(round.closedAt()))
                .param("criteria", json.writeValueAsString(round.criteria()))
                .update();
    }

    @Override
    public List<TeamFormationRound> findRounds(String courseId) {
        return jdbc.sql(SELECT_ROUND + "where course_id = :courseId order by opened_at desc, id")
                .param("courseId", courseId).query(this::readRound).list();
    }

    @Override
    public Optional<TeamFormationRound> findRound(String roundId) {
        return jdbc.sql(SELECT_ROUND + "where id = :roundId")
                .param("roundId", roundId).query(this::readRound).optional();
    }

    @Override
    public Optional<TeamFormationRound> lockRound(String roundId) {
        return jdbc.sql(SELECT_ROUND + "where id = :roundId for update")
                .param("roundId", roundId).query(this::readRound).optional();
    }

    @Override
    public void saveCriteria(String roundId, MatchingCriteria criteria) {
        jdbc.sql("update tm_team_formation_round set criteria = cast(:criteria as jsonb) where id = :roundId")
                .param("criteria", json.writeValueAsString(criteria))
                .param("roundId", roundId)
                .update();
    }

    @Override
    public boolean isFinalized(String roundId) {
        return jdbc.sql("""
                        select exists (select 1 from tm_team_plan
                                       where round_id = :roundId and status = 'FINAL')
                        """)
                .param("roundId", roundId).query(Boolean.class).single();
    }

    @Override
    public boolean topicBelongsToRound(String topicId, String roundId) {
        return jdbc.sql("""
                        select exists (select 1 from tm_topic t
                                       join tm_topic_registration_round r on r.id = t.round_id
                                       where t.id = :topicId and r.formation_round_id = :roundId)
                        """)
                .param("topicId", topicId).param("roundId", roundId)
                .query(Boolean.class).single();
    }

    @Override
    public List<ParticipationRegistration> findRegistrations(String roundId) {
        return jdbc.sql("""
                        select id, round_id, student_id, application_id, preferred_topic_id,
                               competency_id, preferred_role, preference
                        from tm_participation_registration
                        where round_id = :roundId
                        order by student_id
                        """)
                .param("roundId", roundId)
                .query((rs, row) -> new ParticipationRegistration(
                        rs.getString("id"), rs.getString("round_id"), rs.getString("student_id"),
                        rs.getString("application_id"), rs.getString("preferred_topic_id"),
                        rs.getString("competency_id"), rs.getString("preferred_role"),
                        rs.getString("preference")))
                .list();
    }

    @Override
    public void addRegistration(ParticipationRegistration registration) {
        bind(jdbc.sql("""
                insert into tm_participation_registration
                    (id, round_id, student_id, application_id, preferred_topic_id,
                     competency_id, preferred_role, preference)
                values (:id, :roundId, :studentId, :applicationId, :topicId, :competencyId, :role, :preference)
                """), registration)
                .param("roundId", registration.roundId())
                .param("studentId", registration.studentId())
                .update();
    }

    @Override
    public void saveRegistration(ParticipationRegistration registration) {
        bind(jdbc.sql("""
                update tm_participation_registration
                set application_id = :applicationId, preferred_topic_id = :topicId,
                    competency_id = :competencyId, preferred_role = :role, preference = :preference
                where id = :id
                """), registration).update();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, ParticipationRegistration r) {
        return sql.param("id", r.id())
                .param("applicationId", r.applicationId(), Types.VARCHAR)
                .param("topicId", r.preferredTopicId(), Types.VARCHAR)
                .param("competencyId", r.competencyId(), Types.VARCHAR)
                .param("role", r.preferredRole())
                .param("preference", r.preference(), Types.VARCHAR);
    }

    @Override
    public Optional<TeamApplication> findApplication(String applicationId) {
        return jdbc.sql("""
                        select id, round_id, sender_id, additional_criteria
                        from tm_team_application
                        where id = :applicationId
                        """)
                .param("applicationId", applicationId)
                .query((rs, row) -> new TeamApplication(
                        rs.getString("id"), rs.getString("round_id"),
                        rs.getString("sender_id"), rs.getString("additional_criteria")))
                .optional();
    }

    @Override
    public void addApplication(TeamApplication application) {
        jdbc.sql("""
                        insert into tm_team_application (id, round_id, sender_id, additional_criteria)
                        values (:id, :roundId, :senderId, :criteria)
                        """)
                .param("id", application.id())
                .param("roundId", application.roundId())
                .param("senderId", application.senderId(), Types.VARCHAR)
                .param("criteria", application.additionalCriteria(), Types.VARCHAR)
                .update();
    }

    @Override
    public void saveSender(String applicationId, String senderId) {
        jdbc.sql("update tm_team_application set sender_id = :senderId where id = :applicationId")
                .param("senderId", senderId, Types.VARCHAR)
                .param("applicationId", applicationId)
                .update();
    }

    @Override
    public boolean hasFinalTopic(String applicationId) {
        return jdbc.sql("""
                        select exists (select 1 from tm_topic_registration
                                       where application_id = :applicationId and status = 'FINAL')
                        """)
                .param("applicationId", applicationId).query(Boolean.class).single();
    }

    @Override
    public List<TeamPlan> findPlans(String roundId) {
        return jdbc.sql(SELECT_PLAN + "where round_id = :roundId order by id")
                .param("roundId", roundId).query(this::readPlan).list().stream()
                .map(this::withAllocations).toList();
    }

    @Override
    public Optional<TeamPlan> findPlan(String planId) {
        return jdbc.sql(SELECT_PLAN + "where id = :planId")
                .param("planId", planId).query(this::readPlan).optional()
                .map(this::withAllocations);
    }

    private TeamPlan withAllocations(TeamPlan plan) {
        List<TeamAllocation> allocations = jdbc.sql("""
                        select a.registration_id, a.proposed_team, a.proposed_role
                        from tm_team_allocation a
                        join tm_participation_registration r on r.id = a.registration_id
                        where a.plan_id = :planId
                        order by a.proposed_team nulls last, r.student_id
                        """)
                .param("planId", plan.id())
                .query((rs, row) -> new TeamAllocation(rs.getString("registration_id"),
                        rs.getString("proposed_team"), rs.getString("proposed_role")))
                .list();
        return new TeamPlan(plan.id(), plan.roundId(), plan.version(),
                plan.status(), plan.finalizedAt(), allocations);
    }

    @Override
    public void replaceDraft(TeamPlan plan) {
        jdbc.sql("update tm_team_plan set status = 'REPLACED' where round_id = :roundId and status = 'DRAFT'")
                .param("roundId", plan.roundId()).update();
        jdbc.sql("""
                        insert into tm_team_plan (id, round_id, version, status)
                        values (:id, :roundId, :version, :status)
                        """)
                .param("id", plan.id())
                .param("roundId", plan.roundId())
                .param("version", plan.version())
                .param("status", plan.status().name())
                .update();
        for (TeamAllocation allocation : plan.allocations()) {
            jdbc.sql("""
                            insert into tm_team_allocation
                                (id, plan_id, registration_id, proposed_team, proposed_role)
                            values (:id, :planId, :registrationId, :team, :role)
                            """)
                    .param("id", UUID.randomUUID().toString())
                    .param("planId", plan.id())
                    .param("registrationId", allocation.registrationId())
                    .param("team", allocation.proposedTeam(), Types.VARCHAR)
                    .param("role", allocation.proposedRole(), Types.VARCHAR)
                    .update();
        }
    }

    @Override
    public void savePlan(TeamPlan plan) {
        jdbc.sql("""
                        update tm_team_plan
                        set version = :version, status = :status, finalized_at = :finalizedAt
                        where id = :id
                        """)
                .param("version", plan.version())
                .param("status", plan.status().name())
                .param("finalizedAt", plan.finalizedAt() == null ? null : utc(plan.finalizedAt()),
                        Types.TIMESTAMP_WITH_TIMEZONE)
                .param("id", plan.id())
                .update();
        for (TeamAllocation allocation : plan.allocations()) {
            jdbc.sql("""
                            update tm_team_allocation set proposed_team = :team
                            where plan_id = :planId and registration_id = :registrationId
                            """)
                    .param("team", allocation.proposedTeam(), Types.VARCHAR)
                    .param("planId", plan.id())
                    .param("registrationId", allocation.registrationId())
                    .update();
        }
    }

    @Override
    public void saveFinal(TeamPlan plan, List<ProjectTeam> teams) {
        savePlan(plan);
        for (ProjectTeam team : teams) {
            jdbc.sql("""
                            insert into tm_project_team (id, round_id, plan_id, application_id, name, status)
                            values (:id, :roundId, :planId, :applicationId, :name, :status)
                            """)
                    .param("id", team.id())
                    .param("roundId", team.roundId())
                    .param("planId", team.planId())
                    .param("applicationId", team.applicationId())
                    .param("name", team.name())
                    .param("status", team.status())
                    .update();
            for (TeamMember member : team.members()) {
                jdbc.sql("""
                                insert into tm_team_member (id, team_id, student_id, team_role, specialty)
                                values (:id, :teamId, :studentId, :teamRole, :specialty)
                                """)
                        .param("id", member.id())
                        .param("teamId", team.id())
                        .param("studentId", member.studentId())
                        .param("teamRole", member.teamRole())
                        .param("specialty", member.specialty())
                        .update();
            }
        }
    }

    @Override
    public Optional<ProjectTeam> findTeam(String teamId) {
        List<TeamMember> members = jdbc.sql("""
                        select id, student_id, team_role, specialty
                        from tm_team_member
                        where team_id = :teamId
                        order by student_id
                        """)
                .param("teamId", teamId)
                .query((rs, row) -> new TeamMember(rs.getString("id"), rs.getString("student_id"),
                        rs.getString("team_role"), rs.getString("specialty")))
                .list();
        return jdbc.sql("""
                        select id, round_id, plan_id, application_id, name, status
                        from tm_project_team
                        where id = :teamId
                        """)
                .param("teamId", teamId)
                .query((rs, row) -> new ProjectTeam(rs.getString("id"), rs.getString("round_id"),
                        rs.getString("plan_id"), rs.getString("application_id"),
                        rs.getString("name"), rs.getString("status"), members))
                .optional();
    }

    @Override
    public void saveLeader(String teamId, String studentId) {
        jdbc.sql("""
                        update tm_team_member set team_role = 'LEADER'
                        where team_id = :teamId and student_id = :studentId
                        """)
                .param("teamId", teamId).param("studentId", studentId).update();
    }

    private TeamFormationRound readRound(ResultSet rs, int row) throws SQLException {
        return new TeamFormationRound(rs.getString("id"), rs.getString("course_id"),
                instant(rs, "opened_at"), instant(rs, "closed_at"),
                json.readValue(rs.getString("criteria"), MatchingCriteria.class));
    }

    private TeamPlan readPlan(ResultSet rs, int row) throws SQLException {
        return new TeamPlan(rs.getString("id"), rs.getString("round_id"), rs.getInt("version"),
                PlanStatus.valueOf(rs.getString("status")), instant(rs, "finalized_at"), List.of());
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime utc(Instant at) {
        return at.atOffset(ZoneOffset.UTC);
    }
}
