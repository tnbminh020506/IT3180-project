package vn.edu.hust.projectmanagement.core.shared;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import vn.edu.hust.projectmanagement.core.uc01profile.ProfileService;
import vn.edu.hust.projectmanagement.core.uc01profile.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.StudentProfile;

@Entity(name = "RowStudent")
@Table(name = "tm_student")
public class Student {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "user_id")
  public String userId;

  @Column(name = "class_name")
  public String className;

  public Object viewProfile(ProfileService service) {
    return service.viewProfile(id);
  }

  public List<Course> getEnrolledCourses(ProfileService service) {
    return service.getEnrolledCourses(id);
  }

  public StudentProfile requestProfileUpdate(
      ProfileService service, List<String> skills, String experience) {
    return service.updateProfile(id, skills, experience);
  }

  public SkillEvidence requestEvidenceUpload(
      ProfileService service,
      org.springframework.web.multipart.MultipartFile file,
      String description) {
    return service.addEvidence(id, file, description);
  }

  public boolean owns(String user) {
    return userId.equals(user);
  }
}
