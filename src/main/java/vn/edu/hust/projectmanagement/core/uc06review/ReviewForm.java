package vn.edu.hust.projectmanagement.core.uc06review;

import static vn.edu.hust.projectmanagement.core.uc06review.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc06review.Rules.need;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity(name = "RowReviewForm")
@Table(name = "tm_review_form")
public class ReviewForm {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "sender_id")
  public String senderId;

  @Column(name = "recipient_id")
  public String recipientId;

  @Column(name = "comment")
  public String comment;

  @Column(name = "sent_at")
  public Instant sentAt;

  /** Every key is a criterion of the round, every required criterion is scored, 0 <= score <= max. */
  public static void validateCriteria(Map<String, Double> scores, List<Criterion> items) {
    check(!need(scores).isEmpty(), "Thiếu điểm");
    int count = 0;
    for (var c : items) {
      if (scores.containsKey(c.id)) {
        check(c.acceptsScore(scores.get(c.id)), "Điểm ngoài thang");
        count++;
      } else check(!c.required, "Thiếu tiêu chí bắt buộc");
    }
    check(count == scores.size(), "Sai tiêu chí");
  }
}
