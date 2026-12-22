package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.uc02formation.ProjectTeam;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamApplication;

@Profile("!demo")
@Repository
public class SqlTopicRepository implements ITopicRepository {
  private final Db db;

  public SqlTopicRepository(Db db) {
    this.db = db;
  }

  public TopicRegistrationRound findRound(String id) {
    return db.get(TopicRegistrationRound.class, id);
  }

  public TopicRegistration findRegistration(String app) {
    return db.one(TopicRegistration.class, "applicationId=?1", app);
  }

  public TopicProposal findProposal(String id) {
    return db.get(TopicProposal.class, id);
  }

  public List<TopicProposal> findProposals(String r) {
    return db.list(
        TopicProposal.class,
        "registrationId in(select a.id from RowTopicRegistration a where a.roundId=?1)",
        r);
  }

  public List<Topic> findTopics(String r) {
    return db.list(Topic.class, "roundId=?1 and status='OPEN'", r);
  }

  public ProjectTeam findTeam(String a) {
    return db.one(ProjectTeam.class, "applicationId=?1", a);
  }

  public ProjectTeam findTeamById(String id) {
    return db.get(ProjectTeam.class, id);
  }

  public Project findProject(String id) {
    return db.get(Project.class, id);
  }

  public void saveTopic(Topic t) {
    db.add(t);
  }

  public void saveRound(TopicRegistrationRound r) {
    db.add(r);
  }

  public void saveProposal(TopicProposal p) {
    db.add(p);
  }

  public void saveRegistration(TopicRegistration r) {
    db.get(TeamApplication.class, r.applicationId).changeTopic(r);
    var t = findTeam(r.applicationId);
    if (t != null) t.status = "CONFIRMED";
    db.add(r);
  }

  public void saveWithProject(TopicRegistration e, Project p) {
    check(e.topicId.equals(p.topicId), "Đề tài không khớp");
    db.flush();
  }

  public Project insertProjectIfAbsent(Project p) {
    var old = db.one(Project.class, "teamId=?1", p.teamId);
    return old == null ? db.add(p) : old;
  }
}
