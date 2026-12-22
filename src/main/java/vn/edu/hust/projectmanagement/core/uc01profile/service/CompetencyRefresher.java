package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.projectmanagement.core.uc01profile.model.AssessmentCriteria;
import vn.edu.hust.projectmanagement.core.uc01profile.model.EnrolledCourse;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.repository.IProfileRepository;

/** Tính lại năng lực cho mọi học phần sinh viên đang ghi danh. Gọi trong giao dịch đã khóa hồ sơ. */
@Component
public class CompetencyRefresher {

    private static final Logger log = LoggerFactory.getLogger(CompetencyRefresher.class);

    private final IProfileRepository profiles;
    private final Map<String, ICompetencyCalculator> calculators;
    private final JsonMapper json;

    public CompetencyRefresher(
            IProfileRepository profiles, List<ICompetencyCalculator> calculators, JsonMapper json) {
        this.profiles = profiles;
        this.calculators = calculators.stream()
                .collect(Collectors.toMap(ICompetencyCalculator::type, Function.identity()));
        this.json = json;
    }

    void refreshAll(String studentId, String profileId, Instant at) {
        StudentProfile profile = profiles.findByStudentId(studentId).orElseThrow();
        for (EnrolledCourse course : profiles.findEnrolledCourses(studentId)) {
            ICompetencyCalculator calculator = calculators.get(course.calculatorType());
            Optional<AssessmentCriteria> criteria = readCriteria(course);
            if (calculator == null || criteria.isEmpty()) {
                // Học phần cấu hình sai không được chặn sinh viên lưu hồ sơ.
                log.warn("Bỏ qua học phần {}: calculator_type hoặc assessment_criteria không hợp lệ",
                        course.courseId());
                continue;
            }
            profiles.saveCompetency(
                    profileId, course.courseId(), calculator.calculate(profile, criteria.get()), at);
        }
    }

    private Optional<AssessmentCriteria> readCriteria(EnrolledCourse course) {
        try {
            return Optional.ofNullable(json.readValue(course.assessmentCriteria(), AssessmentCriteria.class));
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }
}
