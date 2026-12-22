package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc02formation.ITeamMemberReader;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamApplication;

@Profile("!demo")
@Service
@Transactional
public class CatalogRegistrationService {
  private final Db db;
  private final ITopicRepository repo;
  private final Identity actor;
  private final ITeamMemberReader members;

  public CatalogRegistrationService(
      Db db, ITopicRepository repo, Identity actor, ITeamMemberReader members) {
    this.db = db;
    this.repo = repo;
    this.actor = actor;
    this.members = members;
  }

  public TopicRegistration candidate(String app) {
    var a = db.lock(TeamApplication.class, app);
    var round = found(db.one(TopicRegistrationRound.class, "formationRoundId=?1", a.roundId));
    round = db.lock(TopicRegistrationRound.class, round.id);
    var student = actor.student();
    allow(members.isApplicationMember(app, student));
    check(round.acceptsRegistrations(now()), "Đã hết hạn chọn đề tài");
    var old = repo.findRegistration(app);
    if (old != null) {
      check(old.canModify(student) && "REJECTED".equals(old.status), "Đã có đại diện hoặc đã chốt");
      return old;
    }
    var e = new TopicRegistration();
    e.applicationId = app;
    e.roundId = round.id;
    e.representativeId = student;
    return e;
  }

  public Object recordEntry(String app, String topic) {
    var e = candidate(app);
    var t = db.get(Topic.class, topic);
    check(t.roundId.equals(e.roundId) && "OPEN".equals(t.status), "Sai đợt");
    if (!t.checkCapacity(db.list(TopicRegistration.class, "topicId=?1", topic).size()))
      return Map.of("applicationId", app, "status", "FULL");
    e.changeTopic(topic);
    e.status = "SELECTED";
    repo.saveRegistration(e);
    return e;
  }
}
