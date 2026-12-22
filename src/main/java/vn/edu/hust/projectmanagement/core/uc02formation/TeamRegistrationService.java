package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Enrollment;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc01profile.ICompetencyReader;
import vn.edu.hust.projectmanagement.core.uc03topic.ITopicRegistration;
import vn.edu.hust.projectmanagement.core.uc03topic.Topic;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistration;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRequest;

@Profile("!demo")
@Service
@Transactional
public class TeamRegistrationService {
  private final Db db;
  private final Identity actor;
  private final IRegistrationRepository repo;
  private final ICompetencyReader competencies;
  private final ITopicRegistration topics;

  public TeamRegistrationService(
      Db db,
      Identity actor,
      IRegistrationRepository repo,
      ICompetencyReader competencies,
      ITopicRegistration topics) {
    this.db = db;
    this.actor = actor;
    this.repo = repo;
    this.competencies = competencies;
    this.topics = topics;
  }

  public record Entry(String role, String preference, String topicId) {}

  private TeamFormationRound writable(String id) {
    var r = db.lock(TeamFormationRound.class, id);
    check(
        r.isOpen() && db.one(TeamPlan.class, "roundId=?1 and status='FINAL'", id) == null,
        "Đợt đã khóa");
    return r;
  }

  private void validateTopic(String round, String topic) {
    if (topic != null) {
      var t = db.get(Topic.class, topic);
      check(
          "OPEN".equals(t.status)
              && db.get(TopicRegistrationRound.class, t.roundId).formationRoundId.equals(round),
          "Sai đề tài");
    }
  }

  private ParticipationRegistration add(TeamFormationRound r, String student, Entry e) {
    check(repo.findByStudent(r.id, student) == null, "Đã đăng ký");
    check(competencies.isProfileComplete(student), "Chưa hoàn thiện hồ sơ");
    allow(db.one(Enrollment.class, "courseId=?1 and studentId=?2", r.courseId, student) != null);
    validateTopic(r.id, e.topicId());
    var row = new ParticipationRegistration();
    row.roundId = r.id;
    row.recordEntry(student, e.role());
    row.changePreference(e.preference(), e.topicId());
    row.competencyId = competencies.get(student, r.courseId).id;
    repo.save(row);
    return row;
  }

  public ParticipationRegistration register(String round, Entry entry) {
    return add(writable(round), actor.student(), entry);
  }

  public ParticipationRegistration change(String round, Entry entry) {
    writable(round);
    var row = found(repo.findByStudent(round, actor.student()));
    check(row.applicationId == null, "Đã thuộc đơn nhóm");
    validateTopic(round, entry.topicId());
    row.changePreference(entry.preference(), entry.topicId());
    row.preferredRole = need(entry.role());
    return row;
  }

  public Object createApplication(String round, Map<String, String> roles, TopicRequest choice) {
    var r = writable(round);
    allow(need(roles).containsKey(actor.student()));
    check(roles.size() <= r.size(), "Quá số lượng");
    var a = repo.saveApplication(TeamApplication.fromMatches(round));
    roles.forEach(
        (student, role) -> a.addMember(add(r, student, new Entry(role, null, choice.topicId()))));
    db.flush();
    return Map.of("application", a, "choice", topics.registerTopic(a.id, choice));
  }

  public void represent(String id) {
    var app = db.lock(TeamApplication.class, id);
    var student = actor.student();
    allow(
        db.one(ParticipationRegistration.class, "applicationId=?1 and studentId=?2", id, student)
            != null);
    var choice = found(db.one(TopicRegistration.class, "applicationId=?1", id));
    check(app.senderId == null && !"FINAL".equals(choice.status), "Đã có đại diện hoặc đã chốt");
    choice.representativeId = student;
    app.changeTopic(choice);
    var team = db.one(ProjectTeam.class, "applicationId=?1", id);
    if (team != null) team.status = "CONFIRMED";
  }

  public void changeGroup(String round, String target) {
    var r = writable(round);
    var reg = found(repo.findByStudent(round, actor.student()));
    var next = db.lock(TeamApplication.class, target);
    check(
        next.roundId.equals(round)
            && db.list(ParticipationRegistration.class, "applicationId=?1", target).size()
                < r.size(),
        "Không thể chuyển");
    if (reg.applicationId != null) {
      var old = db.lock(TeamApplication.class, reg.applicationId);
      check(!old.id.equals(target), "Đã ở trong nhóm");
      if (reg.studentId.equals(old.senderId)) {
        var choice = found(db.one(TopicRegistration.class, "applicationId=?1", old.id));
        check(!"FINAL".equals(choice.status), "Đề tài đã chốt");
        check(
            db.list(ParticipationRegistration.class, "applicationId=?1", old.id).size() > 1,
            "Không thể để trống đơn nhóm");
        old.senderId = null;
        choice.representativeId = null;
      }
      old.removeMember(reg);
    }
    next.addMember(reg);
  }
}
