package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowGrade")
@Table(name = "tm_grade")
public class Grade {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "profile_id")
  public String profileId;

  @Column(name = "course_code")
  public String courseCode;

  @Column(name = "semester")
  public String semester;

  @Column(name = "score")
  public Double score;

  @Column(name = "credits")
  public int credits;

  @Column(name = "source")
  public String source;

  public boolean isValid() {
    return score != null && Double.isFinite(score) && score >= 0 && score <= 10 && credits > 0;
  }

  public void applyCorrection(double value) {
    score = value;
    check(isValid(), "Điểm ngoài thang");
  }
}
