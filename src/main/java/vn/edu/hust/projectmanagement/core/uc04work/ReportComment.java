package vn.edu.hust.projectmanagement.core.uc04work;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowReportComment")
@Table(name = "tm_report_comment")
public class ReportComment {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "report_id")
  public String reportId;

  @Column(name = "author_id")
  public String authorId;

  @Column(name = "content")
  public String content;

  @Column(name = "at")
  public Instant at;
}
