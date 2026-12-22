package vn.edu.hust.projectmanagement.core.uc01profile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import vn.edu.hust.projectmanagement.core.uc01profile.model.AssessmentCriteria;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyCriterion;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SoftwareEngineeringCalculatorTest {

    private static final double DELTA = 1e-9;
    private static final SkillEvidence JAVA_VERIFIED =
            evidence(VerificationStatus.VERIFIED);

    private final SoftwareEngineeringCalculator calculator = new SoftwareEngineeringCalculator();

    @Test
    @DisplayName("Kết hợp kỹ năng đã xác minh, kỹ năng tự khai và điểm")
    void combinesSkillsAndGrades() {
        CompetencyResult result = calculate(
                List.of("Java", "SQL"), List.of(JAVA_VERIFIED), List.of(grade("IT1110", 8, 3)), "IT1110");

        assertEquals(0.77, result.scores().getFirst().score(), DELTA);
        assertEquals("BACKEND", result.scores().getFirst().code());
        assertFalse(result.hasMissingGrades());
    }

    @Test
    @DisplayName("Thiếu điểm thì chỉ tính phần kỹ năng và đánh dấu thiếu")
    void usesOnlySkillsWhenGradesAreMissing() {
        CompetencyResult result = calculate(
                List.of("Java", "SQL"), List.of(JAVA_VERIFIED), List.of(), "IT1110");

        assertEquals(0.75, result.scores().getFirst().score(), DELTA);
        assertTrue(result.hasMissingGrades());
    }

    @Test
    @DisplayName("Điểm 0 là điểm thật, khác với thiếu điểm")
    void treatsZeroGradeAsRealGrade() {
        CompetencyResult result = calculate(
                List.of("Java", "SQL"), List.of(JAVA_VERIFIED), List.of(grade("IT1110", 0, 3)), "IT1110");

        assertEquals(0.45, result.scores().getFirst().score(), DELTA);
        assertFalse(result.hasMissingGrades());
    }

    @Test
    @DisplayName("Kỹ năng đã xác minh có điểm cao hơn kỹ năng tự khai")
    void verifiedSkillScoresHigherThanSelfDeclared() {
        double selfDeclared = calculate(List.of("Java"), List.of(), List.of()).scores().getFirst().score();
        double verified = calculate(List.of("Java"), List.of(JAVA_VERIFIED), List.of())
                .scores().getFirst().score();

        assertEquals(0.25, selfDeclared, DELTA);
        assertEquals(0.5, verified, DELTA);
    }

    @Test
    @DisplayName("Minh chứng chờ xác minh hoặc bị từ chối không nâng điểm")
    void ignoresEvidenceThatIsNotVerified() {
        List<SkillEvidence> evidences = List.of(
                evidence(VerificationStatus.PENDING),
                evidence(VerificationStatus.REJECTED));

        assertEquals(0.25, calculate(List.of("Java"), evidences, List.of())
                .scores().getFirst().score(), DELTA);
    }

    @Test
    @DisplayName("Không khai kỹ năng nào thì được 0, kể cả khi có minh chứng")
    void undeclaredSkillsScoreZero() {
        assertEquals(0, calculate(List.of(), List.of(JAVA_VERIFIED), List.of())
                .scores().getFirst().score(), DELTA);
    }

    @Test
    @DisplayName("Tên kỹ năng không phân biệt hoa thường và khoảng trắng hai đầu")
    void matchesSkillNamesIgnoringCaseAndSpaces() {
        assertEquals(0.5, calculate(List.of(" java "), List.of(JAVA_VERIFIED), List.of())
                .scores().getFirst().score(), DELTA);
    }

    @Test
    @DisplayName("Môn học lại lấy điểm cao nhất, trung bình theo tín chỉ")
    void usesBestAttemptAndCredits() {
        List<Grade> grades = List.of(
                grade("IT1110", 4, 3), grade("IT1110", 8, 3), grade("IT3290", 6, 1));

        // Kỹ năng 0.75; điểm (8 * 3 + 6 * 1) / 4 / 10 = 0.75.
        assertEquals(0.75, calculate(List.of("Java", "SQL"), List.of(JAVA_VERIFIED), grades, "IT1110", "IT3290")
                .scores().getFirst().score(), DELTA);
    }

    @Test
    @DisplayName("Thiếu một trong các môn thì dùng môn đã có và đánh dấu thiếu")
    void usesAvailableGradesWhenSomeAreMissing() {
        CompetencyResult result = calculate(List.of("Java", "SQL"), List.of(JAVA_VERIFIED),
                List.of(grade("IT1110", 8, 3)), "IT1110", "IT3290");

        assertEquals(0.77, result.scores().getFirst().score(), DELTA);
        assertTrue(result.hasMissingGrades());
    }

    /** Năng lực BACKEND cần Java và SQL; tỷ lệ 60/40; kỹ năng tự khai tính 0.5. */
    private CompetencyResult calculate(
            List<String> skills, List<SkillEvidence> evidences, List<Grade> grades, String... courseCodes) {
        AssessmentCriteria criteria = new AssessmentCriteria(0.6, 0.4, 0.5,
                List.of(new CompetencyCriterion("BACKEND", List.of("Java", "SQL"), List.of(courseCodes))));
        return calculator.calculate(new StudentProfile(skills, null, evidences, grades), criteria);
    }

    private static SkillEvidence evidence(VerificationStatus status) {
        return new SkillEvidence("ev", "OTHER", "file", null, status, Set.of("Java"), null);
    }

    private static Grade grade(String courseCode, double score, int credits) {
        return new Grade(courseCode, "20251", score, credits);
    }
}
