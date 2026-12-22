package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTaskPlan")
@Table(name = "tm_task_plan")
public class TaskPlan {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "project_id")
  public String projectId;

  @Column(name = "created_by")
  public String createdBy;

  @Column(name = "created_at")
  public Instant createdAt;

  public void planWeek(String project, String member) {
    projectId = project;
    createdBy = member;
    createdAt = now();
  }

  public void validateDeadline(Instant deadline, Instant limit) {
    check(
        need(deadline).isAfter(now()) && (limit == null || !deadline.isAfter(limit)),
        "Hạn không hợp lệ");
  }
}
