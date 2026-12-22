package vn.edu.hust.projectmanagement.core.uc02formation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTeamAllocation")
@Table(name = "tm_team_allocation")
public class TeamAllocation {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "plan_id")
  public String planId;

  @Column(name = "registration_id")
  public String registrationId;

  @Column(name = "proposed_team")
  public String proposedTeam;

  @Column(name = "proposed_role")
  public String proposedRole;

  public boolean awaitingMatching() {
    return proposedTeam == null;
  }
}
