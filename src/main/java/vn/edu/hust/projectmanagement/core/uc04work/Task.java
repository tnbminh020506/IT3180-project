package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.shared.Rules;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressUpdate;

@Entity(name = "RowTask")
@Table(name = "tm_task")
public class Task {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "plan_id")
  public String planId;

  @Column(name = "title")
  public String title;

  @Column(name = "week")
  public int week;

  @Column(name = "deadline")
  public Instant deadline;

  @Column(name = "position")
  public String position;

  @Version
  @Column(name = "version")
  public int version;

  @Column(name = "reported_status")
  public String reportedStatus;

  @Column(name = "approval_status")
  public String approvalStatus;

  public void updatePlan(String name, int weekNo, String role, Instant due) {
    check(weekNo > 0, "Sai tuần");
    title = need(name);
    week = weekNo;
    position = need(role);
    deadline = due;
  }

  public TaskAssignment assignment(String member) {
    var a = new TaskAssignment();
    a.taskId = id;
    a.memberId = member;
    a.assignedAt = now();
    return a;
  }

  public void accept(TaskAssignment a, String m) {
    check(id.equals(a.taskId), "Sai nhiệm vụ");
    a.confirmReceipt(m);
  }

  public void updateProgress(ProgressUpdate u) {
    check(
        Set.of("NOT_STARTED", "IN_PROGRESS", "DONE").contains(need(u.reportedStatus)),
        "Sai trạng thái");
    reportedStatus = u.reportedStatus;
    approvalStatus = "DONE".equals(reportedStatus) ? "PENDING" : "OPEN";
  }

  public boolean isOverdue(Instant at) {
    return !isCompleted() && deadline.isBefore(at);
  }

  public String latestUpdateId(List<ProgressUpdate> updates) {
    return updates.isEmpty() ? null : updates.getFirst().id;
  }

  public void approveCompletion(String update, String latest) {
    check(
        "PENDING".equals(approvalStatus) && need(update).equals(latest),
        "Chưa hoàn thành hoặc sai bản");
    approvalStatus = "APPROVED";
  }

  public boolean isCompleted() {
    return "APPROVED".equals(approvalStatus);
  }
}
