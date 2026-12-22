package vn.edu.hust.projectmanagement.core.shared;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.TeamMember;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

@Profile("!demo")
@Component
public class ProjectMemberQuery implements IProjectMemberReader {
  final Db db;

  public ProjectMemberQuery(Db db) {
    this.db = db;
  }

  public List<TeamMember> get(String p) {
    return db.list(TeamMember.class, "teamId=?1 order by id", db.get(Project.class, p).teamId);
  }
}
