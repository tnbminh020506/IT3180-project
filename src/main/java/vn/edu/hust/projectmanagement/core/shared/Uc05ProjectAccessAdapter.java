package vn.edu.hust.projectmanagement.core.shared;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;

@Profile("!demo")
@Component
public class Uc05ProjectAccessAdapter
    implements vn.edu.hust.projectmanagement.core.uc05progress.IProjectAccessReader {
  private final Identity actor;
  private final ProjectAccessQuery access;
  private final ICourseAccessReader courses;
  private final Db db;

  public Uc05ProjectAccessAdapter(
      Identity actor, ProjectAccessQuery access, ICourseAccessReader courses, Db db) {
    this.actor = actor;
    this.access = access;
    this.courses = courses;
    this.db = db;
  }

  @Override
  public String user() {
    return actor.user();
  }

  @Override
  public String member(String project) {
    var m = access.find(project, actor.user());
    return m == null ? null : m.id;
  }

  @Override
  public boolean isTeamLeader(String project, String member) {
    var m = access.find(project, actor.user());
    return m != null && m.id.equals(member) && "LEADER".equals(m.teamRole);
  }

  @Override
  public boolean isInstructor(String project) {
    return access.isInstructor(project, actor.user());
  }

  @Override
  public boolean isManager(String project) {
    var courseId = db.get(TopicRegistrationRound.class, db.get(Project.class, project).roundId).courseId;
    return courses.isCourseManager(courseId, actor.user());
  }

  @Override
  public boolean isActive(String project) {
    return "ACTIVE".equals(db.get(Project.class, project).status);
  }
}
