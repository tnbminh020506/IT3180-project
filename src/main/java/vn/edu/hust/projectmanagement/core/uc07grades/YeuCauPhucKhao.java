package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import vn.edu.hust.projectmanagement.core.shared.Rules;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowYeuCauPhucKhao")
@Table(name = "tm_appeal")
public class YeuCauPhucKhao {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "report_id")
  public String reportId;

  @Column(name = "sender_id")
  public String senderId;

  @Column(name = "content")
  public String content;

  @Column(name = "sent_at")
  public Instant sentAt;

  @Column(name = "status")
  public String status;

  @Column(name = "resolved_by")
  public String resolvedBy;

  @Column(name = "resolved_at")
  public Instant resolvedAt;

  @Column(name = "result")
  public String result;

  public void gui(String report, String sender, String text) {
    reportId = report;
    senderId = sender;
    content = need(text);
    status = "OPEN";
    sentAt = now();
  }

  public void giaiQuyet(String user, String decision, Instant time) {
    check("OPEN".equals(status), "Đã xử lý");
    resolvedBy = user;
    resolvedAt = time;
    result = need(decision);
    status = "RESOLVED";
  }
}
