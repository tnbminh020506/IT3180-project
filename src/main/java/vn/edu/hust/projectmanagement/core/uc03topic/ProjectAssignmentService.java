package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamApplication;

@Profile("!demo")
@Service
@Transactional
public class ProjectAssignmentService implements IProjectAssignment {
  private final Db db;
  private final ITopicRepository repo;
  private final ICourseAccessReader access;
  private final Identity actor;
  private final TopicAllocationService allocation;
  private final CatalogSource catalog;
  private final ApprovedProposalSource approved;

  public ProjectAssignmentService(
      Db db,
      ITopicRepository repo,
      ICourseAccessReader access,
      Identity actor,
      TopicAllocationService allocation,
      CatalogSource catalog,
      ApprovedProposalSource approved) {
    this.db = db;
    this.repo = repo;
    this.access = access;
    this.actor = actor;
    this.allocation = allocation;
    this.catalog = catalog;
    this.approved = approved;
  }

  public Project tryCreateProject(String app) {
    db.flush();
    db.lock(TeamApplication.class, app);
    var team = repo.findTeam(app);
    var reg = repo.findRegistration(app);
    if (team == null || reg == null || !"FINAL".equals(reg.status)) return null;
    return repo.insertProjectIfAbsent(allocation.assign(team, reg));
  }

  public Project finalizeTopic(String app) {
    db.lock(TeamApplication.class, app);
    var e = found(repo.findRegistration(app));
    var round = repo.findRound(e.roundId);
    allow(access.isInstructor(round.courseId, actor.user()));
    check(e.representativeId != null, "Cần xác nhận đại diện mới");
    check(Set.of("SELECTED", "APPROVED", "FINAL").contains(e.status), "Đề tài chưa hợp lệ");
    ITopicSource source = "APPROVED".equals(e.status) ? approved : catalog;
    e.recordFinalization(source.getTopic(e));
    repo.saveRegistration(e);
    return tryCreateProject(app);
  }

  public Project reassignTopic(String id, String topic) {
    var p = db.lock(Project.class, id);
    p.active();
    var r = db.lock(TopicRegistrationRound.class, p.roundId);
    allow(access.isInstructor(r.courseId, actor.user()));
    if (p.topicId.equals(topic)) return p;
    var reg = found(repo.findRegistration(repo.findTeamById(p.teamId).applicationId));
    var t = db.get(Topic.class, topic);
    check(
        t.roundId.equals(p.roundId)
            && t.status.equals("OPEN")
            && t.checkCapacity(db.list(TopicRegistration.class, "topicId=?1", topic).size()),
        "Đề tài sai đợt hoặc đầy");
    reg.changeTopic(topic);
    p.reassignTopic(topic);
    repo.saveWithProject(reg, p);
    return p;
  }
}
