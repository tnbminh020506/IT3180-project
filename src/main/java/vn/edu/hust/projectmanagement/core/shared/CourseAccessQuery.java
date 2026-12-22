package vn.edu.hust.projectmanagement.core.shared;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class CourseAccessQuery implements ICourseAccessReader {
  final Db db;

  CourseAccessQuery(Db db) {
    this.db = db;
  }

  public boolean isInstructor(String c, String u) {
    return db.get(Course.class, c).instructorId.equals(u);
  }

  public boolean isCourseManager(String c, String u) {
    return db.get(Course.class, c).managerId.equals(u);
  }
}
