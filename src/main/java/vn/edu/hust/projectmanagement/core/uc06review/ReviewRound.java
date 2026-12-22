package vn.edu.hust.projectmanagement.core.uc06review;

import static vn.edu.hust.projectmanagement.core.uc06review.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.need;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowReviewRound")
@Table(name = "tm_review_round")
public class ReviewRound {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "project_id")
  public String projectId;

  @Column(name = "opened_at")
  public Instant openedAt;

  @Column(name = "closed_at")
  public Instant closedAt;

  @Column(name = "status")
  public String status;

  @Column(name = "confirmed_at")
  public Instant confirmedAt;

  public void open(String project, Instant from, Instant to, Instant at) {
    check(need(from).isBefore(need(to)) && to.isAfter(at), "Sai hạn");
    projectId = project;
    openedAt = from;
    closedAt = to;
    status = "OPEN";
  }

  public boolean receiveForm(Instant at) {
    return "OPEN".equals(status) && Rules.in(at, openedAt, closedAt);
  }

  public void close(Instant at) {
    check(receiveForm(at), "Đợt không mở");
    closedAt = at;
  }

  public void markAggregated(Instant at) {
    check("OPEN".equals(status) && !at.isBefore(closedAt), "Chưa đóng hoặc đã tổng hợp");
    status = "AGGREGATED";
  }

  public void confirm(Instant at) {
    check("AGGREGATED".equals(status), "Chưa tổng hợp");
    status = "CONFIRMED";
    confirmedAt = at;
  }
}
