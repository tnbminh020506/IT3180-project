package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.shared.Identity;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class ProfileController {
  private final CourseManager manager;
  private final ProfileService profiles;
  private final Identity actor;

  public ProfileController(CourseManager manager, ProfileService profiles, Identity actor) {
    this.manager = manager;
    this.profiles = profiles;
    this.actor = actor;
  }

  @GetMapping("/profile/courses")
  public Object courses() {
    return profiles.student(actor.student()).getEnrolledCourses(profiles);
  }

  record Edit(List<String> skills, String experience) {}

  @PostMapping("/courses/{course}/profiles")
  public void ensure(@PathVariable String course) {
    manager.ensureProfiles(course);
  }

  @GetMapping("/profile")
  public Object view() {
    return profiles.student(actor.student()).viewProfile(profiles);
  }

  @PutMapping("/profile")
  public Object requestProfileUpdate(@RequestBody Edit data) {
    return profiles
        .student(actor.student())
        .requestProfileUpdate(profiles, data.skills(), data.experience());
  }

  @PostMapping("/profile/evidence")
  public Object requestEvidenceUpload(
      @RequestParam org.springframework.web.multipart.MultipartFile file,
      @RequestParam(required = false) String description) {
    return profiles.student(actor.student()).requestEvidenceUpload(profiles, file, description);
  }

  @PostMapping("/profile/sync")
  public void sync() {
    profiles.syncGrades(actor.student());
  }
}
