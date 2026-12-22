package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTaskReport")
@Table(name = "tm_task_report")
public class TaskReport {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "task_id")
  public String taskId;

  @Column(name = "submitter_id")
  public String submitterId;

  @Column(name = "content")
  public String content;

  @Column(name = "status")
  public String status;

  @Column(name = "submitted_at")
  public Instant submittedAt;

  public void submit(String task, String member, String text) {
    taskId = task;
    submitterId = member;
    content = need(text);
    status = "SUBMITTED";
    submittedAt = now();
  }

  public boolean canEdit(String member) {
    return member.equals(submitterId) && !"APPROVED".equals(status);
  }

  public void edit(String member, String text) {
    allow(canEdit(member));
    content = need(text);
    status = "SUBMITTED";
  }

  public void recordDecision(boolean approved) {
    check(!"APPROVED".equals(status), "Báo cáo đã duyệt");
    status = approved ? "APPROVED" : "REVISION";
  }

  public ReportComment addComment(String user, String text) {
    var c = new ReportComment();
    c.authorId = user;
    c.reportId = id;
    c.content = need(text);
    c.at = now();
    return c;
  }
}
