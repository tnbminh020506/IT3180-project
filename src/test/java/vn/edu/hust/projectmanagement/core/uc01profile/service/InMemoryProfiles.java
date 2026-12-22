package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.model.EnrolledCourse;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.repository.IProfileRepository;

/** Kho dữ liệu trong bộ nhớ, có hoàn tác khi giao dịch lỗi. Mã người dùng của sinh viên sv là u-sv. */
public class InMemoryProfiles implements IProfileRepository, TransactionOperations {

    static final String CRITERIA = """
            {"skillWeight":0.6,"gradeWeight":0.4,"selfDeclaredCredit":0.5,
             "competencies":[{"code":"BACKEND","skills":["Java"],"courseCodes":["IT1110"]}]}""";

    final Map<String, String> managers = new HashMap<>();
    final Map<String, List<EnrolledCourse>> enrollments = new LinkedHashMap<>();
    Map<String, StudentProfile> profiles = new HashMap<>();
    Map<String, CourseCompetency> competencies = new HashMap<>();
    boolean failOnCompetency;
    boolean failOnEvidence;
    private int nextId = 1;

    void enroll(String studentId, String courseId, String calculatorType, String criteria) {
        enrollments.computeIfAbsent(studentId, key -> new ArrayList<>())
                .add(new EnrolledCourse(courseId, calculatorType, criteria));
    }

    @Override
    public <T> T execute(TransactionCallback<T> action) {
        var savedProfiles = new HashMap<>(profiles);
        var savedCompetencies = new HashMap<>(competencies);
        try {
            TransactionStatus status = new SimpleTransactionStatus();
            return action.doInTransaction(status);
        } catch (RuntimeException e) {
            profiles = savedProfiles;
            competencies = savedCompetencies;
            throw e;
        }
    }

    @Override
    public Optional<String> findStudentId(String userId) {
        return enrollments.keySet().stream().filter(id -> userId.equals("u-" + id)).findFirst();
    }

    @Override
    public Optional<String> findCourseManager(String courseId) {
        return Optional.ofNullable(managers.get(courseId));
    }

    @Override
    public List<String> findEnrolledStudents(String courseId) {
        return enrollments.entrySet().stream()
                .filter(entry -> entry.getValue().stream().anyMatch(c -> c.courseId().equals(courseId)))
                .map(Map.Entry::getKey)
                .toList();
    }

    @Override
    public List<EnrolledCourse> findEnrolledCourses(String studentId) {
        return enrollments.getOrDefault(studentId, List.of());
    }

    @Override
    public Optional<StudentProfile> findByStudentId(String studentId) {
        return Optional.ofNullable(profiles.get(studentId));
    }

    @Override
    public boolean insertIfAbsent(String studentId, Instant at) {
        return profiles.putIfAbsent(studentId, StudentProfile.EMPTY) == null;
    }

    @Override
    public String lockProfile(String studentId) {
        if (!profiles.containsKey(studentId)) {
            throw new IllegalStateException("Chưa có hồ sơ");
        }
        return studentId;
    }

    @Override
    public void saveContent(String profileId, List<String> skills, String experience, Instant at) {
        profiles.computeIfPresent(profileId,
                (id, p) -> new StudentProfile(skills, experience, p.evidences(), p.grades()));
    }

    @Override
    public void saveGrades(String profileId, List<Grade> grades, String source) {
        profiles.computeIfPresent(profileId, (id, p) -> {
            Map<String, Grade> merged = new LinkedHashMap<>();
            p.grades().forEach(grade -> merged.put(grade.courseCode() + grade.semester(), grade));
            grades.forEach(grade -> merged.put(grade.courseCode() + grade.semester(), grade));
            return new StudentProfile(p.skills(), p.experience(), p.evidences(), List.copyOf(merged.values()));
        });
    }

    @Override
    public void addEvidence(String profileId, SkillEvidence evidence) {
        if (failOnEvidence) {
            throw new IllegalStateException("Lỗi ghi minh chứng");
        }
        profiles.computeIfPresent(profileId, (id, p) -> {
            List<SkillEvidence> evidences = new ArrayList<>(p.evidences());
            evidences.add(evidence);
            return new StudentProfile(p.skills(), p.experience(), evidences, p.grades());
        });
    }

    @Override
    public void saveCompetency(String profileId, String courseId, CompetencyResult result, Instant at) {
        if (failOnCompetency) {
            throw new IllegalStateException("Lỗi ghi năng lực");
        }
        competencies.compute(courseId + "/" + profileId, (key, old) -> new CourseCompetency(
                old == null ? "c" + nextId++ : old.id(), courseId, profileId, result,
                !profiles.get(profileId).skills().isEmpty(), at));
    }

    @Override
    public Optional<CourseCompetency> findCompetency(String courseId, String studentId) {
        return Optional.ofNullable(competencies.get(courseId + "/" + studentId));
    }

    @Override
    public List<CourseCompetency> findCompetencies(String courseId) {
        return competencies.values().stream().filter(c -> c.courseId().equals(courseId)).toList();
    }
}
