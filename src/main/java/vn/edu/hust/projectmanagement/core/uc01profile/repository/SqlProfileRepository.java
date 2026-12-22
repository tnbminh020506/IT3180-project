package vn.edu.hust.projectmanagement.core.uc01profile.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyScore;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.model.EnrolledCourse;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;

@Repository
public class SqlProfileRepository implements IProfileRepository {

    private static final String SELECT_COMPETENCY = """
            select c.id, c.course_id, p.student_id, c.result, c.has_missing_grades, c.calculated_at,
                   jsonb_array_length(p.skills) > 0 as profile_complete
            from tm_course_competency c
            join tm_student_profile p on p.id = c.profile_id
            where c.course_id = :courseId
            """;

    private final JdbcClient jdbc;
    private final JsonMapper json;

    public SqlProfileRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<String> findStudentId(String userId) {
        return jdbc.sql("select id from tm_student where user_id = :userId")
                .param("userId", userId).query(String.class).optional();
    }

    @Override
    public Optional<String> findCourseManager(String courseId) {
        return jdbc.sql("select manager_id from tm_course where id = :courseId")
                .param("courseId", courseId).query(String.class).optional();
    }

    @Override
    public List<String> findEnrolledStudents(String courseId) {
        return jdbc.sql("select student_id from tm_enrollment where course_id = :courseId order by student_id")
                .param("courseId", courseId).query(String.class).list();
    }

    @Override
    public List<EnrolledCourse> findEnrolledCourses(String studentId) {
        return jdbc.sql("""
                        select c.id, c.calculator_type, c.assessment_criteria
                        from tm_enrollment e
                        join tm_course c on c.id = e.course_id
                        where e.student_id = :studentId
                        order by c.id
                        """)
                .param("studentId", studentId)
                .query((rs, row) -> new EnrolledCourse(
                        rs.getString("id"), rs.getString("calculator_type"), rs.getString("assessment_criteria")))
                .list();
    }

    @Override
    public Optional<StudentProfile> findByStudentId(String studentId) {
        record Row(String id, String skills, String experience) {
        }
        return jdbc.sql("select id, skills, experience from tm_student_profile where student_id = :studentId")
                .param("studentId", studentId)
                .query((rs, row) -> new Row(
                        rs.getString("id"), rs.getString("skills"), rs.getString("experience")))
                .optional()
                .map(row -> new StudentProfile(
                        readNames(row.skills()), row.experience(), findEvidences(row.id()), findGrades(row.id())));
    }

    private List<SkillEvidence> findEvidences(String profileId) {
        return jdbc.sql("""
                        select id, evidence_type, file_id, description, verification_status,
                               verified_skills, verified_at
                        from tm_skill_evidence
                        where profile_id = :profileId
                        order by id
                        """)
                .param("profileId", profileId)
                .query((rs, row) -> new SkillEvidence(
                        rs.getString("id"),
                        rs.getString("evidence_type"),
                        rs.getString("file_id"),
                        rs.getString("description"),
                        VerificationStatus.valueOf(rs.getString("verification_status")),
                        Set.copyOf(readNames(rs.getString("verified_skills"))),
                        instant(rs, "verified_at")))
                .list();
    }

    private List<Grade> findGrades(String profileId) {
        return jdbc.sql("""
                        select course_code, semester, score, credits
                        from tm_grade
                        where profile_id = :profileId
                        order by semester, course_code
                        """)
                .param("profileId", profileId)
                .query((rs, row) -> new Grade(
                        rs.getString("course_code"), rs.getString("semester"),
                        rs.getDouble("score"), rs.getInt("credits")))
                .list();
    }

    @Override
    public boolean insertIfAbsent(String studentId, Instant at) {
        return jdbc.sql("""
                        insert into tm_student_profile (id, student_id, skills, updated_at)
                        values (:id, :studentId, '[]'::jsonb, :at)
                        on conflict (student_id) do nothing
                        """)
                .param("id", newId())
                .param("studentId", studentId)
                .param("at", utc(at))
                .update() == 1;
    }

    @Override
    public String lockProfile(String studentId) {
        return jdbc.sql("select id from tm_student_profile where student_id = :studentId for update")
                .param("studentId", studentId).query(String.class).single();
    }

    @Override
    public void saveContent(String profileId, List<String> skills, String experience, Instant at) {
        jdbc.sql("""
                        update tm_student_profile
                        set skills = cast(:skills as jsonb), experience = :experience, updated_at = :at
                        where id = :profileId
                        """)
                .param("skills", json.writeValueAsString(skills))
                .param("experience", experience)
                .param("at", utc(at))
                .param("profileId", profileId)
                .update();
    }

    @Override
    public void saveGrades(String profileId, List<Grade> grades, String source) {
        for (Grade grade : grades) {
            jdbc.sql("""
                            insert into tm_grade (id, profile_id, course_code, semester, score, credits, source)
                            values (:id, :profileId, :courseCode, :semester, :score, :credits, :source)
                            on conflict (profile_id, course_code, semester) do update
                            set score = excluded.score, credits = excluded.credits, source = excluded.source
                            """)
                    .param("id", newId())
                    .param("profileId", profileId)
                    .param("courseCode", grade.courseCode())
                    .param("semester", grade.semester())
                    .param("score", grade.score())
                    .param("credits", grade.credits())
                    .param("source", source)
                    .update();
        }
    }

    @Override
    public void addEvidence(String profileId, SkillEvidence evidence) {
        jdbc.sql("""
                        insert into tm_skill_evidence (id, profile_id, file_id, evidence_type, description,
                                                       verification_status, verified_skills, verified_at)
                        values (:id, :profileId, :fileId, :type, :description,
                                :status, cast(:verifiedSkills as jsonb), :verifiedAt)
                        """)
                .param("id", evidence.id())
                .param("profileId", profileId)
                .param("fileId", evidence.fileId())
                .param("type", evidence.evidenceType())
                .param("description", evidence.description())
                .param("status", evidence.status().name())
                .param("verifiedSkills", json.writeValueAsString(evidence.verifiedSkills()))
                .param("verifiedAt", evidence.verifiedAt() == null ? null : utc(evidence.verifiedAt()),
                        java.sql.Types.TIMESTAMP_WITH_TIMEZONE)
                .update();
    }

    @Override
    public void saveCompetency(String profileId, String courseId, CompetencyResult result, Instant at) {
        jdbc.sql("""
                        insert into tm_course_competency
                            (id, profile_id, course_id, result, calculated_at, has_missing_grades)
                        values (:id, :profileId, :courseId, :result, :at, :missing)
                        on conflict (profile_id, course_id) do update
                        set result = excluded.result, calculated_at = excluded.calculated_at,
                            has_missing_grades = excluded.has_missing_grades
                        """)
                .param("id", newId())
                .param("profileId", profileId)
                .param("courseId", courseId)
                .param("result", json.writeValueAsString(result.scores()))
                .param("at", utc(at))
                .param("missing", result.hasMissingGrades())
                .update();
    }

    @Override
    public Optional<CourseCompetency> findCompetency(String courseId, String studentId) {
        return jdbc.sql(SELECT_COMPETENCY + " and p.student_id = :studentId")
                .param("courseId", courseId).param("studentId", studentId)
                .query(this::readCompetency).optional();
    }

    @Override
    public List<CourseCompetency> findCompetencies(String courseId) {
        return jdbc.sql(SELECT_COMPETENCY + " order by p.student_id")
                .param("courseId", courseId).query(this::readCompetency).list();
    }

    private CourseCompetency readCompetency(ResultSet rs, int row) throws SQLException {
        String result = rs.getString("result");
        List<CompetencyScore> scores = result == null
                ? List.of() : Arrays.asList(json.readValue(result, CompetencyScore[].class));
        return new CourseCompetency(
                rs.getString("id"), rs.getString("course_id"), rs.getString("student_id"),
                new CompetencyResult(scores, rs.getBoolean("has_missing_grades")),
                rs.getBoolean("profile_complete"), instant(rs, "calculated_at"));
    }

    private List<String> readNames(String value) {
        return value == null ? List.of() : Arrays.asList(json.readValue(value, String[].class));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime utc(Instant at) {
        return at.atOffset(ZoneOffset.UTC);
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
