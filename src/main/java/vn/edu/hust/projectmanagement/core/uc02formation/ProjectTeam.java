package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowProjectTeam")
@Table(name = "tm_project_team")
public class ProjectTeam {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "plan_id")
  public String planId;

  @Column(name = "application_id")
  public String applicationId;

  @Column(name = "name")
  public String name;

  @Column(name = "status")
  public String status;

  public void assignLeader(TeamMember member) {
    check(hasMember(member), "Sai nhóm");
    member.changeRole("LEADER");
  }

  public boolean hasMember(TeamMember m) {
    return m.teamId.equals(id);
  }

  public boolean hasLeader(TeamMember m) {
    return hasMember(m) && "LEADER".equals(m.teamRole);
  }
}
