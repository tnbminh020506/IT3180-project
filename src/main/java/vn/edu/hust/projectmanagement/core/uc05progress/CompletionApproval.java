package vn.edu.hust.projectmanagement.core.uc05progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowCompletionApproval")
@Table(name = "tm_completion_approval")
public class CompletionApproval {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "update_id")
  public String updateId;

  @Column(name = "leader_id")
  public String leaderId;

  @Column(name = "at")
  public Instant at;
}
