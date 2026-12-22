package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.time.Instant;

/** Năng lực của một sinh viên trong một học phần. Giữ nguyên id khi tính lại vì UC02 tham chiếu đến id này. */
public record CourseCompetency(
        String id,
        String courseId,
        String studentId,
        CompetencyResult result,
        boolean profileComplete,
        Instant calculatedAt) {
}
