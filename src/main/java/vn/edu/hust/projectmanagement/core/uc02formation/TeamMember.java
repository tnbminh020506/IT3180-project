package vn.edu.hust.projectmanagement.core.uc02formation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTeamMember")
@Table(name = "tm_team_member")
public class TeamMember {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "team_id")
  public String teamId;

  @Column(name = "student_id")
  public String studentId;

  @Column(name = "team_role")
  public String teamRole;

  @Column(name = "specialty")
  public String specialty;

  public void changeRole(String role) {
    teamRole = role;
  }
}
