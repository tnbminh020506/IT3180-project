package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Course;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowCourseCompetency")
@Table(name = "tm_course_competency")
public class CourseCompetency {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "profile_id")
  public String profileId;

  @Column(name = "course_id")
  public String courseId;

  @Column(name = "result")
  public String result;

  @Column(name = "calculated_at")
  public Instant calculatedAt;

  @Column(name = "has_missing_grades")
  public boolean hasMissingGrades;

  protected CourseCompetency() {}

  public CourseCompetency(StudentProfile p, Course c) {
    profileId = p.id;
    courseId = c.id;
  }

  public void updateResult(double value, boolean missing) {
    result = Double.toString(round(value));
    calculatedAt = now();
    hasMissingGrades = missing;
  }

  public double getResult() {
    return Double.parseDouble(result);
  }
}
