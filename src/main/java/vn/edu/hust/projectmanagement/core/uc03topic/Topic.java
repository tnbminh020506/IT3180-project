package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTopic")
@Table(name = "tm_topic")
public class Topic {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "name")
  public String name;

  @Column(name = "requirements")
  public String requirements;

  @Column(name = "team_limit")
  public int teamLimit;

  @Column(name = "status")
  public String status;

  public void updateRequirements(String content) {
    requirements = need(content);
  }

  public boolean checkCapacity(long count) {
    return count < teamLimit;
  }
}
