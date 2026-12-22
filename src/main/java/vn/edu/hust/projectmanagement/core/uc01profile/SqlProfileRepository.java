package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Student;

@Profile("!demo")
@Repository
public class SqlProfileRepository implements IProfileRepository {
  private final Db db;

  public SqlProfileRepository(Db db) {
    this.db = db;
  }

  public StudentProfile findByStudentId(String s) {
    return db.one(StudentProfile.class, "studentId=?1", s);
  }

  public StudentProfile insertIfAbsent(String s) {
    var student = db.lock(Student.class, s);
    var p = findByStudentId(s);
    if (p == null) {
      p = new StudentProfile(student, List.of());
      db.add(p);
    }
    return p;
  }

  public void save(StudentProfile p) {
    p.updatedAt = now();
    db.flush();
  }

  public CourseCompetency findCompetency(String p, String c) {
    return db.one(CourseCompetency.class, "profileId=?1 and courseId=?2", p, c);
  }

  public void saveCompetency(CourseCompetency c) {
    db.add(c);
  }
}
