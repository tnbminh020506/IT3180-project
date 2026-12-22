package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamApplication;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;
import vn.edu.hust.projectmanagement.core.uc02formation.service.ICompetencyReader.Competency;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TopicChoiceGateway.TopicChoice;

@Service
@Transactional
public class TeamRegistrationService {

    private static final int MAX_ROLE_LENGTH = 100;
    private static final int MAX_PREFERENCE_LENGTH = 1000;

    private final ITeamRepository teams;
    private final FormationAccess access;
    private final ICompetencyReader competencyReader;
    private final ObjectProvider<TopicChoiceGateway> topicChoices;
    private final Clock clock = Clock.systemUTC();

    public TeamRegistrationService(
            ITeamRepository teams,
            FormationAccess access,
            ICompetencyReader competencyReader,
            ObjectProvider<TopicChoiceGateway> topicChoices) {
        this.teams = teams;
        this.access = access;
        this.competencyReader = competencyReader;
        this.topicChoices = topicChoices;
    }

    public record Preference(String role, String preference, String topicId) {
    }

    /** choice là phản hồi của UC03, null khi không gửi lựa chọn hoặc UC03 chưa được tích hợp. */
    public record ApplicationResult(TeamApplication application, Object choice) {
    }

    public ParticipationRegistration register(String userId, String roundId, Preference preference) {
        TeamFormationRound round = lockOpen(roundId);
        String studentId = access.requireStudent(userId, round.courseId());
        if (find(roundId, studentId).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Bạn đã đăng ký trong đợt này");
        }
        ParticipationRegistration registration = newRegistration(round, studentId, preference);
        teams.addRegistration(registration);
        return registration;
    }

    public ParticipationRegistration change(String userId, String roundId, Preference preference) {
        TeamFormationRound round = lockOpen(roundId);
        String studentId = access.requireStudent(userId, round.courseId());
        ParticipationRegistration current = requireRegistration(roundId, studentId);
        checkPreference(roundId, preference);
        ParticipationRegistration changed = current.withPreference(
                preference.role().strip(), preference.preference(), blankToNull(preference.topicId()),
                requireEligible(studentId, round.courseId()).id());
        teams.saveRegistration(changed);
        return changed;
    }

    /** Lập đơn cho người gọi và các bạn cùng nhóm. Ai chưa đăng ký thì được tạo đăng ký với vai trò đã khai. */
    public ApplicationResult createApplication(
            String userId, String roundId, Map<String, String> roles, String criteria, TopicChoice choice) {
        TeamFormationRound round = lockOpen(roundId);
        String senderId = access.requireStudent(userId, round.courseId());
        if (roles == null || !roles.containsKey(senderId)) {
            throw new ResponseStatusException(BAD_REQUEST, "Đơn nhóm phải có người gửi");
        }
        if (roles.size() > round.criteria().size()) {
            throw new ResponseStatusException(BAD_REQUEST, "Đơn vượt quá quy mô nhóm");
        }
        checkChoice(choice);

        TeamApplication application = new TeamApplication(newId(), roundId, senderId, blankToNull(criteria));
        teams.addApplication(application);
        roles.forEach((studentId, role) -> addToApplication(round, application.id(), studentId, role));

        TopicChoiceGateway gateway = topicChoices.getIfAvailable();
        Object result = choice == null || gateway == null
                ? null : gateway.submit(application.id(), senderId, choice);
        return new ApplicationResult(application, result);
    }

    private void addToApplication(TeamFormationRound round, String applicationId, String studentId, String role) {
        if (!teams.isEnrolled(round.courseId(), studentId)) {
            throw new ResponseStatusException(BAD_REQUEST, "Có thành viên không thuộc học phần");
        }
        Optional<ParticipationRegistration> current = find(round.id(), studentId);
        if (current.isEmpty()) {
            teams.addRegistration(newRegistration(round, studentId, new Preference(role, null, null))
                    .withApplication(applicationId));
            return;
        }
        if (current.get().applicationId() != null) {
            throw new ResponseStatusException(CONFLICT, "Có thành viên đã thuộc đơn khác");
        }
        checkPreference(round.id(), new Preference(role, null, null));
        teams.saveRegistration(current.get()
                .withPreference(role.strip(), current.get().preference(), current.get().preferredTopicId(),
                        requireEligible(studentId, round.courseId()).id())
                .withApplication(applicationId));
    }

    /** Tham gia hoặc chuyển sang đơn khác. Đại diện rời đi thì đơn cũ chờ thành viên khác nhận thay. */
    public void joinApplication(String userId, String roundId, String applicationId) {
        TeamFormationRound round = lockOpen(roundId);
        String studentId = access.requireStudent(userId, round.courseId());
        ParticipationRegistration registration = requireRegistration(roundId, studentId);
        requireApplication(applicationId, roundId);
        String oldApplicationId = registration.applicationId();
        if (applicationId.equals(oldApplicationId)) {
            throw new ResponseStatusException(CONFLICT, "Bạn đã ở trong đơn này");
        }
        long members = membersOf(roundId, applicationId).size();
        if (members == 0) {
            throw new ResponseStatusException(CONFLICT, "Đơn này không còn thành viên");
        }
        if (members >= round.criteria().size()) {
            throw new ResponseStatusException(CONFLICT, "Nhóm đã đủ người");
        }
        if (oldApplicationId != null) {
            if (teams.hasFinalTopic(oldApplicationId)) {
                throw new ResponseStatusException(CONFLICT, "Đề tài đã chốt, không thể chuyển nhóm");
            }
            if (studentId.equals(requireApplication(oldApplicationId, roundId).senderId())) {
                teams.saveSender(oldApplicationId, null);
            }
        }
        teams.saveRegistration(registration.withApplication(applicationId));
    }

    public void becomeRepresentative(String userId, String applicationId) {
        TeamApplication found = teams.findApplication(applicationId).orElseThrow(this::applicationNotFound);
        TeamFormationRound round = teams.lockRound(found.roundId()).orElseThrow();
        String studentId = access.requireStudent(userId, round.courseId());
        if (membersOf(round.id(), applicationId).stream().noneMatch(r -> r.studentId().equals(studentId))) {
            throw new ResponseStatusException(FORBIDDEN, "Bạn không thuộc đơn này");
        }
        if (requireApplication(applicationId, round.id()).senderId() != null) {
            throw new ResponseStatusException(CONFLICT, "Đơn đã có đại diện");
        }
        teams.saveSender(applicationId, studentId);
    }

    private TeamFormationRound lockOpen(String roundId) {
        TeamFormationRound round = access.lockUnfinalized(roundId);
        if (!round.isOpen(clock.instant())) {
            throw new ResponseStatusException(CONFLICT, "Đợt đăng ký không mở");
        }
        return round;
    }

    private ParticipationRegistration newRegistration(
            TeamFormationRound round, String studentId, Preference preference) {
        checkPreference(round.id(), preference);
        return new ParticipationRegistration(newId(), round.id(), studentId, null,
                blankToNull(preference.topicId()), requireEligible(studentId, round.courseId()).id(),
                preference.role().strip(), preference.preference());
    }

    private Competency requireEligible(String studentId, String courseId) {
        return competencyReader.get(studentId, courseId)
                .filter(Competency::profileComplete)
                .orElseThrow(() -> new ResponseStatusException(
                        CONFLICT, "Cần bổ sung hồ sơ năng lực trước khi đăng ký"));
    }

    private void checkPreference(String roundId, Preference preference) {
        String role = preference.role();
        if (role == null || role.isBlank() || role.length() > MAX_ROLE_LENGTH) {
            throw new ResponseStatusException(BAD_REQUEST, "Vai trò không hợp lệ");
        }
        if (preference.preference() != null && preference.preference().length() > MAX_PREFERENCE_LENGTH) {
            throw new ResponseStatusException(BAD_REQUEST, "Nguyện vọng quá dài");
        }
        String topicId = blankToNull(preference.topicId());
        if (topicId != null && !teams.topicBelongsToRound(topicId, roundId)) {
            throw new ResponseStatusException(BAD_REQUEST, "Đề tài không thuộc đợt này");
        }
    }

    private static void checkChoice(TopicChoice choice) {
        if (choice != null
                && (blankToNull(choice.topicId()) == null) == (blankToNull(choice.proposal()) == null)) {
            throw new ResponseStatusException(BAD_REQUEST, "Chọn đúng một đề tài hoặc một đề xuất");
        }
    }

    private Optional<ParticipationRegistration> find(String roundId, String studentId) {
        return teams.findRegistrations(roundId).stream()
                .filter(r -> r.studentId().equals(studentId)).findFirst();
    }

    private ParticipationRegistration requireRegistration(String roundId, String studentId) {
        return find(roundId, studentId).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Bạn chưa đăng ký trong đợt này"));
    }

    private List<ParticipationRegistration> membersOf(String roundId, String applicationId) {
        return teams.findRegistrations(roundId).stream()
                .filter(r -> applicationId.equals(r.applicationId())).toList();
    }

    private TeamApplication requireApplication(String applicationId, String roundId) {
        return teams.findApplication(applicationId)
                .filter(application -> application.roundId().equals(roundId))
                .orElseThrow(this::applicationNotFound);
    }

    private ResponseStatusException applicationNotFound() {
        return new ResponseStatusException(NOT_FOUND, "Không tìm thấy đơn nhóm");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
