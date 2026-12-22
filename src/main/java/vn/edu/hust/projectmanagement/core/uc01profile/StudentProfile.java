package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hust.projectmanagement.core.shared.Rules;
import vn.edu.hust.projectmanagement.core.shared.Student;

@Entity(name = "RowStudentProfile")
@Table(name = "tm_student_profile")
public class StudentProfile {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "student_id")
  public String studentId;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "skills")
  public String skills;

  @Column(name = "experience")
  public String experience;

  @Column(name = "updated_at")
  public Instant updatedAt;

  protected StudentProfile() {}

  public StudentProfile(Student student, List<Grade> grades) {
    studentId = student.id;
    updateSkills(List.of());
    applyGradeUpdates(grades);
  }

  public boolean canEdit(String student) {
    return studentId.equals(student);
  }

  public void updateSkills(List<String> values) {
    skills = json(need(values).stream().map(Rules::need).map(String::strip).distinct().toList());
    updatedAt = now();
  }

  public void updateExperience(String text) {
    experience = text;
    updatedAt = now();
  }

  public void attachEvidence(SkillEvidence item) {
    item.profileId = id;
    updatedAt = now();
  }

  public void applyGradeUpdates(List<Grade> grades) {
    grades.forEach(
        g -> {
          check(g.isValid(), "Điểm không hợp lệ");
          g.profileId = id;
        });
    updatedAt = now();
  }
}
