package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTeamFormationRound")
@Table(name = "tm_team_formation_round")
public class TeamFormationRound {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "course_id")
  public String courseId;

  @Column(name = "opened_at")
  public Instant openedAt;

  @Column(name = "closed_at")
  public Instant closedAt;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "criteria")
  public String criteria;

  public boolean isOpen() {
    return in(now(), openedAt, closedAt);
  }

  public int size() {
    return JSON.readTree(criteria).path("size").asInt();
  }

  public boolean checkFeasibility(int members) {
    return size() >= 2 && members >= size();
  }
}
