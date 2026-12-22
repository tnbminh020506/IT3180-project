package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class CourseCompetencyQuery implements ICompetencyReader {
  private final IProfileRepository profiles;

  public CourseCompetencyQuery(IProfileRepository profiles) {
    this.profiles = profiles;
  }

  public CourseCompetency get(String s, String c) {
    return found(profiles.findCompetency(found(profiles.findByStudentId(s)).id, c));
  }

  public boolean isProfileComplete(String s) {
    var p = profiles.findByStudentId(s);
    return p != null && JSON.readTree(p.skills).size() > 0;
  }
}
