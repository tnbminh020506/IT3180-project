package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTeamPlan")
@Table(name = "tm_team_plan")
public class TeamPlan {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Version
  @Column(name = "version")
  public int version;

  @Column(name = "status")
  public String status;

  @Column(name = "finalized_at")
  public Instant finalizedAt;

  public static TeamPlan draft(String round) {
    var plan = new TeamPlan();
    plan.roundId = round;
    plan.status = "DRAFT";
    return plan;
  }

  public void addAllocations(List<TeamAllocation> rows) {
    check(
        rows.stream().map(a -> a.registrationId).distinct().count() == rows.size(),
        "Phân bổ trùng");
    rows.forEach(a -> a.planId = id);
  }

  public void adjust(TeamAllocation a, String name) {
    check("DRAFT".equals(status) && id.equals(a.planId), "Đã chốt");
    a.proposedTeam = name;
  }

  public void validate(int expected, int actual, int version) {
    check(
        "DRAFT".equals(status) && this.version == version && expected == actual,
        "Bản cũ hoặc thiếu đăng ký");
  }

  public void finalizeTeams() {
    status = "FINAL";
    finalizedAt = now();
  }
}
