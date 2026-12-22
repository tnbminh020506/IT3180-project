package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.util.List;

/**
 * Tiêu chí của một học phần, đọc từ tm_course.assessment_criteria.
 *
 * @param skillWeight        tỷ lệ của phần kỹ năng, ví dụ 0.6
 * @param gradeWeight        tỷ lệ của phần điểm, ví dụ 0.4
 * @param selfDeclaredCredit giá trị của kỹ năng tự khai so với kỹ năng đã xác minh (1.0), ví dụ 0.5
 */
public record AssessmentCriteria(
        double skillWeight,
        double gradeWeight,
        double selfDeclaredCredit,
        List<CompetencyCriterion> competencies) {

    public AssessmentCriteria {
        competencies = List.copyOf(competencies);
        if (skillWeight < 0 || gradeWeight < 0 || Math.abs(skillWeight + gradeWeight - 1) > 1e-9) {
            throw new IllegalArgumentException("Tỷ lệ kỹ năng và điểm phải không âm và có tổng bằng 1");
        }
        if (selfDeclaredCredit < 0 || selfDeclaredCredit >= 1) {
            throw new IllegalArgumentException("Kỹ năng tự khai phải thấp hơn kỹ năng đã xác minh");
        }
    }
}
