package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Enrollment;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamFormationRound;

@Profile("!demo")
@Service
@Transactional
public class TopicCatalogService {
  private final Db db;
  private final ITopicRepository repo;
  private final Identity actor;
  private final ICourseAccessReader access;

  public TopicCatalogService(
      Db db, ITopicRepository repo, Identity actor, ICourseAccessReader access) {
    this.db = db;
    this.repo = repo;
    this.actor = actor;
    this.access = access;
  }

  public TopicRegistrationRound openRound(
      String formation, Instant start, Instant end, boolean proposals) {
    var r = new TopicRegistrationRound();
    r.formationRoundId = formation;
    r.courseId = db.get(TeamFormationRound.class, formation).courseId;
    allow(access.isInstructor(r.courseId, actor.user()));
    r.open(start, end);
    r.allowProposals = proposals;
    repo.saveRound(r);
    return r;
  }

  public void closeRound(String id) {
    var r = db.lock(TopicRegistrationRound.class, id);
    allow(access.isInstructor(r.courseId, actor.user()));
    r.close();
  }

  public Topic createTopic(String round, String name, String requirements, int limit) {
    allow(access.isInstructor(repo.findRound(round).courseId, actor.user()));
    var t = new Topic();
    t.roundId = round;
    t.name = need(name);
    t.updateRequirements(requirements);
    check(limit > 0, "Giới hạn phải dương");
    t.teamLimit = limit;
    t.status = "OPEN";
    repo.saveTopic(t);
    return t;
  }

  public Topic updateTopic(String id, String requirements) {
    var t = db.lock(Topic.class, id);
    allow(access.isInstructor(repo.findRound(t.roundId).courseId, actor.user()));
    t.updateRequirements(requirements);
    return t;
  }

  public List<Topic> listTopics(String round) {
    var r = repo.findRound(round);
    var u = actor.user();
    allow(
        access.isInstructor(r.courseId, u)
            || access.isCourseManager(r.courseId, u)
            || db.one(Enrollment.class, "courseId=?1 and studentId=?2", r.courseId, actor.student())
                != null);
    return repo.findTopics(round);
  }
}
