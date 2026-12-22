package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Profile("!demo")
@Repository
public class AcademicGradeSource implements IGradeSource {
  private final JdbcTemplate sql;

  public AcademicGradeSource(JdbcTemplate sql) {
    this.sql = sql;
  }

  public List<Grade> fetchGrades(String s) {
    return sql.query(
        "select * from tm_grade_source where student_id=?",
        (r, i) -> {
          var g = new Grade();
          g.source = "ACADEMIC";
          g.courseCode = r.getString("course_code");
          g.semester = r.getString("semester");
          g.credits = r.getInt("credits");
          g.score = r.getDouble("score");
          return g;
        },
        s);
  }
}
