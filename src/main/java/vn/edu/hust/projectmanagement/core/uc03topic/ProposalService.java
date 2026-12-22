package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc02formation.ITeamMemberReader;

@Profile("!demo")
@Service
@Transactional
public class ProposalService {
  private final Db db;
  private final ITopicRepository repo;
  private final Identity actor;
  private final ICourseAccessReader access;
  private final CatalogRegistrationService catalog;
  private final ITeamMemberReader members;

  public ProposalService(
      Db db,
      ITopicRepository repo,
      Identity actor,
      ICourseAccessReader access,
      CatalogRegistrationService catalog,
      ITeamMemberReader members) {
    this.db = db;
    this.repo = repo;
    this.actor = actor;
    this.access = access;
    this.catalog = catalog;
    this.members = members;
  }

  public TopicProposal send(String app, String content) {
    var e = catalog.candidate(app);
    check(repo.findRound(e.roundId).allowProposals && e.status == null, "Không thể đề xuất");
    e.status = "SUBMITTED";
    repo.saveRegistration(e);
    var p = new TopicProposal();
    p.registrationId = e.id;
    p.send(content);
    repo.saveProposal(p);
    return p;
  }

  public TopicProposal resubmit(String id, String text) {
    var p = db.lock(TopicProposal.class, id);
    var e = catalog.candidate(db.get(TopicRegistration.class, p.registrationId).applicationId);
    p.reviseAndResubmit(text);
    e.status = p.status;
    return p;
  }

  public ProposalFeedback giveFeedback(String id, String decision, String content) {
    var p = db.lock(TopicProposal.class, id);
    var e = db.lock(TopicRegistration.class, p.registrationId);
    allow(access.isInstructor(repo.findRound(e.roundId).courseId, actor.user()));
    p.recordFeedback(decision);
    e.status = decision;
    if (p.canFinalize()) {
      var t = new Topic();
      t.roundId = e.roundId;
      t.name = p.content;
      t.requirements = p.content;
      t.teamLimit = 1;
      t.status = "PRIVATE";
      repo.saveTopic(t);
      e.topicId = t.id;
    }
    var f = new ProposalFeedback();
    f.proposalId = id;
    f.instructorId = actor.user();
    f.version = p.version;
    f.decision = decision;
    f.content = need(content);
    f.at = now();
    return db.add(f);
  }

  public TopicProposal viewProposal(String id) {
    var p = repo.findProposal(id);
    var e = db.get(TopicRegistration.class, p.registrationId);
    allow(
        access.isInstructor(repo.findRound(e.roundId).courseId, actor.user())
            || members.isApplicationMember(e.applicationId, actor.student()));
    return p;
  }

  public List<TopicProposal> listProposals(String round) {
    allow(access.isInstructor(repo.findRound(round).courseId, actor.user()));
    return repo.findProposals(round);
  }

  public List<ProposalFeedback> getFeedback(String id) {
    viewProposal(id);
    return db.list(ProposalFeedback.class, "proposalId=?1 order by version", id);
  }

  public Object switchToCatalog(String id, String topic) {
    var p = viewProposal(id);
    check(p.canResubmit(), "Chưa bị từ chối");
    return catalog.recordEntry(
        db.get(TopicRegistration.class, p.registrationId).applicationId, topic);
  }
}
