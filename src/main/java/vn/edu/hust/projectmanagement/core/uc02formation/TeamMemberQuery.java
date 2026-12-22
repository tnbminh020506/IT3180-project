package vn.edu.hust.projectmanagement.core.uc02formation;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Component
public class TeamMemberQuery implements ITeamMemberReader {
  final Db db;

  public TeamMemberQuery(Db db) {
    this.db = db;
  }

  public boolean isApplicationMember(String a, String s) {
    return db.one(ParticipationRegistration.class, "applicationId=?1 and studentId=?2", a, s)
        != null;
  }

  public boolean isMember(String t, String m) {
    return db.one(TeamMember.class, "teamId=?1 and id=?2", t, m) != null;
  }
}
