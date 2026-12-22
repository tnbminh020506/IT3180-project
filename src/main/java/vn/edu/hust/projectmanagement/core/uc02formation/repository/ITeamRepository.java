package vn.edu.hust.projectmanagement.core.uc02formation.repository;

import java.util.List;
import java.util.Optional;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamPlan;

public interface ITeamRepository {

    record CourseStaff(String managerId, String instructorId) {
    }

    Optional<String> findStudentId(String userId);

    Optional<CourseStaff> findCourseStaff(String courseId);

    boolean isEnrolled(String courseId, String studentId);

    void addRound(TeamFormationRound round);

    List<TeamFormationRound> findRounds(String courseId);

    Optional<TeamFormationRound> findRound(String roundId);

    /** Khóa đợt đến hết giao dịch. Mọi thao tác ghi của một đợt đi qua khóa này. */
    Optional<TeamFormationRound> lockRound(String roundId);

    void saveCriteria(String roundId, MatchingCriteria criteria);

    boolean isFinalized(String roundId);

    boolean topicBelongsToRound(String topicId, String roundId);

    List<ParticipationRegistration> findRegistrations(String roundId);

    void addRegistration(ParticipationRegistration registration);

    void saveRegistration(ParticipationRegistration registration);

    Optional<TeamApplication> findApplication(String applicationId);

    void addApplication(TeamApplication application);

    /** senderId là null khi đơn không còn đại diện. */
    void saveSender(String applicationId, String senderId);

    boolean hasFinalTopic(String applicationId);

    List<TeamPlan> findPlans(String roundId);

    Optional<TeamPlan> findPlan(String planId);

    /** Đổi bản nháp đang có thành REPLACED rồi thêm bản mới. */
    void replaceDraft(TeamPlan plan);

    /** Lưu phiên bản, trạng thái và phân bổ của phương án đã có. */
    void savePlan(TeamPlan plan);

    /** Lưu phương án đã chốt cùng các nhóm chính thức. */
    void saveFinal(TeamPlan plan, List<ProjectTeam> teams);

    Optional<ProjectTeam> findTeam(String teamId);

    void saveLeader(String teamId, String studentId);
}
