package vn.edu.hust.projectmanagement.core.uc01profile.repository;

import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyResult;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.model.EnrolledCourse;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface IProfileRepository {

    Optional<String> findStudentId(String userId);

    Optional<String> findCourseManager(String courseId);

    List<String> findEnrolledStudents(String courseId);

    List<EnrolledCourse> findEnrolledCourses(String studentId);

    Optional<StudentProfile> findByStudentId(String studentId);

    /** Tạo hồ sơ rỗng, trả về false nếu sinh viên đã có hồ sơ. */
    boolean insertIfAbsent(String studentId, Instant at);

    /** Khóa hồ sơ đến hết giao dịch và trả về id. Hồ sơ phải tồn tại. */
    String lockProfile(String studentId);

    void saveContent(String profileId, List<String> skills, String experience, Instant at);

    /** Thêm điểm mới, sửa điểm đã có theo môn và học kỳ. */
    void saveGrades(String profileId, List<Grade> grades, String source);

    void addEvidence(String profileId, SkillEvidence evidence);

    /** Tạo hoặc cập nhật tại chỗ, không đổi id của kết quả đã có. */
    void saveCompetency(String profileId, String courseId, CompetencyResult result, Instant at);

    Optional<CourseCompetency> findCompetency(String courseId, String studentId);

    List<CourseCompetency> findCompetencies(String courseId);
}
