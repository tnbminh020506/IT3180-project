package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTaskAssignment")
@Table(name = "tm_task_assignment")
public class TaskAssignment {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "task_id")
  public String taskId;

  @Column(name = "member_id")
  public String memberId;

  @Column(name = "assigned_at")
  public Instant assignedAt;

  @Column(name = "accepted_at")
  public Instant acceptedAt;

  @Column(name = "finished_at")
  public Instant finishedAt;

  public boolean isActive() {
    return finishedAt == null;
  }

  public boolean canUpdate(String member) {
    return isActive() && acceptedAt != null && memberId.equals(member);
  }

  public void confirmReceipt(String member) {
    allow(memberId.equals(member));
    check(isActive() && acceptedAt == null, "Phân công không còn hiệu lực");
    acceptedAt = now();
  }
}
