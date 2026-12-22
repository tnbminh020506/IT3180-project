package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Course;

@Profile("!demo")
@Component
public class SoftwareEngineeringCalculator extends WeightedCalculator
    implements ICompetencyCalculator {
  public String type() {
    return "SE";
  }

  public double calculate(
      StudentProfile p, List<Grade> grades, List<SkillEvidence> evidence, Course course) {
    return score(p, grades, evidence, course, "SoftwareEngineeringAcademicWeight");
  }
}
