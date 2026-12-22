package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.uc02formation.ProjectTeam;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowProject")
@Table(name = "tm_project")
public class Project {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "team_id")
  public String teamId;

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "topic_id")
  public String topicId;

  @Column(name = "end_date")
  public Instant endDate;

  @Column(name = "status")
  public String status;

  public static Project createAfterFinalization(ProjectTeam team, TopicRegistration reg) {
    check(
        "FINAL".equals(reg.status)
            && "CONFIRMED".equals(team.status)
            && team.applicationId.equals(reg.applicationId),
        "Chưa chốt");
    var p = new Project();
    p.teamId = team.id;
    p.topicId = need(reg.topicId);
    p.roundId = reg.roundId;
    p.status = "ACTIVE";
    return p;
  }

  public void active() {
    check("ACTIVE".equals(status), "Dự án đã kết thúc");
  }

  public void finish(Instant at) {
    active();
    status = "FINISHED";
    endDate = at;
  }

  public void reassignTopic(String topic) {
    active();
    topicId = need(topic);
  }
}
