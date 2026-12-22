package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository.CourseStaff;

/** Kiểm tra quyền theo học phần và khóa đợt, dùng chung cho các dịch vụ UC02. */
@Component
public class FormationAccess {

    private final ITeamRepository teams;

    public FormationAccess(ITeamRepository teams) {
        this.teams = teams;
    }

    void requireManager(String userId, String courseId) {
        if (!staff(courseId).managerId().equals(userId)) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không quản lý học phần này");
        }
    }

    void requireCourseMember(String userId, String courseId) {
        CourseStaff staff = staff(courseId);
        boolean member = userId.equals(staff.managerId()) || userId.equals(staff.instructorId())
                || teams.findStudentId(userId).filter(id -> teams.isEnrolled(courseId, id)).isPresent();
        if (!member) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không thuộc học phần này");
        }
    }

    String requireStudent(String userId, String courseId) {
        return teams.findStudentId(userId)
                .filter(studentId -> teams.isEnrolled(courseId, studentId))
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Bạn không phải sinh viên của học phần"));
    }

    TeamFormationRound findRound(String roundId) {
        return teams.findRound(roundId).orElseThrow(FormationAccess::roundNotFound);
    }

    /** Khóa đợt và bảo đảm danh sách nhóm chưa chốt. */
    TeamFormationRound lockUnfinalized(String roundId) {
        TeamFormationRound round = teams.lockRound(roundId).orElseThrow(FormationAccess::roundNotFound);
        if (teams.isFinalized(roundId)) {
            throw new ResponseStatusException(CONFLICT, "Danh sách nhóm đã chốt");
        }
        return round;
    }

    private CourseStaff staff(String courseId) {
        return teams.findCourseStaff(courseId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Không tìm thấy học phần"));
    }

    private static ResponseStatusException roundNotFound() {
        return new ResponseStatusException(NOT_FOUND, "Không tìm thấy đợt phân nhóm");
    }
}
