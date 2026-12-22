package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamMember;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistrationRound;

@Profile("!demo")
@Component
public class ProjectAccessQuery implements IProjectAccessReader {
  final Db db;
  final ICourseAccessReader courses;

  public ProjectAccessQuery(Db db, ICourseAccessReader courses) {
    this.db = db;
    this.courses = courses;
  }

  public boolean isInstructor(String p, String u) {
    return courses.isInstructor(
        db.get(TopicRegistrationRound.class, db.get(Project.class, p).roundId).courseId, u);
  }

  public TeamMember find(String p, String u) {
    return db.one(
        TeamMember.class,
        "teamId=?1 and studentId in(select s.id from RowStudent s where s.userId=?2)",
        db.get(Project.class, p).teamId,
        u);
  }

  public boolean isMember(String p, String u) {
    return find(p, u) != null;
  }

  public boolean isTeamLeader(String p, String u) {
    var m = find(p, u);
    return m != null && m.teamRole.equals("LEADER");
  }

  public TeamMember member(String p, String u) {
    var m = find(p, u);
    allow(m != null);
    return m;
  }
}
