package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Enrollment;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;

@Profile("!demo")
@Service
@Transactional
public class CourseManager {
  private final Db db;
  private final ProfileService profiles;
  private final ICourseAccessReader access;
  private final Identity actor;

  public CourseManager(Db db, ProfileService profiles, ICourseAccessReader access, Identity actor) {
    this.db = db;
    this.profiles = profiles;
    this.access = access;
    this.actor = actor;
  }

  public void ensureProfiles(String course) {
    allow(access.isCourseManager(course, actor.user()));
    for (var e : db.list(Enrollment.class, "courseId=?1 order by studentId", course))
      profiles.getOrCreateProfile(e.studentId);
  }
}
