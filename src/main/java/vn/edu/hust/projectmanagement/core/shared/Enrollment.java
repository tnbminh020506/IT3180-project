package vn.edu.hust.projectmanagement.core.shared;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowEnrollment")
@Table(name = "tm_enrollment")
public class Enrollment {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "course_id")
  public String courseId;

  @Column(name = "student_id")
  public String studentId;
}
