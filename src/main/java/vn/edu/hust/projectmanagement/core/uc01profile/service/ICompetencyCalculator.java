package vn.edu.hust.projectmanagement.core.uc01profile.service;

import vn.edu.hust.projectmanagement.core.uc01profile.model.AssessmentCriteria;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;

/** Cách tính năng lực của một học phần, chọn qua tm_course.calculator_type. */
public interface ICompetencyCalculator {

    /** Giá trị tương ứng trong tm_course.calculator_type. */
    String type();

    CompetencyResult calculate(StudentProfile profile, AssessmentCriteria criteria);
}
