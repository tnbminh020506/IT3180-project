package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyScore;

/** Giao diện công khai cho module khác đọc năng lực. Không dùng repository của UC01 trực tiếp. */
public interface CourseCompetencyQuery {

    Optional<CourseCompetencyView> find(String courseId, String studentId);

    List<CourseCompetencyView> findAll(String courseId);

    /** profileComplete là true khi hồ sơ có ít nhất một kỹ năng. */
    record CourseCompetencyView(
            String competencyId, String courseId, String studentId,
            List<CompetencyScore> scores, boolean hasMissingGrades,
            boolean profileComplete, Instant calculatedAt) {
    }
}
