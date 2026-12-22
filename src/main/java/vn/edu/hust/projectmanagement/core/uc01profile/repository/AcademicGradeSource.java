package vn.edu.hust.projectmanagement.core.uc01profile.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.service.IGradeSource;

/** Đọc điểm chính thức từ tm_grade_source. */
@Component
public class AcademicGradeSource implements IGradeSource {

    private final JdbcClient jdbc;

    public AcademicGradeSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "ACADEMIC_SYSTEM";
    }

    @Override
    public List<Grade> fetchGrades(String studentId) {
        return jdbc.sql("""
                        select course_code, semester, score, credits
                        from tm_grade_source
                        where student_id = :studentId
                        """)
                .param("studentId", studentId)
                .query((rs, row) -> new Grade(
                        rs.getString("course_code"), rs.getString("semester"),
                        rs.getDouble("score"), rs.getInt("credits")))
                .list();
    }
}
