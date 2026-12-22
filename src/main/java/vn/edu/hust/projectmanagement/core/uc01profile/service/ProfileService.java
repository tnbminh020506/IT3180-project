package vn.edu.hust.projectmanagement.core.uc01profile.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.repository.IProfileRepository;

@Service
public class ProfileService {

    private static final int MAX_SKILLS = 30;
    private static final int MAX_SKILL_LENGTH = 100;
    private static final int MAX_EXPERIENCE_LENGTH = 5000;

    private final IProfileRepository profiles;
    private final IGradeSource gradeSource;
    private final CompetencyRefresher competencies;
    private final TransactionOperations transaction;
    private final Clock clock = Clock.systemUTC();

    public ProfileService(
            IProfileRepository profiles,
            IGradeSource gradeSource,
            CompetencyRefresher competencies,
            TransactionOperations transaction) {
        this.profiles = profiles;
        this.gradeSource = gradeSource;
        this.competencies = competencies;
        this.transaction = transaction;
    }

    public record EnsureResult(int totalStudents, int createdProfiles) {
    }

    /** Chỉ đọc. Sinh viên chưa có hồ sơ nhận hồ sơ rỗng. */
    public StudentProfile viewProfile(String userId) {
        return profiles.findByStudentId(requireStudent(userId)).orElse(StudentProfile.EMPTY);
    }

    public StudentProfile updateProfile(String userId, List<String> skills, String experience) {
        String studentId = requireStudent(userId);
        List<String> cleanSkills = cleanSkills(skills);
        if (experience != null && experience.length() > MAX_EXPERIENCE_LENGTH) {
            throw new ResponseStatusException(BAD_REQUEST, "Kinh nghiệm quá dài");
        }
        return transaction.execute(status -> {
            Instant at = clock.instant();
            String profileId = getOrCreate(studentId, at).profileId();
            profiles.saveContent(profileId, cleanSkills, experience, at);
            competencies.refreshAll(studentId, profileId, at);
            return profiles.findByStudentId(studentId).orElseThrow();
        });
    }

    public void syncGrades(String userId) {
        syncStudent(requireStudent(userId));
    }

    /** Tạo hồ sơ còn thiếu và đồng bộ điểm cho cả học phần. Mỗi sinh viên là một giao dịch. */
    public EnsureResult ensureProfiles(String userId, String courseId) {
        String manager = profiles.findCourseManager(courseId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy học phần"));
        if (!manager.equals(userId)) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không quản lý học phần này");
        }
        List<String> students = profiles.findEnrolledStudents(courseId);
        int created = 0;
        for (String studentId : students) {
            if (syncStudent(studentId)) {
                created++;
            }
        }
        return new EnsureResult(students.size(), created);
    }

    public Optional<CourseCompetency> viewCompetency(String userId, String courseId) {
        String studentId = requireStudent(userId);
        if (profiles.findEnrolledCourses(studentId).stream()
                .noneMatch(course -> course.courseId().equals(courseId))) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không thuộc học phần này");
        }
        return profiles.findCompetency(courseId, studentId);
    }

    private boolean syncStudent(String studentId) {
        return Boolean.TRUE.equals(transaction.execute(status -> {
            Instant at = clock.instant();
            LockedProfile profile = getOrCreate(studentId, at);
            if (!profile.created()) {
                saveGrades(studentId, profile.profileId());
            }
            competencies.refreshAll(studentId, profile.profileId(), at);
            return profile.created();
        }));
    }

    record LockedProfile(String profileId, boolean created) {
    }

    /** Hồ sơ mới được lấy điểm ngay. Khóa giữ đến hết giao dịch để các lần tính năng lực không chồng nhau. */
    LockedProfile getOrCreate(String studentId, Instant at) {
        boolean created = profiles.insertIfAbsent(studentId, at);
        String profileId = profiles.lockProfile(studentId);
        if (created) {
            saveGrades(studentId, profileId);
        }
        return new LockedProfile(profileId, created);
    }

    private void saveGrades(String studentId, String profileId) {
        profiles.saveGrades(profileId, gradeSource.fetchGrades(studentId), gradeSource.name());
    }

    String requireStudent(String userId) {
        return profiles.findStudentId(userId)
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Chỉ sinh viên có hồ sơ năng lực"));
    }

    private static List<String> cleanSkills(List<String> skills) {
        if (skills == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Cần danh sách kỹ năng");
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String skill : skills) {
            String name = skill == null ? "" : skill.strip();
            if (name.length() > MAX_SKILL_LENGTH) {
                throw new ResponseStatusException(BAD_REQUEST, "Tên kỹ năng quá dài");
            }
            if (!name.isEmpty()) {
                unique.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
            }
        }
        if (unique.size() > MAX_SKILLS) {
            throw new ResponseStatusException(BAD_REQUEST, "Tối đa " + MAX_SKILLS + " kỹ năng");
        }
        return List.copyOf(unique.values());
    }
}
