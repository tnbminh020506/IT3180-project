package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowReviewResult")
@Table(name = "tm_review_result")
public class ReviewResult {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "member_id")
  public String memberId;

  @Column(name = "aggregate_score")
  public Double aggregateScore;

  @Column(name = "received_count")
  public int receivedCount;

  @Column(name = "expected_review_count")
  public int expectedReviewCount;

  public boolean hasMissingReviews() {
    return receivedCount < expectedReviewCount;
  }
}
