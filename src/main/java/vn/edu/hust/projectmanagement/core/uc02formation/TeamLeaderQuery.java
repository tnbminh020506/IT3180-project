package vn.edu.hust.projectmanagement.core.uc02formation;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Component
public class TeamLeaderQuery implements ITeamLeaderReader {
  final Db db;

  public TeamLeaderQuery(Db db) {
    this.db = db;
  }

  public boolean isLeader(String team, String member) {
    return db.one(TeamMember.class, "teamId=?1 and id=?2 and teamRole='LEADER'", team, member)
        != null;
  }
}
