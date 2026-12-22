package vn.edu.hust.projectmanagement.core.shared;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

@Profile("!demo")
@Component
public class Uc06ProjectAccessAdapter
    implements vn.edu.hust.projectmanagement.core.uc06review.IProjectAccessReader {
  private final Identity actor;
  private final ProjectAccessQuery access;
  private final Db db;

  public Uc06ProjectAccessAdapter(Identity actor, ProjectAccessQuery access, Db db) {
    this.actor = actor;
    this.access = access;
    this.db = db;
  }

  @Override
  public String member(String project) {
    var m = access.find(project, actor.user());
    return m == null ? null : m.id;
  }

  @Override
  public boolean isInstructor(String project) {
    return access.isInstructor(project, actor.user());
  }

  @Override
  public boolean isActive(String project) {
    return "ACTIVE".equals(db.get(Project.class, project).status);
  }

  @Override
  public List<Member> members(String project) {
    String teamId = db.get(Project.class, project).teamId;
    return db.sql.query(
        """
        select m.id, m.student_id, u.full_name
        from tm_team_member m
        join tm_student s on s.id = m.student_id
        join tm_user u on u.id = s.user_id
        where m.team_id = ?
        order by m.id
        """,
        (rs, rowNum) ->
            new Member(rs.getString("id"), rs.getString("student_id"), rs.getString("full_name")),
        teamId);
  }
}
