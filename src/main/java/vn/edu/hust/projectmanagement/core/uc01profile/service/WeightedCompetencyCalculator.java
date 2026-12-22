package vn.edu.hust.projectmanagement.core.uc01profile.service;

import vn.edu.hust.projectmanagement.core.uc01profile.model.AssessmentCriteria;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyCriterion;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyScore;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillStatus;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Công thức chung: kết hợp kỹ năng và điểm theo tỷ lệ trong tiêu chí của học phần.
 * Lớp con có thể ghi đè {@link #score} khi học phần cần cách tính khác.
 */
abstract class WeightedCompetencyCalculator implements ICompetencyCalculator {

    private static final double MAX_GRADE = 10.0;

    @Override
    public CompetencyResult calculate(StudentProfile profile, AssessmentCriteria criteria) {
        List<CompetencyScore> scores = new ArrayList<>();
        boolean hasMissingGrades = false;

        for (CompetencyCriterion competency : criteria.competencies()) {
            List<SkillStatus> skills = competency.skills().stream().map(profile::statusOf).toList();
            List<Grade> grades = findGrades(profile, competency);
            hasMissingGrades |= grades.size() < competency.courseCodes().size();
            scores.add(new CompetencyScore(
                    competency.code(), score(skills, averageGrade(grades), criteria)));
        }
        return new CompetencyResult(scores, hasMissingGrades);
    }

    /**
     * Tính điểm một năng lực, kết quả từ 0 đến 1.
     *
     * @param skills   tình trạng từng kỹ năng tiêu chí yêu cầu, luôn có ít nhất một phần tử
     * @param grade    điểm trung bình các môn liên quan, đã đổi về thang 0–1; rỗng khi không có điểm
     * @param criteria tỷ lệ kỹ năng, tỷ lệ điểm và giá trị của kỹ năng tự khai
     */
    double score(List<SkillStatus> skills, OptionalDouble grade, AssessmentCriteria criteria) {
        double total = 0;
        for (SkillStatus skill : skills) {
            total += switch (skill) {
                case VERIFIED -> 1;
                case SELF_DECLARED -> criteria.selfDeclaredCredit();
                case MISSING -> 0;
            };
        }
        double skillScore = total / skills.size();

        // Thiếu điểm thì không trừ phần điểm, việc thiếu được báo qua hasMissingGrades.
        if (grade.isEmpty()) {
            return skillScore;
        }
        return criteria.skillWeight() * skillScore + criteria.gradeWeight() * grade.getAsDouble();
    }

    /** Mỗi môn lấy lần có điểm cao nhất. Môn chưa có điểm bị bỏ qua. */
    private static List<Grade> findGrades(StudentProfile profile, CompetencyCriterion competency) {
        return competency.courseCodes().stream()
                .map(code -> profile.grades().stream()
                        .filter(grade -> grade.courseCode().equals(code))
                        .max(Comparator.comparingDouble(Grade::score)))
                .flatMap(Optional::stream)
                .toList();
    }

    /** Trung bình theo tín chỉ, đổi về thang 0–1. */
    private static OptionalDouble averageGrade(List<Grade> grades) {
        if (grades.isEmpty()) {
            return OptionalDouble.empty();
        }
        double total = grades.stream().mapToDouble(grade -> grade.score() * grade.credits()).sum();
        int credits = grades.stream().mapToInt(Grade::credits).sum();
        return OptionalDouble.of(total / credits / MAX_GRADE);
    }
}
