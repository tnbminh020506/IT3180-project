package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;
import vn.edu.hust.projectmanagement.core.shared.Course;

public interface ICompetencyCalculator {
  String type();

  double calculate(
      StudentProfile profile, List<Grade> grades, List<SkillEvidence> evidence, Course course);
}
